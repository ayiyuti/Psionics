package com.psionics.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 创造术士发射器：术士发射器的创造档版本，内置无限灵能——
 * 开火不检查也不消耗灵能，其余能力（弹匣、术式核心、插件、染色、武器配置台）与普通版完全一致。
 * 无合成配方，创造栏获取。
 */
public class CreativeSpiritGunItem extends SpiritGunItem {

    public CreativeSpiritGunItem(Properties props) {
        super(props);
    }

    @Override
    public boolean hasInfiniteEnergy(ItemStack gun) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("弹匣: " + countRounds(stack) + " / " + magSize(stack)
                + "（插件 " + pluginTierName(getMagPlugin(stack)) + "）")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tip.add(Component.literal("灵能: ∞（创造级，开火不消耗）")
                .withStyle(ChatFormatting.GOLD));
        tip.add(Component.literal("染色: " + getColorName(stack))
                .withStyle(colorFormatting(stack)));
        tip.add(Component.translatable("item.goldworks.spirit_gun.desc1").withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("item.goldworks.spirit_gun.desc2").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return false; // 无限灵能，不显示能量条
    }
}
