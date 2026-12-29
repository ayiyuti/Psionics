package com.psionics.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** 穷神之戒：带着它，你放下的所有机器都被诅咒 */
public class PovertyRingItem extends Item {
    public PovertyRingItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.goldworks.poverty_ring.desc1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.goldworks.poverty_ring.desc2").withStyle(ChatFormatting.DARK_RED));
        tooltip.add(Component.translatable("item.goldworks.poverty_ring.desc3").withStyle(ChatFormatting.GOLD));
    }
}
