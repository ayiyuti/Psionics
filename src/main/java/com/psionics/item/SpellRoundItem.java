package com.psionics.item;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 术式弹：术法编辑台的产物，装进术士发射器弹匣的"弹药"。
 * NBT "Spell" 记录编辑好的术式（bolt/burn/heal/blink），
 * 空串表示空白（理论上不会出现，编辑台必然写入术式）。
 */
public class SpellRoundItem extends Item {

    public SpellRoundItem(Properties props) {
        super(props);
    }

    public static String getSpell(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? "" : tag.getString("Spell");
    }

    public static void setSpell(ItemStack stack, String spell) {
        stack.getOrCreateTag().putString("Spell", spell);
    }

    public static String spellName(String spell) {
        return switch (spell) {
            case "burn" -> "灼烧";
            case "heal" -> "治愈";
            case "blink" -> "跃迁";
            case "bolt" -> "灵能";
            default -> "空白";
        };
    }

    /** 术式弹显示名：带 SpellGraph 的自定义术式返回完整描述（如「灵能弹·增幅 → 灼烧·范围」） */
    public static String displayName(ItemStack stack) {
        com.psionics.spell.SpellGraph graph = com.psionics.spell.SpellGraph.fromRound(stack);
        if (graph != null) return graph.describe();
        return spellName(getSpell(stack));
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("术式弹·" + displayName(stack));
    }

    /** 术式弹的显示色（物品名称/提示用，与粒子染色一致） */
    public static int spellColor(String spell) {
        return switch (spell) {
            case "burn" -> 0xFF7030;
            case "heal" -> 0xFF60A0;
            case "blink" -> 0xA060FF;
            case "bolt" -> 0x40E0FF;
            default -> 0x9A9A9A;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("术式: " + displayName(stack))
                .withStyle(ChatFormatting.AQUA));
        tip.add(Component.translatable("item.goldworks.spell_round.desc").withStyle(ChatFormatting.GRAY));
    }
}
