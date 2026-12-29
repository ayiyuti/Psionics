package com.psionics.item;

import com.psionics.GoldWorks;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 术式增幅水晶：右键术式发射器嵌入（最多 3 颗），
 * 每颗射程 +8、耗能 -10%；潜行 + 水晶右键取出一颗退回背包。
 */
public class SpellAmplifierItem extends Item {

    public SpellAmplifierItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        // 空中右键不做任何事（嵌入/取出都在发射器上操作）
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    /** 在发射器方块上的交互由 SpellEmitterBlock.use 调用 */
    public static void install(Level level, net.minecraft.core.BlockPos pos, Player player,
                               com.psionics.blockentity.SpellEmitterBlockEntity emitter, ItemStack held) {
        if (level.isClientSide) return;
        if (player.isShiftKeyDown()) {
            // 潜行 + 水晶：取出一颗退回背包
            if (emitter.removeAmplifier()) {
                ItemStack back = new ItemStack(GoldWorks.SPELL_AMPLIFIER.get());
                if (!player.getInventory().add(back)) {
                    level.addFreshEntity(new ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, back));
                }
                level.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                        SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 0.8F, 1.0F);
                player.displayClientMessage(Component.literal(
                        "取出一颗增幅水晶（剩余 " + emitter.getAmplifiers() + "/" + emitter.MAX_AMPLIFIERS + "）"), true);
            } else {
                player.displayClientMessage(Component.literal("发射器里没有增幅水晶"), true);
            }
            return;
        }
        // 普通右键：嵌入
        if (emitter.getAmplifiers() >= emitter.MAX_AMPLIFIERS) {
            player.displayClientMessage(Component.literal(
                    "增幅水晶已嵌满（" + emitter.MAX_AMPLIFIERS + " 颗），潜行 + 水晶右键可取出"), true);
            return;
        }
        emitter.addAmplifier();
        held.shrink(1);
        level.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.6F);
        player.displayClientMessage(Component.literal(String.format(
                "已嵌入增幅水晶（%d/%d）：射程 +8，耗能 -10%%",
                emitter.getAmplifiers(), emitter.MAX_AMPLIFIERS)), true);
    }
}
