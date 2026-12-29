package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.block.GoldFurnaceBlock;
import com.psionics.coin.CoinRegistry;
import com.psionics.curse.CurseHelper;
import com.psionics.curse.CurseMode;
import com.psionics.menu.GoldFurnaceMenu;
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
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.SimpleContainer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import java.util.Optional;

public class GoldFurnaceBlockEntity extends BlockEntity implements MenuProvider, ContainerData, IWrenchConfigurable {
    // ===== 数值想改就改这里 =====
    public static final int BURN_TIME_PER_COIN = 1600; // 每枚金币燃烧时长（1600 tick = 80 秒，和煤一样）
    public static final int COOK_TIME_TOTAL = 200;     // 烧一个物品的时间（和原版熔炉一样）

    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == 2) return false;                       // 输出格不能塞东西
            if (slot == 1) return CoinRegistry.isCoin(stack); // 燃料格收所有钱币
            return true;
        }
    };

    // 自动化接口：漏斗/管道只能塞原料和钱币，只能取成品
    private final IItemHandler autoItems = new IItemHandler() {
        @Override public int getSlots() { return 3; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot == 2 || !items.isItemValid(slot, stack)) return stack;
            return items.insertItem(slot, stack, simulate);
        }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 2) return ItemStack.EMPTY; // 原料和钱币不能被管道抽走
            return items.extractItem(slot, amount, simulate);
        }
        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot != 2 && items.isItemValid(slot, stack); }
    };
    private final LazyOptional<IItemHandler> autoItemsLazy = LazyOptional.of(() -> autoItems);

    private final EnergyStorage dummyEnergy = new EnergyStorage(0);
    private LazyOptional<?> energyLazy = LazyOptional.of(() -> dummyEnergy);
    private int cookTime = 0;
    private int burnTime = 0;
    private int burnTimeTotal = 0;
    // 客户端收到的总烧制时间（数据槽同步），进度条分母用
    private int syncedCookTotal = COOK_TIME_TOTAL;
    // 主人识别：谁放下的机器归谁，主人带穷神之戒时机器被诅咒
    private java.util.UUID owner;

    public java.util.UUID getOwner() { return owner; }
    public void setOwner(java.util.UUID owner) { this.owner = owner; }

    // 扳手按面模式包装的物品接口（只进 / 只出）
    private final LazyOptional<IItemHandler> itemInsertLazy = LazyOptional.of(() -> FilterHandlers.insertOnly(autoItems));
    private final LazyOptional<IItemHandler> itemExtractLazy = LazyOptional.of(() -> FilterHandlers.extractOnly(autoItems));

    // 每个面的模式（下标 = Direction.ordinal()），默认双向
    private final int[] faceModes = new int[6];

    public GoldFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.FURNACE_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GoldFurnaceBlockEntity be) {
        // 灵压过高：普通机器直接停运
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel
                && com.psionics.spirit.SpiritEnvironmentEffects.machineBlocked(serverLevel, pos)) return;
        boolean wasLit = state.getValue(GoldFurnaceBlock.LIT);

        be.autoOutput(level, pos);
        be.autoInput(level, pos);

        ItemStack input = be.items.getStackInSlot(0);
        ItemStack output = be.items.getStackInSlot(2);

        SmeltingRecipe recipe = null;
        if (!input.isEmpty()) {
            Optional<SmeltingRecipe> found = level.getRecipeManager()
                    .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(input), level);
            if (found.isPresent()) recipe = found.get();
        }

        boolean canCook = false;
        if (recipe != null) {
            ItemStack result = recipe.getResultItem(level.registryAccess());
            canCook = output.isEmpty()
                    || (ItemStack.isSameItemSameTags(output, result)
                        && output.getCount() + result.getCount() <= output.getMaxStackSize());
        }

        if (be.burnTime > 0) be.burnTime--;

        if (be.burnTime <= 0 && canCook) {
            ItemStack fuel = be.items.getStackInSlot(1);
            int value = CoinRegistry.getValue(fuel);
            if (value > 0) {
                fuel.shrink(1);
                be.burnTimeTotal = BURN_TIME_PER_COIN * value; // 面值越高的钱币烧越久
                be.burnTime = be.burnTimeTotal;
            }
        }

        CurseMode mode = CurseHelper.getMode(level, be.owner);
        int cookTotal = CurseHelper.time(COOK_TIME_TOTAL, mode);

        if (be.burnTime > 0 && canCook) {
            be.cookTime++;
            if (be.cookTime >= cookTotal) {
                be.cookTime = 0;
                ItemStack result = recipe.getResultItem(level.registryAccess());
                if (CurseHelper.rollVanish(mode, level)) {
                    // 诅咒：成品直接消失，原料白烧了
                } else {
                    int bonus = (CurseHelper.rollBonus(mode, level) ? 1 : 0) + (CurseHelper.rollDouble(mode, level) ? 1 : 0);
                    int cap = output.isEmpty() ? result.getMaxStackSize() : output.getMaxStackSize() - output.getCount();
                    int n = Math.min(result.getCount() + bonus, cap);
                    if (output.isEmpty()) {
                        ItemStack out = result.copy();
                        out.setCount(n);
                        be.items.setStackInSlot(2, out);
                    } else {
                        output.grow(n);
                    }
                }
                input.shrink(1);
                if (CurseHelper.rollExplode(mode, level)) {
                    CurseHelper.explode(level, pos);
                    return;
                }
            }
        } else {
            be.cookTime = 0;
        }

        boolean lit = be.burnTime > 0;
        if (lit != wasLit) {
            level.setBlock(pos, state.setValue(GoldFurnaceBlock.LIT, lit), 3);
        }
        be.setChanged();
    }

    // ===== 被动输出：把成品推进相邻容器（扳手设为输入/关闭的面不推）=====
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

    // ===== 被动输入：从相邻容器拉原料和钱币 =====
    private void autoInput(Level level, BlockPos pos) {
        tryPull(level, pos, 0, stack -> isSmeltable(level, stack));   // 原料
        tryPull(level, pos, 1, CoinRegistry::isCoin);                  // 钱币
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

    private boolean isSmeltable(Level level, ItemStack stack) {
        if (stack.isEmpty()) return false;
        return level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(stack), level)
                .isPresent();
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
        return Component.translatable("block.goldworks.gold_furnace");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new GoldFurnaceMenu(id, inv, this);
    }

    // ===== 进度同步到界面 =====
    @Override
    public int get(int index) {
        return switch (index) {
            case 0 -> cookTime;
            case 1 -> level != null && !level.isClientSide
                    ? CurseHelper.time(COOK_TIME_TOTAL, CurseHelper.getMode(level, owner))
                    : syncedCookTotal;
            case 2 -> burnTime;
            case 3 -> burnTimeTotal;
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        // 客户端收到数据槽同步包时会调用这里，把值写回进度字段，界面才能动
        switch (index) {
            case 0 -> cookTime = value;
            case 1 -> syncedCookTotal = value;
            case 2 -> burnTime = value;
            case 3 -> burnTimeTotal = value;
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
        tag.putInt("CookTime", cookTime);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnTimeTotal", burnTimeTotal);
        tag.putIntArray("FaceModes", faceModes);
        if (owner != null) tag.putUUID("Owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        cookTime = tag.getInt("CookTime");
        burnTime = tag.getInt("BurnTime");
        burnTimeTotal = tag.getInt("BurnTimeTotal");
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
