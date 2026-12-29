package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 金库：54 格大容量物品存储，无界面，只能通过漏斗/管道被动输入输出（机械动力储物库风格）。
 * 相邻金库自动拼接成组（机械动力风格）：整组共用一个物品池，位置最低的是主库。
 * 拼接后每格堆叠上限 = 64 × 金库数，容量随组大小叠加；管道接口都转发到主库。
 */
public class GoldVaultBlockEntity extends BlockEntity {
    public static final int SLOTS = 54;
    public static final int SLOT_STACK = 64; // 单库每格堆叠上限

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        protected int getStackLimit(int slot, ItemStack stack) {
            return SLOT_STACK * Math.max(1, groupSize);
        }
    };

    // ===== 成组状态 =====
    private BlockPos controllerPos = null; // null = 自己就是主库（或未成组）
    private int groupSize = 1;
    private boolean groupDirty = true;     // 首次 tick 时重建分组

    private final LazyOptional<IItemHandler> lazy = LazyOptional.of(() -> new SharedItemsView());

    public GoldVaultBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.VAULT_BE.get(), pos, state);
    }

    // ===== 成组逻辑 =====

    /** 当前生效的物品池：主库的；没成组就是自己的 */
    private ItemStackHandler activeItems() {
        if (level == null || level.isClientSide) return items;
        GoldVaultBlockEntity c = getControllerBE();
        return c != null ? c.items : items;
    }

    /** 找到主库实体；自己就是主库时返回自身 */
    public GoldVaultBlockEntity getControllerBE() {
        if (controllerPos == null) return isController() ? this : null;
        if (level.getBlockEntity(controllerPos) instanceof GoldVaultBlockEntity c) return c;
        return null;
    }

    private boolean isController() {
        return controllerPos == null || controllerPos.equals(worldPosition);
    }

    public int getGroupSize() {
        return Math.max(1, groupSize);
    }

    /** 标记分组需要重建（放库/拆库/邻块变化时调用） */
    public void markGroupDirty() {
        groupDirty = true;
    }

    /** 重建分组：从自己出发洪泛相邻金库，位置最低的是主库，物品全部汇入主库 */
    private void rebuildGroup() {
        if (level == null) return;
        // 1. 洪泛收集连通的金库
        Set<BlockPos> visited = new HashSet<>();
        List<GoldVaultBlockEntity> component = new ArrayList<>();
        List<BlockPos> queue = new ArrayList<>();
        queue.add(worldPosition);
        visited.add(worldPosition);
        while (!queue.isEmpty()) {
            BlockPos p = queue.remove(queue.size() - 1);
            if (!(level.getBlockEntity(p) instanceof GoldVaultBlockEntity be)) continue;
            component.add(be);
            for (Direction dir : Direction.values()) {
                BlockPos np = p.relative(dir);
                if (visited.add(np) && level.getBlockEntity(np) instanceof GoldVaultBlockEntity) {
                    queue.add(np);
                }
            }
        }
        component.sort(Comparator.comparingInt((GoldVaultBlockEntity b) -> b.worldPosition.getY())
                .thenComparingInt(b -> b.worldPosition.getX())
                .thenComparingInt(b -> b.worldPosition.getZ()));

        // 2. 位置最低（Y 最小，其次 X、Z）的是主库
        GoldVaultBlockEntity controller = component.get(0);
        for (GoldVaultBlockEntity be : component) {
            be.controllerPos = be == controller ? null : controller.worldPosition;
            be.groupSize = component.size();
            be.setChanged();
            if (level.getBlockState(be.worldPosition).getBlock() instanceof com.psionics.block.GoldVaultBlock) {
                level.sendBlockUpdated(be.worldPosition, be.getBlockState(), be.getBlockState(), 2);
            }
        }

        // 3. 成员库的物品汇入主库（每格上限已按新组大小放宽，正常装得下）
        for (GoldVaultBlockEntity be : component) {
            if (be == controller) continue;
            for (int i = 0; i < be.items.getSlots(); i++) {
                ItemStack s = be.items.getStackInSlot(i);
                if (s.isEmpty()) continue;
                ItemStack rest = ItemHandlerHelper.insertItemStacked(controller.items, s, false);
                if (!rest.isEmpty()) {
                    // 极端情况装不下：掉在原地
                    Containers.dropItemStack(level, be.worldPosition.getX() + 0.5, be.worldPosition.getY() + 0.5,
                            be.worldPosition.getZ() + 0.5, rest);
                }
                be.items.setStackInSlot(i, ItemStack.EMPTY);
            }
            be.setChanged();
        }
        controller.setChanged();
    }

    /** 拆库前：如果自己是主库且有物品，把物品挪进相邻金库各自的物品池，避免白丢 */
    public void onBroken() {
        boolean any = false;
        for (int i = 0; i < items.getSlots(); i++) {
            if (!items.getStackInSlot(i).isEmpty()) { any = true; break; }
        }
        if (!any) return;
        // 直接写入邻居自己的物品池（不能走 activeItems()：若自己是主库，会解析回垂死的自己），
        // 之后邻居重建分组时物品会自动汇入新主库
        for (Direction dir : Direction.values()) {
            if (level != null && level.getBlockEntity(worldPosition.relative(dir)) instanceof GoldVaultBlockEntity n) {
                for (int i = 0; i < items.getSlots(); i++) {
                    ItemStack s = items.getStackInSlot(i);
                    if (s.isEmpty()) continue;
                    ItemStack rest = ItemHandlerHelper.insertItemStacked(n.items, s, false);
                    if (!rest.isEmpty()) items.setStackInSlot(i, rest); // 装不下的留着，随后掉落
                    else items.setStackInSlot(i, ItemStack.EMPTY);
                }
                n.markGroupDirty();
                boolean allMoved = true;
                for (int i = 0; i < items.getSlots(); i++) {
                    if (!items.getStackInSlot(i).isEmpty()) { allMoved = false; break; }
                }
                if (allMoved) return; // 全部挪走，收工
            }
        }
        // 四周都没有金库（或没装下），剩余物品保留，破坏时掉落
    }

    public ItemStackHandler getItems() {
        return items;
    }

    /** 破坏时把内容物撒在地上 */
    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack s = items.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, s);
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GoldVaultBlockEntity be) {
        if (be.groupDirty) {
            be.groupDirty = false;
            be.rebuildGroup();
        }
    }

    // ===== 共享物品池视图：所有接口调用都转发到主库 =====
    private class SharedItemsView implements IItemHandler {
        private IItemHandler inner() {
            return activeItems();
        }

        @Override public int getSlots() { return inner().getSlots(); }
        @Override public ItemStack getStackInSlot(int slot) { return inner().getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return inner().insertItem(slot, stack, simulate); }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return inner().extractItem(slot, amount, simulate); }
        @Override public int getSlotLimit(int slot) { return inner().getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return inner().isItemValid(slot, stack); }
    }

    // ===== 管道对接：所有面都暴露物品接口 =====
    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) return lazy.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazy.invalidate();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        if (controllerPos != null) {
            tag.putLong("ControllerPos", controllerPos.asLong());
        }
        tag.putInt("GroupSize", groupSize);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        controllerPos = tag.contains("ControllerPos") ? BlockPos.of(tag.getLong("ControllerPos")) : null;
        groupSize = tag.contains("GroupSize") ? tag.getInt("GroupSize") : 1;
        groupDirty = true; // 读档后重建一次，保证和实际邻居一致
    }
}
