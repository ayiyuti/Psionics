package com.psionics.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 灵能吊坠：魔法侧饰品（Curios charm 槽）。
 * 未装 Curios 时只是普通物品（无效果）；装了 Curios 由桥接类实现持续回血。
 */
public class SpiritPendantItem extends Item {
    public SpiritPendantItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.goldworks.spirit_pendant.desc1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.goldworks.spirit_pendant.desc2").withStyle(ChatFormatting.GRAY));
    }
}
