package com.psionics.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 财神符：和穷神之戒一起带，诅咒全部翻转为增益 */
public class FortuneTalismanItem extends Item {
    public FortuneTalismanItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.goldworks.fortune_talisman.desc1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.goldworks.fortune_talisman.desc2").withStyle(ChatFormatting.GOLD));
    }
}
