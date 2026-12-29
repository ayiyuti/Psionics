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
 * 灵能透镜：手持时能看见周围环境的含灵能量（HUD 显示）。
 * 魔法线的入口道具——先看得见灵气，后面才能引导和利用灵气。
 */
public class SpiritLensItem extends Item {

    public SpiritLensItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.goldworks.spirit_lens.desc1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.goldworks.spirit_lens.desc2").withStyle(ChatFormatting.AQUA));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
