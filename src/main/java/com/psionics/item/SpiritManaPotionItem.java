package com.psionics.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 灵能魔药：喝下后恢复铁魔法（Iron's Spells 'n Spellbooks）的魔力。
 * 仅在装了铁魔法时注册（见 GoldWorks.HAS_IRONS_SPELLBOOKS），
 * 恢复量 MANA_RESTORE 写成常量方便以后调。
 */
public class SpiritManaPotionItem extends Item {

    /** 喝一瓶恢复的铁魔法魔力点数 */
    public static final float MANA_RESTORE = 100.0F;

    public SpiritManaPotionItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            boolean ok = com.psionics.compat.IronsSpellsCompat.addMana(player, MANA_RESTORE);
            if (ok) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8F, 1.0F);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                return InteractionResultHolder.consume(stack);
            }
            // 反射失败（版本不匹配等）：不消耗，安静返回失败
            return InteractionResultHolder.fail(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, true);
    }
}
