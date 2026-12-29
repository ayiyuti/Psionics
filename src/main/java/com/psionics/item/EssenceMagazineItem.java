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
 * 精魄弹匣：灵能枪的强化配件。
 * 手持弹匣右键灵能枪安装，装上后接下来 8 发术式弹伤害翻倍，
 * 打完自动失效。用普通精魄 + 灵灾精魄合成。
 */
public class EssenceMagazineItem extends Item {

    public EssenceMagazineItem(Properties props) {
        super(props);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tips, TooltipFlag flag) {
        tips.add(Component.translatable("item.goldworks.essence_magazine.desc1")
                .withStyle(ChatFormatting.GRAY));
        tips.add(Component.translatable("item.goldworks.essence_magazine.desc2")
                .withStyle(ChatFormatting.GRAY));
    }
}
