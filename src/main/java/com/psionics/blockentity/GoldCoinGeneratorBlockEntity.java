package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.block.GoldCoinGeneratorBlock;
import com.psionics.coin.CoinRegistry;
import com.psionics.curse.CurseHelper;
import com.psionics.curse.CurseMode;
import com.psionics.menu.GoldCoinGeneratorMenu;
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

public class GoldCoinGeneratorBlockEntity extends BlockEntity implements MenuProvider, ContainerData, IWrenchConfigurable {
    // ===== 数值想改就改这里 =====
    public static final int CAPACITY = 100_000;   // 存电上限（FE）
    public static final int FE_PER_TICK = 20;     // 每 tick 发多少电
    public static final int BURN_TICKS = 100;     // 每枚金币发电时长（100 tick = 5 秒，共 2000 FE）
    public static final int MAX_EXTRACT = 512;    // 每次最多对外输出多少

    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return CoinRegistry.isCoin(stack); // 认所有钱币标签或登记表里的物品
        }
    };

    private final MachineEnergy energy = new MachineEnergy();
    private LazyOptional<?> energyLazy = LazyOptional.of(() -> energy);
    private int burnTicks = 0;
    // 主人识别：谁放下的机器归谁，主人带穷神之戒时机器被诅咒
    private java.util.UUID owner;

    public java.util.UUID getOwner() { return owner; }
    public void setOwner(java.util.UUID owner) { this.owner = owner; }

    // 每个面的模式（下标 = Direction.ordinal()），默认双向
    private final int[] faceModes = new int[6];

    public GoldCoinGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.GENERATOR_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GoldCoinGeneratorBlockEntity be) {
        // 灵压过高：普通机器直接停运
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel
                && com.psionics.spirit.SpiritEnvironmentEffects.machineBlocked(serverLevel, pos)) return;
        boolean wasLit = state.getValue(GoldCoinGeneratorBlock.LIT);

        be.autoInput(level, pos);

        CurseMode mode = CurseHelper.getMode(level, be.owner);
        // 诅咒：发电功率减半；反转：功率加倍
        int perTick = CurseHelper.output(FE_PER_TICK, mode);

        if (be.burnTicks > 0) {
            be.burnTicks--;
            be.energy.addEnergy(perTick);
        }
        if (be.burnTicks <= 0 && be.energy.getEnergyStored() < CAPACITY) {
            for (int i = 0; i < be.items.getSlots(); i++) {
                ItemStack coin = be.items.getStackInSlot(i);
                int value = CoinRegistry.getValue(coin);
                if (value > 0) {
                    coin.shrink(1);
                    if (CurseHelper.rollVanish(mode, level)) {
                        be.burnTicks = 0; // 诅咒：这枚钱的电直接没了
                    } else {
                        int ticks = BURN_TICKS * value;
                        if (CurseHelper.rollBonus(mode, level)) ticks *= 2;
                        if (CurseHelper.rollDouble(mode, level)) ticks *= 2;
                        be.burnTicks = ticks; // 面值越高的钱币发越多的电
                    }
                    if (CurseHelper.rollExplode(mode, level)) {
                        CurseHelper.explode(level, pos);
                        return;
                    }
                    break;
                }
            }
        }

        boolean lit = be.burnTicks > 0;
        if (lit != wasLit) {
            level.setBlock(pos, state.setValue(GoldCoinGeneratorBlock.LIT, lit), 3);
        }
        be.setChanged();
    }

    // ===== 被动输入：从相邻容器拉钱币（扳手设为输出/关闭的面不拉）=====
    private void autoInput(Level level, BlockPos pos) {
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack current = items.getStackInSlot(slot);
            if (current.getCount() >= current.getMaxStackSize() && !current.isEmpty()) continue;
            for (Direction dir : Direction.values()) {
                int mode = faceMode(dir);
                if (mode == IWrenchConfigurable.MODE_OUTPUT || mode == IWrenchConfigurable.MODE_NONE) continue;
                BlockEntity neighbor = level.getBlockEntity(pos.relative(dir));
                if (neighbor == null) continue;
                IItemHandler handler = neighbor.getCapability(ForgeCapabilities.ITEM_HANDLER, dir.getOpposite()).orElse(null);
                if (handler == null) continue;
                for (int s = 0; s < handler.getSlots(); s++) {
                    ItemStack stack = handler.getStackInSlot(s);
                    if (stack.isEmpty() || !CoinRegistry.isCoin(stack)) continue;
                    if (!current.isEmpty() && !ItemStack.isSameItemSameTags(current, stack)) continue;
                    ItemStack taken = handler.extractItem(s, 1, false);
                    if (taken.isEmpty()) continue;
                    ItemStack remain = items.insertItem(slot, taken, false);
                    if (!remain.isEmpty()) handler.insertItem(s, remain, false); // 保险：塞不进就还回去
                    current = items.getStackInSlot(slot);
                }
            }
        }
    }

    public int getEnergyStored() {
        return energy.getEnergyStored();
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    private class MachineEnergy extends EnergyStorage {
        MachineEnergy() {
            super(CAPACITY, 0, MAX_EXTRACT);
        }
        void addEnergy(int amount) {
            energy = Math.min(capacity, energy + amount);
        }
        void setEnergy(int value) {
            energy = Math.min(capacity, Math.max(0, value));
        }
    }

    // 自动化接口：漏斗/管道只能塞钱币，不能抽走
    private final IItemHandler autoItems = new IItemHandler() {
        @Override public int getSlots() { return items.getSlots(); }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!CoinRegistry.isCoin(stack)) return stack;
            return items.insertItem(slot, stack, simulate);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY; // 钱币不能被管道抽走
        }
        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return CoinRegistry.isCoin(stack); }
    };
    private final LazyOptional<IItemHandler> autoItemsLazy = LazyOptional.of(() -> autoItems);

    // 扳手按面模式包装的物品接口（只进 / 只出）
    private final LazyOptional<IItemHandler> itemInsertLazy = LazyOptional.of(() -> FilterHandlers.insertOnly(autoItems));
    private final LazyOptional<IItemHandler> itemExtractLazy = LazyOptional.of(() -> FilterHandlers.extractOnly(autoItems));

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
        if (cap == ForgeCapabilities.ENERGY) {
            if (mode == IWrenchConfigurable.MODE_NONE) return LazyOptional.empty().cast();
            return energyLazy.cast();
        }
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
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
    public void reviveCaps() {
        super.reviveCaps();
        energyLazy = LazyOptional.of(() -> energy);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.goldworks.gold_coin_generator");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new GoldCoinGeneratorMenu(id, inv, this);
    }

    // ===== 能量同步到界面 =====
    @Override
    public int get(int index) {
        return energy.getEnergyStored();
    }

    @Override
    public void set(int index, int value) {
        // 客户端收到数据槽同步包时会调用这里，把值写回能量字段，界面才能动
        if (index == 0) energy.setEnergy(value);
    }

    @Override
    public int getCount() {
        return 1;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putInt("BurnTicks", burnTicks);
        tag.putIntArray("FaceModes", faceModes);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        energy.setEnergy(tag.getInt("Energy"));
        burnTicks = tag.getInt("BurnTicks");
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
