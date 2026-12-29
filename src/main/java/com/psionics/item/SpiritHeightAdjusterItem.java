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
 * 灵能高度调整器：右键灵能台座循环调整展示物高度。
 * 从灵能权杖上拆出来的独立功能，权杖只管充能模式。
 */
public class SpiritHeightAdjusterItem extends Item {

    public SpiritHeightAdjusterItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.goldworks.spirit_height_adjuster.desc1").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("item.goldworks.spirit_height_adjuster.desc2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
