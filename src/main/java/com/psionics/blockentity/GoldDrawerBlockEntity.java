package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

/**
 * 存储抽屉：只存一种物品，容量 4096 个。正面渲染物品和存量，管道可对接自动存取。
 */
public class GoldDrawerBlockEntity extends BlockEntity {
    public static final int CAPACITY = 4096;

    /** 存的物品样本（count 恒为 1），空 = 空抽屉 */
    private ItemStack stored = ItemStack.EMPTY;
    private int count = 0;

    private final LazyOptional<IItemHandler> lazy = LazyOptional.of(() -> new DrawerHandler());

    public GoldDrawerBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.DRAWER_BE.get(), pos, state);
    }

    public boolean isEmpty() {
        return stored.isEmpty() || count <= 0;
    }

    public ItemStack getStored() {
        return stored;
    }

    public int getCount() {
        return count;
    }

    /** 存量文本：超过 1000 显示 x.xk */
    public String countText() {
        if (count >= 1000) {
            double k = count / 1000.0;
            return (k >= 100 ? String.format("%.0fk", k) : String.format("%.1fk", k));
        }
        return String.valueOf(count);
    }

    /** 存入物品，返回剩余（未接受部分） */
    public ItemStack insert(ItemStack stack) {
        if (stack.isEmpty()) return stack;
        int accepted;
        if (isEmpty()) {
            accepted = Math.min(stack.getCount(), CAPACITY);
            stored = stack.copyWithCount(1);
        } else if (ItemStack.isSameItemSameTags(stack, stored)) {
            accepted = Math.min(stack.getCount(), CAPACITY - count);
        } else {
            return stack;
        }
        if (accepted > 0) {
            count += accepted;
            setChanged();
        }
        return accepted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - accepted);
    }

    /** 取出一组（不超过物品最大堆叠和存量） */
    public ItemStack takeGroup() {
        if (isEmpty()) return ItemStack.EMPTY;
        int take = Math.min(count, Math.min(stored.getMaxStackSize(), 64));
        ItemStack out = stored.copyWithCount(take);
        count -= take;
        if (count <= 0) {
            count = 0;
            stored = ItemStack.EMPTY;
        }
        setChanged();
        return out;
    }

    public void dropContents(net.minecraft.world.level.Level level, BlockPos pos) {
        if (!isEmpty()) {
            net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    stored.copyWithCount(count));
        }
    }

    // ===== 管道对接 =====
    private class DrawerHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (isEmpty()) return ItemStack.EMPTY;
            // 对外最多展示一组的量，避免超大 count 引发兼容问题
            return stored.copyWithCount(Math.min(count, stored.getMaxStackSize()));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return stack;
            int before = count;
            ItemStack rest;
            if (simulate) {
                // 模拟：算出能接受多少
                if (isEmpty()) {
                    int accepted = Math.min(stack.getCount(), CAPACITY);
                    rest = accepted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - accepted);
                } else if (ItemStack.isSameItemSameTags(stack, stored)) {
                    int accepted = Math.min(stack.getCount(), CAPACITY - count);
                    rest = accepted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - accepted);
                } else {
                    rest = stack;
                }
            } else {
                rest = insert(stack);
            }
            return rest;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (isEmpty() || amount <= 0) return ItemStack.EMPTY;
            int take = Math.min(amount, count);
            if (take <= 0) return ItemStack.EMPTY;
            ItemStack out = stored.copyWithCount(take);
            if (!simulate) {
                count -= take;
                if (count <= 0) {
                    count = 0;
                    stored = ItemStack.EMPTY;
                }
                setChanged();
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return CAPACITY;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isEmpty() || ItemStack.isSameItemSameTags(stack, stored);
        }
    }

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
        if (!isEmpty()) {
            tag.put("Item", stored.save(new CompoundTag()));
            tag.putInt("Count", count);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Item")) {
            stored = ItemStack.of(tag.getCompound("Item"));
            count = tag.getInt("Count");
        } else {
            stored = ItemStack.EMPTY;
            count = 0;
        }
    }

    // ===== 存量变化推送给客户端（正面渲染用）=====
    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
