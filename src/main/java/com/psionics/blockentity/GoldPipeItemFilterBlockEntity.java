package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 物品过滤阀：只放行设定的物品（拿物品右键设定，空手查看，潜行空手清除），未设定时全部放行。
 */
public class GoldPipeItemFilterBlockEntity extends GoldItemPipeBlockEntity {

    /** 过滤的物品，空 = 不过滤 */
    private ItemStack filterItem = ItemStack.EMPTY;

    public GoldPipeItemFilterBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.ITEM_FILTER_BE.get(), pos, state);
    }

    @Override
    protected boolean allowItem(ItemStack stack) {
        if (filterItem.isEmpty()) return true;
        return ItemStack.isSameItemSameTags(stack, filterItem);
    }

    public void setFilter(ItemStack stack) {
        this.filterItem = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    public ItemStack getFilter() {
        return filterItem;
    }

    /** 当前过滤的物品显示名，未设定返回 null */
    public Component filterName() {
        return filterItem.isEmpty() ? null : filterItem.getHoverName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!filterItem.isEmpty()) {
            tag.put("FilterItem", filterItem.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        filterItem = tag.contains("FilterItem") ? ItemStack.of(tag.getCompound("FilterItem")) : ItemStack.EMPTY;
    }
}
