package com.psionics.curse;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.UUID;

/**
 * 穷神之戒 / 财神符 对机器的影响。
 * 机器记住主人（放置者），主人身上带着穷神之戒时他放的机器全部被诅咒；
 * 同时带财神符则诅咒翻转为增益。主人不在线时机器正常。
 */
public class CurseHelper {
    private static final float VANISH_CHANCE = 0.15F; // 诅咒：15% 产物直接消失
    private static final float BONUS_CHANCE = 0.15F;  // 反转：15% 额外产出
    private static final float EXPLODE_CHANCE = 0.02F; // 诅咒：2% 概率爆炸
    private static final float DOUBLE_CHANCE = 0.02F;  // 反转：2% 概率双倍产出

    /** 判断主人当前给机器带来的状态 */
    public static CurseMode getMode(Level level, UUID owner) {
        if (owner == null || level == null || level.isClientSide) return CurseMode.NONE;
        for (Player p : level.players()) {
            if (p.getUUID().equals(owner)) {
                if (!hasItem(p, GoldWorks.POVERTY_RING.get())) return CurseMode.NONE;
                return hasItem(p, GoldWorks.FORTUNE_TALISMAN.get()) ? CurseMode.BLESSED : CurseMode.CURSED;
            }
        }
        return CurseMode.NONE;
    }

    /** 是否装备着某件饰品：只认 Curios 饰品栏，放背包/副手不生效 */
    public static boolean hasItem(Player p, Item item) {
        if (net.minecraftforge.fml.ModList.get().isLoaded("curios")) {
            return CuriosHooks.hasEquipped(p, item);
        }
        return false;
    }

    /** 生产时间：诅咒加倍，反转减半 */
    public static int time(int base, CurseMode mode) {
        return switch (mode) {
            case CURSED -> base * 2;
            case BLESSED -> Math.max(1, base / 2);
            default -> base;
        };
    }

    /** 产出量：诅咒减半，反转加倍 */
    public static int output(int base, CurseMode mode) {
        return switch (mode) {
            case CURSED -> Math.max(1, base / 2);
            case BLESSED -> base * 2;
            default -> base;
        };
    }

    public static boolean rollVanish(CurseMode mode, Level level) {
        return mode == CurseMode.CURSED && level.random.nextFloat() < VANISH_CHANCE;
    }

    public static boolean rollBonus(CurseMode mode, Level level) {
        return mode == CurseMode.BLESSED && level.random.nextFloat() < BONUS_CHANCE;
    }

    public static boolean rollExplode(CurseMode mode, Level level) {
        return mode == CurseMode.CURSED && level.random.nextFloat() < EXPLODE_CHANCE;
    }

    public static boolean rollDouble(CurseMode mode, Level level) {
        return mode == CurseMode.BLESSED && level.random.nextFloat() < DOUBLE_CHANCE;
    }

    /** 爆炸：机器直接没了，不毁地形不伤人（掉落物走方块自己的 onRemove） */
    public static void explode(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.EXPLOSION, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0);
            sl.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.02);
        }
        level.destroyBlock(pos, false);
    }
}
