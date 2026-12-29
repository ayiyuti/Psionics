package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.block.SpiritCatalyzerBlock;
import com.psionics.curse.CurseHelper;
import com.psionics.curse.CurseMode;
import com.psionics.menu.SpiritCatalyzerMenu;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

/**
 * 灵能催化机：2 灵能金原石 + 1 灵能催化剂 → 2 纯净灵能金原石。
 * 催化提纯是高能粉碎机产线的第一环。
 */
public class SpiritCatalyzerBlockEntity extends BlockEntity implements MenuProvider, ContainerData, IWrenchConfigurable {
    // ===== 数值想改就改这里 =====
    public static final int CAPACITY = 50_000;   // 存电上限（FE）
    public static final int MAX_RECEIVE = 1024;  // 每 tick 最多接受输入
    public static final int MAX_PULL = 512;      // 每 tick 最多从相邻机器拉电

    public static final int RAW_PER_CRAFT = 2;     // 每次消耗的灵能金原石
    public static final int CATALYST_PER_CRAFT = 1; // 每次消耗的催化剂
    public static final int OUTPUT_PER_CRAFT = 2;  // 每次产出的纯净灵能金原石
    public static final int CRAFT_TIME = 200;      // 时长 tick
    public static final int CRAFT_FE = 4_000;      // 总耗电

    // 物品格：0 = 灵能金原石，1 = 催化剂，2 = 输出
    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == 2) return false; // 输出格不能塞东西
            if (slot == 1) return stack.is(GoldWorks.SPIRIT_CATALYST.get());
            return stack.is(GoldWorks.RAW_SPIRIT_GOLD.get());
        }
    };

    // 自动化接口：漏斗/管道只能塞原料和催化剂，只能取成品
    private final IItemHandler autoItems = new IItemHandler() {
        @Override public int getSlots() { return 3; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!items.isItemValid(slot, stack)) return stack;
            return items.insertItem(slot, stack, simulate);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 2) return ItemStack.EMPTY; // 原料和催化剂不能被管道抽走
            return items.extractItem(slot, amount, simulate);
        }
        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return items.isItemValid(slot, stack); }
    };
    private final LazyOptional<IItemHandler> autoItemsLazy = LazyOptional.of(() -> autoItems);

    // ===== 能量：只进不出的内部缓冲，同时每 tick 从相邻机器拉电 =====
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

    // 扳手按面模式包装的物品接口（只进 / 只出）
    private final LazyOptional<IItemHandler> itemInsertLazy = LazyOptional.of(() -> FilterHandlers.insertOnly(autoItems));
    private final LazyOptional<IItemHandler> itemExtractLazy = LazyOptional.of(() -> FilterHandlers.extractOnly(autoItems));

    // 每个面的模式（下标 = Direction.ordinal()），默认双向
    private final int[] faceModes = new int[6];

    private int progress = 0;
    // 客户端收到的总耗时（数据槽同步），进度条分母用
    private int syncedTime = CRAFT_TIME;
    // 主人识别：谁放下的机器归谁，主人带穷神之戒时机器被诅咒
    private java.util.UUID owner;

    public SpiritCatalyzerBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPIRIT_CATALYZER_BE.get(), pos, state);
    }

    public java.util.UUID getOwner() { return owner; }
    public void setOwner(java.util.UUID owner) { this.owner = owner; }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritCatalyzerBlockEntity be) {
        boolean wasLit = state.getValue(SpiritCatalyzerBlock.LIT);

        be.pullEnergy(level, pos);
        be.autoOutput(level, pos);
        be.autoInput(level, pos);

        CurseMode mode = CurseHelper.getMode(level, be.owner);
        int totalTime = CurseHelper.time(CRAFT_TIME, mode);
        int fePerTick = (int) Math.ceil(CRAFT_FE / (double) CRAFT_TIME);

        ItemStack input = be.items.getStackInSlot(0);
        ItemStack catalyst = be.items.getStackInSlot(1);
        ItemStack output = be.items.getStackInSlot(2);

        boolean hasInput = input.getCount() >= RAW_PER_CRAFT;
        boolean hasCatalyst = catalyst.getCount() >= CATALYST_PER_CRAFT;
        int out = CurseHelper.output(OUTPUT_PER_CRAFT, mode);
        boolean fits = out > 0
                && (output.isEmpty()
                    || (output.getItem() == GoldWorks.PURIFIED_SPIRIT_GOLD.get()
                        && output.getCount() + out <= output.getMaxStackSize()));
        boolean hasEnergy = be.energy.getEnergyStored() >= fePerTick;

        boolean canCraft = hasInput && hasCatalyst && fits && hasEnergy;
        if (canCraft) {
            be.energy.extractEnergy(fePerTick, false);
            be.progress++;
            if (be.progress >= totalTime) {
                be.progress = 0;
                input.shrink(RAW_PER_CRAFT);
                catalyst.shrink(CATALYST_PER_CRAFT);
                if (CurseHelper.rollVanish(mode, level)) {
                    // 诅咒：产物直接消失，料白催了
                } else {
                    int grown = out + (CurseHelper.rollBonus(mode, level) ? out : 0);
                    if (output.isEmpty()) {
                        be.items.setStackInSlot(2, new ItemStack(GoldWorks.PURIFIED_SPIRIT_GOLD.get(), grown));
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
            level.setBlock(pos, state.setValue(SpiritCatalyzerBlock.LIT, lit), 3);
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

    // ===== 被动输出：把纯净原石推进相邻容器（扳手设为输入/关闭的面不推）=====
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
                    items.setStackInSlot(2, realRemain);
                    if (realRemain.isEmpty()) return;
                    output = realRemain;
                }
            }
        }
    }

    // ===== 被动输入：从相邻容器拉原料和催化剂 =====
    private void autoInput(Level level, BlockPos pos) {
        tryPull(level, pos, 0, stack -> stack.is(GoldWorks.RAW_SPIRIT_GOLD.get())); // 原石
        tryPull(level, pos, 1, stack -> stack.is(GoldWorks.SPIRIT_CATALYST.get())); // 催化剂
    }

    private void tryPull(Level level, BlockPos pos, int slot, java.util.function.Predicate<ItemStack> want) {
        ItemStack current = items.getStackInSlot(slot);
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
                if (stack.isEmpty() || !want.test(stack)) continue;
                if (!current.isEmpty() && !ItemStack.isSameItemSameTags(current, stack)) continue;
                ItemStack taken = handler.extractItem(s, 1, false);
                if (taken.isEmpty()) continue;
                ItemStack remain = items.insertItem(slot, taken, false);
                if (!remain.isEmpty()) handler.insertItem(s, remain, false); // 保险：塞不进就还回去
                return;
            }
        }
    }

    public ItemStackHandler getItems() {
        return items;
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
        if (cap == ForgeCapabilities.ENERGY) return energyLazy.cast();
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            int mode = faceMode(side);
            if (mode == IWrenchConfigurable.MODE_NONE) return LazyOptional.empty().cast();
            if (mode == IWrenchConfigurable.MODE_INPUT) return itemInsertLazy.cast();
            if (mode == IWrenchConfigurable.MODE_OUTPUT) return itemExtractLazy.cast();
            return autoItemsLazy.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        autoItemsLazy.invalidate();
        energyLazy.invalidate();
        itemInsertLazy.invalidate();
        itemExtractLazy.invalidate();
    }

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SpiritCatalyzerMenu(id, inv, this);
    }

    // ===== 进度同步到界面 =====
    @Override
    public int get(int index) {
        return switch (index) {
            case 0 -> progress;
            case 1 -> level != null && !level.isClientSide
                    ? CurseHelper.time(CRAFT_TIME, CurseHelper.getMode(level, owner))
                    : syncedTime;
            case 2 -> energy.getEnergyStored();
            case 3 -> CAPACITY;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        switch (index) {
            case 0 -> progress = value;
            case 1 -> syncedTime = value;
            // 2/3 电量由数据槽自动同步，客户端只读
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
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putIntArray("FaceModes", faceModes);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        progress = tag.getInt("Progress");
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
