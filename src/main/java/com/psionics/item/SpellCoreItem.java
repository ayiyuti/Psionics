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
 * 术式核心：聚合台合成的"提前编辑好的术式"，装进灵能枪决定弹道效果。
 * 弹种：bolt 灵能弹 / burn 灼烧弹 / heal 治愈弹 / blink 跃迁弹。
 */
public class SpellCoreItem extends Item {

    private final String spell;

    public SpellCoreItem(String spell, Properties props) {
        super(props);
        this.spell = spell;
    }

    public String getSpell() {
        return spell;
    }

    /** 该术式单发消耗的枪内灵能 */
    public int energyCost() {
        return switch (spell) {
            case "burn" -> 80;
            case "heal" -> 120;
            case "blink" -> 150;
            default -> 50;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("item.goldworks.spell_core_" + spell + ".desc")
                .withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("单发消耗灵能: " + energyCost()).withStyle(ChatFormatting.GRAY));
        tip.add(Component.translatable("item.goldworks.spell_core.desc2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
