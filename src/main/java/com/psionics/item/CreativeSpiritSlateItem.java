package com.psionics.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 创造灵能石板：创造模式专用的"无限电池板"。
 * 供能时灵能不会被消耗，能量条永远满格。
 * 不给合成配方，只能从创造栏拿。
 */
public class CreativeSpiritSlateItem extends SpiritSlateItem {

    public CreativeSpiritSlateItem(Properties props) {
        super(props);
    }

    /** 这块石板是不是创造石板（供能方判断用） */
    public static boolean isCreative(ItemStack stack) {
        return stack.getItem() instanceof CreativeSpiritSlateItem;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("灵能: ∞（不会被消耗）").withStyle(ChatFormatting.GOLD));
        tip.add(Component.translatable("item.goldworks.creative_spirit_slate.desc").withStyle(ChatFormatting.GRAY));
    }

    // 能量条：永远满格、金色
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return 13;
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xFFD700;
    }
}
