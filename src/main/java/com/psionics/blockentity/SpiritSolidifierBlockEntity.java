package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.block.SpiritSolidifierBlock;
import com.psionics.curse.CurseHelper;
import com.psionics.curse.CurseMode;
import com.psionics.menu.SpiritSolidifierMenu;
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
import net.minecraftforge.items.ItemHandlerHelper;

public class SpiritSolidifierBlockEntity extends BlockEntity implements MenuProvider, ContainerData, IWrenchConfigurable {
    // ===== 数值想改就改这里 =====
    public static final int MB_PER_CRAFT = 1000;    // 每次固化消耗的熔融灵能液（mB）
    public static final int OUTPUT_PER_CRAFT = 5;   // 每次固化产出的灵能催化剂
    public static final int CRAFT_TIME = 200;       // 固化一份的时间（200 tick = 10 秒）
    public static final int CRAFT_FE = 4_000;       // 每次固化的总耗电
    public static final int TANK_CAPACITY = 16000;  // 储槽容量（mB），16000 = 16 桶
    public static final int CAPACITY = 50_000;      // 存电上限（FE）
    public static final int MAX_PULL = 512;         // 每 tick 最多从相邻机器拉电

    // 物品格：0 = 进液口（液桶倒液），1 = 输出格，2 = 出液口（空桶装液）
    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == 1) return false; // 输出格不能塞东西
            if (slot == 0) return stack.getItem() == GoldWorks.MOLTEN_COIN_BUCKET.get(); // 进液口只收液桶
            if (slot == 2) return stack.is(Items.BUCKET);                                // 出液口只收空桶
            return false;
        }
    };

    // 自动化接口：物品只能从输出格取走，进出液口不参与自动输入输出
    private final IItemHandler autoItems = new IItemHandler() {
        @Override public int getSlots() { return 3; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack; // 物品不自动进（进液走流体管道）
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 1) return ItemStack.EMPTY;
            return items.extractItem(slot, amount, simulate);
        }
        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
    };
    private final LazyOptional<IItemHandler> autoItemsLazy = LazyOptional.of(() -> autoItems);

    // 熔融灵能液储槽：只收自己的液体，流体管道可以灌入和抽走
    private final FluidTank tank = new FluidTank(TANK_CAPACITY);
    private final LazyOptional<IFluidHandler> tankLazy = LazyOptional.of(() -> tank);

    private class MachineEnergy extends EnergyStorage {
        MachineEnergy() { super(CAPACITY, 1024, 0); }
        @Override public int extractEnergy(int maxExtract, boolean simulate) {
            int removed = Math.min(energy, maxExtract);
            if (!simulate) energy -= removed;
            return removed;
        }
        void setEnergy(int value) { energy = Math.min(capacity, Math.max(0, value)); }
    }

    private final MachineEnergy energy = new MachineEnergy();
    private LazyOptional<?> energyLazy = LazyOptional.of(() -> energy);

    // 扳手按面模式包装的接口（物品只出 / 流体只进）
    private final LazyOptional<IItemHandler> itemExtractLazy = LazyOptional.of(() -> FilterHandlers.extractOnly(autoItems));
    private final LazyOptional<IFluidHandler> fluidFillLazy = LazyOptional.of(() -> FilterHandlers.fillOnly(tank));
    private final LazyOptional<IFluidHandler> fluidDrainLazy = LazyOptional.of(() -> FilterHandlers.drainOnly(tank));

    // 每个面的模式（下标 = Direction.ordinal()），默认双向
    private final int[] faceModes = new int[6];

    private int progress = 0;
    // 客户端收到的液量（数据槽同步），界面渲染用
    private int syncedFluid = 0;
    // 客户端收到的总耗时（数据槽同步），进度条分母用
    private int syncedTime = CRAFT_TIME;
    // 主人识别：谁放下的机器归谁，主人带穷神之戒时机器被诅咒
    private java.util.UUID owner;

    public SpiritSolidifierBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SOLIDIFIER_BE.get(), pos, state);
        tank.setValidator(stack -> stack.getFluid() == GoldWorks.MOLTEN_COIN.get());
    }

    public java.util.UUID getOwner() { return owner; }
    public void setOwner(java.util.UUID owner) { this.owner = owner; }

    /** 进液口：熔融灵能液桶倒液进储槽 */
    private void handleFillPort() {
        ItemStack bucket = items.getStackInSlot(0);
        if (bucket.getItem() != GoldWorks.MOLTEN_COIN_BUCKET.get()) return;

        // 液桶：储槽装得下一桶（1000 mB）才倒
        FluidStack oneBucket = new FluidStack(GoldWorks.MOLTEN_COIN.get(), FluidType.BUCKET_VOLUME);
        if (tank.fill(oneBucket, IFluidHandler.FluidAction.SIMULATE) == FluidType.BUCKET_VOLUME) {
            tank.fill(oneBucket, IFluidHandler.FluidAction.EXECUTE);
            items.setStackInSlot(0, new ItemStack(Items.BUCKET));
        }
    }

    /** 出液口：空桶从储槽装液 */
    private void handleDrainPort() {
        ItemStack bucket = items.getStackInSlot(2);
        if (!bucket.is(Items.BUCKET)) return;

        // 空桶：储槽够一桶就装满
        if (tank.getFluidAmount() >= FluidType.BUCKET_VOLUME) {
            tank.drain(FluidType.BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE);
            items.setStackInSlot(2, new ItemStack(GoldWorks.MOLTEN_COIN_BUCKET.get()));
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritSolidifierBlockEntity be) {
        boolean wasLit = state.getValue(SpiritSolidifierBlock.LIT);

        be.handleFillPort();
        be.handleDrainPort();
        be.pullEnergy(level, pos);
        be.autoOutput(level, pos);

        CurseMode mode = CurseHelper.getMode(level, be.owner);
        int totalTime = CurseHelper.time(CRAFT_TIME, mode);
        int fePerTick = (int) Math.ceil(CRAFT_FE / (double) CRAFT_TIME);

        ItemStack output = be.items.getStackInSlot(1);
        int dust = CurseHelper.output(OUTPUT_PER_CRAFT, mode);
        boolean hasFluid = be.tank.getFluidAmount() >= MB_PER_CRAFT;
        boolean hasEnergy = be.energy.getEnergyStored() >= fePerTick;
        boolean fits = dust > 0
                && (output.isEmpty()
                    || (output.getItem() == GoldWorks.SPIRIT_CATALYST.get()
                        && output.getCount() + dust <= output.getMaxStackSize()));

        boolean canCraft = hasFluid && hasEnergy && fits;
        if (canCraft) {
            be.energy.extractEnergy(fePerTick, false);
            be.progress++;
            if (be.progress >= totalTime) {
                be.progress = 0;
                be.tank.drain(MB_PER_CRAFT, IFluidHandler.FluidAction.EXECUTE);
                if (CurseHelper.rollVanish(mode, level)) {
                    // 诅咒：产物直接消失，液白固了
                } else {
                    int grown = dust + (CurseHelper.rollBonus(mode, level) ? dust : 0);
                    if (output.isEmpty()) {
                        ItemStack out = new ItemStack(GoldWorks.SPIRIT_CATALYST.get(), grown);
                        be.items.setStackInSlot(1, out);
                    } else {
                        output.grow(grown);
                    }
                }
                if (CurseHelper.rollExplode(mode, level)) {
                    CurseHelper.explode(level, pos);
                    return;
                }
            }
        } else {
            be.progress = 0;
        }

        boolean lit = canCraft;
        if (lit != wasLit) {
            level.setBlock(pos, state.setValue(SpiritSolidifierBlock.LIT, lit), 3);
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

    // ===== 被动输出：把催化剂推进相邻容器（扳手设为输入/关闭的面不推）=====
    private void autoOutput(Level level, BlockPos pos) {
        ItemStack output = items.getStackInSlot(1);
        if (output.isEmpty()) return;
        for (Direction dir : Direction.values()) {
            int mode = faceMode(dir);
            if (mode == IWrenchConfigurable.MODE_INPUT || mode == IWrenchConfigurable.MODE_NONE) continue;
            BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
            if (neighbor == null) continue;
            IItemHandler handler = neighbor.getCapability(ForgeCapabilities.ITEM_HANDLER, dir.getOpposite()).orElse(null);
            if (handler == null) continue;
            for (int s = 0; s < handler.getSlots(); s++) {
                ItemStack remain = handler.insertItem(s, output, true);
                if (remain.getCount() < output.getCount()) {
                    ItemStack realRemain = handler.insertItem(s, output, false);
                    items.setStackInSlot(1, realRemain);
                    if (realRemain.isEmpty()) return;
                    output = realRemain;
                }
            }
        }
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public FluidTank getTank() {
        return tank;
    }

    public int getEnergyStored() {
        return energy.getEnergyStored();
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
        int mode = faceMode(side);
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            if (mode == IWrenchConfigurable.MODE_NONE) return LazyOptional.empty().cast();
            if (mode == IWrenchConfigurable.MODE_INPUT) return LazyOptional.empty().cast(); // 物品不进
            return itemExtractLazy.cast();
        }
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            if (mode == IWrenchConfigurable.MODE_NONE) return LazyOptional.empty().cast();
            if (mode == IWrenchConfigurable.MODE_OUTPUT) return fluidDrainLazy.cast();
            return fluidFillLazy.cast();
        }
        if (cap == ForgeCapabilities.ENERGY) return energyLazy.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        autoItemsLazy.invalidate();
        tankLazy.invalidate();
        energyLazy.invalidate();
        itemExtractLazy.invalidate();
        fluidFillLazy.invalidate();
        fluidDrainLazy.invalidate();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.goldworks.spirit_solidifier");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SpiritSolidifierMenu(id, inv, this);
    }

    /** 界面读取液量：客户端用同步值，服务端用真实储槽 */
    public int getDisplayFluidAmount() {
        return level != null && level.isClientSide ? syncedFluid : tank.getFluidAmount();
    }

    // ===== 进度同步到界面 =====
    @Override
    public int get(int index) {
        return switch (index) {
            case 0 -> progress;
            case 1 -> level != null && !level.isClientSide
                    ? CurseHelper.time(CRAFT_TIME, CurseHelper.getMode(level, owner))
                    : syncedTime;
            case 2 -> tank.getFluidAmount();
            case 3 -> energy.getEnergyStored();
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        // 客户端收到数据槽同步包时会调用这里，把值写回字段，界面才能动
        switch (index) {
            case 0 -> progress = value;
            case 1 -> syncedTime = value;
            case 2 -> syncedFluid = value;
            // 3 电量由机器自身同步，客户端只读
        }
    }

    @Override
    public int getCount() {
        return 4;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.putInt("Progress", progress);
        tag.put("Tank", tank.writeToNBT(new CompoundTag()));
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putIntArray("FaceModes", faceModes);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        // 旧存档只有 2 格（混合桶格+输出）：迁移到 3 格，空桶挪到出液口，液桶留在进液口
        if (items.getSlots() < 3) {
            ItemStack bucket = items.getStackInSlot(0);
            ItemStack output = items.getStackInSlot(1);
            items.setSize(3);
            items.setStackInSlot(1, output);
            if (bucket.is(Items.BUCKET)) items.setStackInSlot(2, bucket);
            else items.setStackInSlot(0, bucket);
        }
        progress = tag.getInt("Progress");
        tank.readFromNBT(tag.getCompound("Tank"));
        energy.setEnergy(tag.getInt("Energy"));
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
