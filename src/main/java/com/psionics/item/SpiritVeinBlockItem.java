package com.psionics.item;

import com.psionics.block.SpiritVeinBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 灵脉物品：NBT 里带 abundance 时，放置后是对应纯度档位的灵脉。
 * 创造栏里三档各占一格（贫瘠/普通/充盈）。
 */
public class SpiritVeinBlockItem extends BlockItem {
    public SpiritVeinBlockItem(Block block, Properties props) {
        super(block, props);
    }

    @Override
    public BlockState getPlacementState(BlockPlaceContext ctx) {
        BlockState state = super.getPlacementState(ctx);
        if (state == null) return null;
        CompoundTag nbt = ctx.getItemInHand().getTag();
        if (nbt != null && nbt.contains("abundance")) {
            int a = Math.max(0, Math.min(2, nbt.getInt("abundance")));
            state = state.setValue(SpiritVeinBlock.ABUNDANCE, a);
        }
        return state;
    }

    /** 造一个指定纯度档位的灵脉物品（创造栏用）：NBT 同时驱动放置档位和物品图标 */
    public static ItemStack stackOf(int abundance, String name) {
        ItemStack stack = new ItemStack(com.psionics.GoldWorks.SPIRIT_VEIN_ITEM.get());
        stack.getOrCreateTag().putInt("abundance", abundance);
        if (abundance == 0) {
            stack.getOrCreateTag().putInt("CustomModelData", 1); // 模型 overrides：1→贫瘠贴图
        } else if (abundance == 2) {
            stack.getOrCreateTag().putInt("CustomModelData", 2); // 模型 overrides：2→充盈贴图
        } // 普通(1)不带标记，用默认模型
        stack.setHoverName(net.minecraft.network.chat.Component.literal(name));
        return stack;
    }
}
