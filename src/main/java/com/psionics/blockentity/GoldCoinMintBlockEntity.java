package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.block.GoldCoinMintBlock;
import com.psionics.coin.CoinRegistry;
import com.psionics.curse.CurseHelper;
import com.psionics.curse.CurseMode;
import com.psionics.menu.GoldCoinMintMenu;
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

public class GoldCoinMintBlockEntity extends BlockEntity implements MenuProvider, ContainerData, IWrenchConfigurable {
    // ===== 数值想改就改这里 =====
    public static final int MINT_TIME = 100;        // 铸一枚硬币的时间（100 tick = 5 秒）
    public static final int MB_PER_COIN = 1000;     // 铸一枚金币消耗的液态钱币量（mB）
    public static final int TANK_CAPACITY = 16000;  // 储槽容量（mB），16000 = 16 桶
    public static final int CAPACITY = 50_000;      // 存电上限（FE）
    public static final int MAX_RECEIVE = 1024;     // 每 tick 最多接受输入
    public static final int MAX_PULL = 512;         // 每 tick 最多从相邻机器拉电
    public static final int FE_PER_MINT = 2_000;    // 每铸一件消耗的电量（FE）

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

    // 物品格：0 = 进液口（液态钱币桶倒液），1 = 模板格，2 = 输出格，3 = 出液口（空桶装液）
    private final ItemStackHandler items = new ItemStackHandler(4) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == 2) return false;                       // 输出格不能塞东西
            if (slot == 1) return isMold(stack);               // 模板格只收模板
            if (slot == 0) return stack.getItem() == GoldWorks.MOLTEN_COIN_BUCKET.get(); // 进液口只收液桶
            if (slot == 3) return stack.is(Items.BUCKET);      // 出液口只收空桶
            return false;
        }
    };

    /** 模板格：硬币模板 → 铸金币；锭模板 → 铸灵能金锭；没模板不铸 */
    private static boolean isMold(ItemStack stack) {
        return stack.is(GoldWorks.COIN_MOLD.get()) || stack.is(GoldWorks.INGOT_MOLD.get());
    }

    /** 按模板返回产物：没有模板返回空 */
    private static ItemStack productFor(ItemStack mold) {
        if (mold.is(GoldWorks.COIN_MOLD.get())) return new ItemStack(GoldWorks.GOLD_COIN.get());
        if (mold.is(GoldWorks.INGOT_MOLD.get())) return new ItemStack(GoldWorks.SPIRIT_GOLD_INGOT.get());
        return ItemStack.EMPTY;
    }

    // 自动化接口：漏斗/管道只能取产物，桶格和模板格不参与自动输入输出
    private final IItemHandler autoItems = new IItemHandler() {
        @Override public int getSlots() { return 1; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(2); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return items.extractItem(2, amount, simulate);
        }
        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(2); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
    };
    private final LazyOptional<IItemHandler> autoItemsLazy = LazyOptional.of(() -> autoItems);

    // 液态钱币储槽：管道可以注入，也可以抽走
    private final FluidTank tank = new FluidTank(TANK_CAPACITY);
    private final LazyOptional<IFluidHandler> tankLazy = LazyOptional.of(() -> tank);

    // 扳手按面模式包装的接口（只进 / 只出）
    private final LazyOptional<IItemHandler> itemInsertLazy = LazyOptional.of(() -> FilterHandlers.insertOnly(autoItems));
    private final LazyOptional<IItemHandler> itemExtractLazy = LazyOptional.of(() -> FilterHandlers.extractOnly(autoItems));
    private final LazyOptional<IFluidHandler> fluidFillLazy = LazyOptional.of(() -> FilterHandlers.fillOnly(tank));
    private final LazyOptional<IFluidHandler> fluidDrainLazy = LazyOptional.of(() -> FilterHandlers.drainOnly(tank));

    // 每个面的模式（下标 = Direction.ordinal()），默认双向
    private final int[] faceModes = new int[6];

    private int mintProgress = 0;
    // 客户端收到的液量（数据槽同步），界面渲染用
    private int syncedFluid = 0;
    // 客户端收到的总耗时（数据槽同步），进度条分母用
    private int syncedTime = MINT_TIME;
    // 主人识别：谁放下的机器归谁，主人带穷神之戒时机器被诅咒
    private java.util.UUID owner;

    public java.util.UUID getOwner() { return owner; }
    public void setOwner(java.util.UUID owner) { this.owner = owner; }

    public GoldCoinMintBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.MINT_BE.get(), pos, state);
        tank.setValidator(stack -> stack.getFluid() == GoldWorks.MOLTEN_COIN.get());
    }

    /** 进液口：液态钱币桶往储槽倒液 */
    private void handleFillPort() {
        ItemStack bucket = items.getStackInSlot(0);
        if (bucket.getItem() != GoldWorks.MOLTEN_COIN_BUCKET.get()) return;

        // 液态钱币桶：储槽装得下一桶才倒
        FluidStack oneBucket = new FluidStack(GoldWorks.MOLTEN_COIN.get(), FluidType.BUCKET_VOLUME);
        if (tank.fill(oneBucket, IFluidHandler.FluidAction.SIMULATE) == FluidType.BUCKET_VOLUME) {
            tank.fill(oneBucket, IFluidHandler.FluidAction.EXECUTE);
            items.setStackInSlot(0, new ItemStack(Items.BUCKET));
        }
    }

    /** 出液口：空桶从储槽装液（要把液体运走就放空桶在这里） */
    private void handleDrainPort() {
        ItemStack bucket = items.getStackInSlot(3);
        if (!bucket.is(Items.BUCKET)) return;

        if (tank.getFluidAmount() >= FluidType.BUCKET_VOLUME) {
            tank.drain(FluidType.BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE);
            items.setStackInSlot(3, new ItemStack(GoldWorks.MOLTEN_COIN_BUCKET.get()));
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GoldCoinMintBlockEntity be) {
        // 灵压过高：普通机器直接停运
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel
                && com.psionics.spirit.SpiritEnvironmentEffects.machineBlocked(serverLevel, pos)) return;
        boolean wasLit = state.getValue(GoldCoinMintBlock.LIT);

        be.pullEnergy(level, pos);
        be.handleFillPort();
        be.handleDrainPort();
        be.autoOutput(level, pos);

        CurseMode mode = CurseHelper.getMode(level, be.owner);
        int totalTime = CurseHelper.time(MINT_TIME, mode);

        ItemStack output = be.items.getStackInSlot(2);
        ItemStack product = productFor(be.items.getStackInSlot(1));

        boolean canMint = !product.isEmpty()
                && be.energy.getEnergyStored() >= (int) Math.ceil(FE_PER_MINT / (double) totalTime)
                && be.tank.getFluidAmount() >= MB_PER_COIN && canInsertProduct(output, product);
        if (canMint) {
            be.energy.extractEnergy((int) Math.ceil(FE_PER_MINT / (double) totalTime), false);
            be.mintProgress++;
            if (be.mintProgress >= totalTime) {
                be.mintProgress = 0;
                be.tank.drain(MB_PER_COIN, IFluidHandler.FluidAction.EXECUTE);
                if (CurseHelper.rollVanish(mode, level)) {
                    // 诅咒：液喝了，产物直接消失
                } else {
                    int n = 1 + (CurseHelper.rollBonus(mode, level) ? 1 : 0) + (CurseHelper.rollDouble(mode, level) ? 1 : 0);
                    ItemStack cast = product.copy();
                    cast.setCount(n);
                    if (output.isEmpty()) be.items.setStackInSlot(2, cast);
                    else output.grow(n);
                }
                if (CurseHelper.rollExplode(mode, level)) {
                    CurseHelper.explode(level, pos);
                    return;
                }
            }
        } else {
            be.mintProgress = 0;
        }

        boolean lit = canMint;
        if (lit != wasLit) {
            level.setBlock(pos, state.setValue(GoldCoinMintBlock.LIT, lit), 3);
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

    private static boolean canInsertProduct(ItemStack output, ItemStack product) {
        return output.isEmpty()
                || (ItemStack.isSameItemSameTags(output, product)
                    && output.getCount() < output.getMaxStackSize());
    }

    // ===== 被动输出：把产物推进相邻容器（扳手设为输入/关闭的面不推）=====
    private void autoOutput(Level level, BlockPos pos) {
        ItemStack output = items.getStackInSlot(2);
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
        return Component.translatable("block.goldworks.gold_coin_mint");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new GoldCoinMintMenu(id, inv, this);
    }

    /** 界面读取液量：客户端用同步值，服务端用真实储槽 */
    public int getDisplayFluidAmount() {
        return level != null && level.isClientSide ? syncedFluid : tank.getFluidAmount();
    }

    // ===== 进度同步到界面 =====
    @Override
    public int get(int index) {
        return switch (index) {
            case 0 -> mintProgress;
            case 1 -> level != null && !level.isClientSide
                    ? CurseHelper.time(MINT_TIME, CurseHelper.getMode(level, owner))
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
        if (index == 0) mintProgress = value;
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
        tag.putInt("MintProgress", mintProgress);
        tag.putInt("Energy", energy.getEnergyStored());
        tag.put("Tank", tank.writeToNBT(new CompoundTag()));
        tag.putIntArray("FaceModes", faceModes);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        // 旧存档只有 3 格（混合桶格+模板+输出）：迁移到 4 格，空桶挪到出液口，液桶留在进液口
        if (items.getSlots() < 4) {
            ItemStack bucket = items.getStackInSlot(0);
            ItemStack mold = items.getStackInSlot(1);
            ItemStack oldOutput = items.getStackInSlot(2);
            items.setSize(4);
            items.setStackInSlot(1, mold);
            items.setStackInSlot(2, oldOutput);
            if (bucket.is(Items.BUCKET)) items.setStackInSlot(3, bucket);
            else items.setStackInSlot(0, bucket);
        }
        mintProgress = tag.getInt("MintProgress");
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
