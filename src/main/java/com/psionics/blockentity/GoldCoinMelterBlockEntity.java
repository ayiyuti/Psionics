package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.block.GoldCoinMelterBlock;
import com.psionics.coin.CoinRegistry;
import com.psionics.curse.CurseHelper;
import com.psionics.curse.CurseMode;
import com.psionics.menu.GoldCoinMelterMenu;
import com.psionics.util.FilterHandlers;
import com.psionics.util.IWrenchConfigurable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

public class GoldCoinMelterBlockEntity extends BlockEntity implements MenuProvider, ContainerData, IWrenchConfigurable {
    // ===== 数值想改就改这里 =====
    public static final int MELT_TIME = 100;          // 融化一份的时间（100 tick = 5 秒）
    public static final int MB_PER_VALUE = 1000;      // 每 1 点面值融出的液态钱币量（mB）
    public static final int MB_PER_RAW = 500;         // 每块灵能金原石融出的熔融灵能金量（mB）
    public static final int MB_PER_INGOT = 1000;      // 每块灵能金锭融出的熔融灵能金量（mB）
    public static final int TANK_CAPACITY = 16000;    // 储槽容量（mB），16000 = 16 桶
    public static final int CAPACITY = 50_000;        // 存电上限（FE）
    public static final int MAX_RECEIVE = 1024;       // 每 tick 最多接受输入
    public static final int MAX_PULL = 512;           // 每 tick 最多从相邻机器拉电
    public static final int FE_PER_MELT = 2_000;      // 每融一份消耗的电量（FE）

    // ===== 能量：内部缓冲，每 tick 从相邻机器拉电，也接 Forge 能量接口 =====
    private class MachineEnergy extends EnergyStorage {
        MachineEnergy() { super(CAPACITY, MAX_RECEIVE, 0); }
        @Override public int extractEnergy(int maxExtract, boolean simulate) {
            int removed = Math.min(energy, maxExtract);
            if (!simulate) energy -= removed;
            return removed;
        }
        void setEnergy(int value) { energy = Math.min(capacity, Math.max(0, value)); }
    }

    private final MachineEnergy energy = new MachineEnergy();
    private LazyOptional<?> energyLazy = LazyOptional.of(() -> energy);

    public boolean isMeltInput(ItemStack stack) {
        return CoinRegistry.isCoin(stack)
                || stack.is(GoldWorks.RAW_SPIRIT_GOLD.get())
                || stack.is(GoldWorks.SPIRIT_GOLD_INGOT.get());
    }

    // 物品格：0 = 融化入口，1 = 进液口（液态钱币桶倒液），2 = 出液口（空桶装液）
    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == 1) return stack.getItem() == GoldWorks.MOLTEN_COIN_BUCKET.get(); // 进液口只收液桶
            if (slot == 2) return stack.is(Items.BUCKET);                                // 出液口只收空桶
            return isMeltInput(stack);                 // 入口收钱币和灵能金原石
        }
    };

    // 自动化接口：漏斗/管道只能塞钱币或原石，桶格不参与自动输入输出
    private final IItemHandler autoItems = new IItemHandler() {
        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(0); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isMeltInput(stack)) return stack;
            return items.insertItem(0, stack, simulate);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(0); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return isMeltInput(stack); }
    };
    private final LazyOptional<IItemHandler> autoItemsLazy = LazyOptional.of(() -> autoItems);

    // 液态钱币储槽：只收自己的液体，管道可以抽走
    private final FluidTank tank = new FluidTank(TANK_CAPACITY);
    private final LazyOptional<IFluidHandler> tankLazy = LazyOptional.of(() -> tank);

    // 扳手按面模式包装的接口（只进 / 只出）
    private final LazyOptional<IItemHandler> itemInsertLazy = LazyOptional.of(() -> FilterHandlers.insertOnly(autoItems));
    private final LazyOptional<IItemHandler> itemExtractLazy = LazyOptional.of(() -> FilterHandlers.extractOnly(autoItems));
    private final LazyOptional<IFluidHandler> fluidFillLazy = LazyOptional.of(() -> FilterHandlers.fillOnly(tank));
    private final LazyOptional<IFluidHandler> fluidDrainLazy = LazyOptional.of(() -> FilterHandlers.drainOnly(tank));

    // 每个面的模式（下标 = Direction.ordinal()），默认双向
    private final int[] faceModes = new int[6];

    private int meltProgress = 0;
    // 客户端收到的液量（数据槽同步），界面渲染用
    private int syncedFluid = 0;
    // 客户端收到的总耗时（数据槽同步），进度条分母用
    private int syncedTime = MELT_TIME;
    // 主人识别：谁放下的机器归谁，主人带穷神之戒时机器被诅咒
    private java.util.UUID owner;

    public java.util.UUID getOwner() { return owner; }
    public void setOwner(java.util.UUID owner) { this.owner = owner; }

    public GoldCoinMelterBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.MELTER_BE.get(), pos, state);
        tank.setValidator(stack -> stack.getFluid() == GoldWorks.MOLTEN_COIN.get());
    }

    /** 进液口：液态钱币桶倒液进储槽 */
    private void handleFillPort() {
        ItemStack bucket = items.getStackInSlot(1);
        if (bucket.getItem() != GoldWorks.MOLTEN_COIN_BUCKET.get()) return;

        // 液态钱币桶：储槽装得下一桶（1000 mB）才倒
        FluidStack oneBucket = new FluidStack(GoldWorks.MOLTEN_COIN.get(), FluidType.BUCKET_VOLUME);
        if (tank.fill(oneBucket, IFluidHandler.FluidAction.SIMULATE) == FluidType.BUCKET_VOLUME) {
            tank.fill(oneBucket, IFluidHandler.FluidAction.EXECUTE);
            items.setStackInSlot(1, new ItemStack(Items.BUCKET));
        }
    }

    /** 出液口：空桶从储槽装液 */
    private void handleDrainPort() {
        ItemStack bucket = items.getStackInSlot(2);
        if (!bucket.is(Items.BUCKET)) return;

        // 空桶：储槽够一桶（1000 mB）就装满
        if (tank.getFluidAmount() >= FluidType.BUCKET_VOLUME) {
            tank.drain(FluidType.BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE);
            items.setStackInSlot(2, new ItemStack(GoldWorks.MOLTEN_COIN_BUCKET.get()));
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GoldCoinMelterBlockEntity be) {
        // 灵压过高：普通机器直接停运
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel
                && com.psionics.spirit.SpiritEnvironmentEffects.machineBlocked(serverLevel, pos)) return;
        boolean wasLit = state.getValue(GoldCoinMelterBlock.LIT);

        be.pullEnergy(level, pos);
        be.handleFillPort();
        be.handleDrainPort();
        be.autoInput(level, pos);

        CurseMode mode = CurseHelper.getMode(level, be.owner);
        int totalTime = CurseHelper.time(MELT_TIME, mode);

        ItemStack input = be.items.getStackInSlot(0);
        // 钱币按面值 ×1000 mB，灵能金原石 500 mB，灵能金锭 1000 mB
        int baseMb;
        if (CoinRegistry.isCoin(input)) {
            baseMb = CoinRegistry.getValue(input) * MB_PER_VALUE;
        } else if (input.is(GoldWorks.RAW_SPIRIT_GOLD.get())) {
            baseMb = MB_PER_RAW;
        } else if (input.is(GoldWorks.SPIRIT_GOLD_INGOT.get())) {
            baseMb = MB_PER_INGOT;
        } else {
            baseMb = 0;
        }
        // 融一份产出对应液体（受诅咒减半/反转加倍），储槽装不下就先不融
        int mb = CurseHelper.output(baseMb, mode);
        // 每 tick 电耗向上取整，整轮略多一点点，可忽略
        int fePerTick = (int) Math.ceil(FE_PER_MELT / (double) totalTime);
        boolean canMelt = baseMb > 0
                && be.energy.getEnergyStored() >= fePerTick
                && be.tank.fill(new FluidStack(GoldWorks.MOLTEN_COIN.get(), mb), IFluidHandler.FluidAction.SIMULATE) == mb;
        if (canMelt) {
            be.energy.extractEnergy(fePerTick, false);
            be.meltProgress++;
            if (be.meltProgress >= totalTime) {
                be.meltProgress = 0;
                input.shrink(1);
                if (CurseHelper.rollVanish(mode, level)) {
                    // 诅咒：产物直接消失，钱白融了
                } else {
                    be.tank.fill(new FluidStack(GoldWorks.MOLTEN_COIN.get(), mb), IFluidHandler.FluidAction.EXECUTE);
                    if (CurseHelper.rollBonus(mode, level)) {
                        be.tank.fill(new FluidStack(GoldWorks.MOLTEN_COIN.get(), mb), IFluidHandler.FluidAction.EXECUTE);
                    }
                }
                if (CurseHelper.rollExplode(mode, level)) {
                    CurseHelper.explode(level, pos);
                    return;
                }
            }
        } else {
            be.meltProgress = 0;
        }

        boolean lit = canMelt;
        if (lit != wasLit) {
            level.setBlock(pos, state.setValue(GoldCoinMelterBlock.LIT, lit), 3);
        }
        be.setChanged();
    }

    // ===== 被动拉电：从相邻机器的电能接口拉电（发电机等）=====
    private void pullEnergy(Level level, BlockPos pos) {
        int space = CAPACITY - energy.getEnergyStored();
        if (space <= 0) return;
        for (Direction dir : Direction.values()) {
            BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
            if (neighbor == null) continue;
            var src = neighbor.getCapability(ForgeCapabilities.ENERGY, dir.getOpposite()).orElse(null);
            if (src == null || !src.canExtract()) continue;
            int got = src.extractEnergy(Math.min(MAX_PULL, space), false);
            if (got > 0) {
                energy.receiveEnergy(got, false);
                space -= got;
                if (space <= 0) return;
            }
        }
    }

    // ===== 被动输入：从相邻容器拉钱币（扳手设为输出/关闭的面不拉）=====
    private void autoInput(Level level, BlockPos pos) {
        ItemStack current = items.getStackInSlot(0);
        if (current.getCount() >= current.getMaxStackSize() && !current.isEmpty()) return;
        for (Direction dir : Direction.values()) {
            int mode = faceMode(dir);
            if (mode == IWrenchConfigurable.MODE_OUTPUT || mode == IWrenchConfigurable.MODE_NONE) continue;
            BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
            if (neighbor == null) continue;
            IItemHandler handler = neighbor.getCapability(ForgeCapabilities.ITEM_HANDLER, dir.getOpposite()).orElse(null);
            if (handler == null) continue;
            for (int s = 0; s < handler.getSlots(); s++) {
                ItemStack stack = handler.getStackInSlot(s);
                if (stack.isEmpty() || !isMeltInput(stack)) continue;
                if (!current.isEmpty() && !ItemStack.isSameItemSameTags(current, stack)) continue;
                ItemStack taken = handler.extractItem(s, 1, false);
                if (taken.isEmpty()) continue;
                ItemStack remain = items.insertItem(0, taken, false);
                if (!remain.isEmpty()) handler.insertItem(s, remain, false);
                return;
            }
        }
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public FluidTank getTank() {
        return tank;
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    // ===== 扳手：按面切换 双向/输入/输出/关闭 =====
    @Override
    public int cycleFaceMode(Direction face) {
        int i = face.ordinal();
        faceModes[i] = (faceModes[i] + 1) % 4;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        return faceModes[i];
    }

    @Override
    public int faceMode(Direction side) {
        return side == null ? IWrenchConfigurable.MODE_BOTH : faceModes[side.ordinal()];
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ENERGY) return energyLazy.cast();
        int mode = faceMode(side);
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            if (mode == IWrenchConfigurable.MODE_NONE) return LazyOptional.empty().cast();
            if (mode == IWrenchConfigurable.MODE_INPUT) return itemInsertLazy.cast();
            if (mode == IWrenchConfigurable.MODE_OUTPUT) return itemExtractLazy.cast();
            return autoItemsLazy.cast();
        }
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            if (mode == IWrenchConfigurable.MODE_NONE) return LazyOptional.empty().cast();
            if (mode == IWrenchConfigurable.MODE_INPUT) return fluidFillLazy.cast();
            if (mode == IWrenchConfigurable.MODE_OUTPUT) return fluidDrainLazy.cast();
            return tankLazy.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        autoItemsLazy.invalidate();
        energyLazy.invalidate();
        tankLazy.invalidate();
        itemInsertLazy.invalidate();
        itemExtractLazy.invalidate();
        fluidFillLazy.invalidate();
        fluidDrainLazy.invalidate();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.goldworks.gold_coin_melter");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new GoldCoinMelterMenu(id, inv, this);
    }

    /** 界面读取液量：客户端用同步值，服务端用真实储槽 */
    public int getDisplayFluidAmount() {
        return level != null && level.isClientSide ? syncedFluid : tank.getFluidAmount();
    }

    // ===== 进度同步到界面 =====
    @Override
    public int get(int index) {
        return switch (index) {
            case 0 -> meltProgress;
            case 1 -> level != null && !level.isClientSide
                    ? CurseHelper.time(MELT_TIME, CurseHelper.getMode(level, owner))
                    : syncedTime;
            case 2 -> tank.getFluidAmount();
            case 3 -> energy.getEnergyStored();
            case 4 -> CAPACITY;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        // 客户端收到数据槽同步包时会调用这里，把值写回字段，界面才能动
        if (index == 0) meltProgress = value;
        if (index == 1) syncedTime = value;
        if (index == 2) syncedFluid = value;
        if (index == 3) energy.setEnergy(value);
    }

    @Override
    public int getCount() {
        return 5;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.putInt("MeltProgress", meltProgress);
        tag.putInt("Energy", energy.getEnergyStored());
        tag.put("Tank", tank.writeToNBT(new CompoundTag()));
        tag.putIntArray("FaceModes", faceModes);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        // 旧存档只有 2 格（入口+混合桶格）：迁移到 3 格，空桶挪到出液口，液桶留在进液口
        if (items.getSlots() < 3) {
            ItemStack oldBucket = items.getStackInSlot(1);
            items.setSize(3);
            if (oldBucket.is(Items.BUCKET)) items.setStackInSlot(2, oldBucket);
            else items.setStackInSlot(1, oldBucket);
        }
        meltProgress = tag.getInt("MeltProgress");
        energy.setEnergy(tag.getInt("Energy"));
        tank.readFromNBT(tag.getCompound("Tank"));
        if (tag.contains("FaceModes")) {
            int[] arr = tag.getIntArray("FaceModes");
            for (int i = 0; i < Math.min(6, arr.length); i++) faceModes[i] = arr[i];
        }
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    // ===== 把模式变化推送给客户端（否则客户端副本永远是最初的默认值）=====
    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
