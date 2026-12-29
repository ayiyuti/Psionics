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
 * 铸造模板：放进修铸机的模板格，决定铸出什么形状。
 * 模板不消耗，可反复使用。
 */
public class MoldItem extends Item {
    public MoldItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(stack.getItem() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
