package com.psionics.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.ChatFormatting;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 术式片段：PSI 风格拼装术式的最小单元。
 * pieceId 为效果（bolt/burn/heal/blink）或修饰符（damage_up/radius/pierce/multishot）。
 * 片段本身是可复用的「图样」，放进术式编辑台的材料架即可在画布里反复摆放，编译时不消耗。
 */
public class SpellPieceItem extends Item {

    private final String pieceId;

    public SpellPieceItem(String pieceId, Properties props) {
        super(props);
        this.pieceId = pieceId;
    }

    public String pieceId() { return pieceId; }

    public boolean isEffect() { return com.psionics.spell.SpellGraph.isEffect(pieceId); }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal(com.psionics.spell.SpellGraph.pieceName(pieceId)
                + (isEffect() ? "（效果）" : "（修饰符，紧挨效果摆放）"))
                .withStyle(ChatFormatting.AQUA));
        tip.add(Component.literal("耗能 +" + com.psionics.spell.SpellGraph.baseCost(pieceId))
                .withStyle(ChatFormatting.GRAY));
    }
}
