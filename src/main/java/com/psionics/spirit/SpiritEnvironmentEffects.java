package com.psionics.spirit;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 灵能环境设定：环境灵能是限制和前提，不同灵能含量造成不同效果（连续梯度）。
 *
 * - 灵压过高（环境灵能 >= 100）：
 *   · 玩家移速减慢（缓慢 I，持续刷新）；
 *   · 魔法类设备效率加强（灵能枪/权杖开火能耗降低，最低打五折）；
 *   · 武器威力增加（术式伤害最高 +50%）；
 *   · 普通机器设备直接停运（金币系列机器；灵能系列靠消耗灵能运行，不受影响）。
 * - 灵能含量过低（环境灵能 < 10）：魔法类装置无法使用（术式无法凝聚）。
 */
public class SpiritEnvironmentEffects {

    /** 灵压过高阈值：环境灵能达到该值时进入灵压过高状态 */
    public static final int HIGH_PRESSURE = 100;
    /** 灵能过低阈值：环境灵能低于该值时魔法类装置无法使用 */
    public static final int LOW_LIMIT = 10;

    /** 某位置当前的环境灵能读数 */
    public static int ambientAt(ServerLevel level, BlockPos pos) {
        return SpiritAmbientState.effectiveEnergy(level, pos.getX(), pos.getZ());
    }

    /** 灵压是否过高 */
    public static boolean isHighPressure(ServerLevel level, BlockPos pos) {
        return ambientAt(level, pos) >= HIGH_PRESSURE;
    }

    /** 环境灵能是否低到魔法类装置无法使用 */
    public static boolean magicUsable(ServerLevel level, BlockPos pos) {
        return ambientAt(level, pos) >= LOW_LIMIT;
    }

    /**
     * 武器威力加成（术式伤害倍率）：随环境灵能线性上升，
     * 100 灵压时最高 1.5 倍。shooter 为空时不加成。
     */
    public static float weaponPower(ServerLevel level, LivingEntity shooter) {
        if (shooter == null) return 1.0F;
        int ambient = ambientAt(level, shooter.blockPosition());
        return 1.0F + Math.min(ambient, HIGH_PRESSURE) / (float) HIGH_PRESSURE * 0.5F;
    }

    /**
     * 魔法类设备效率（开火能耗系数）：灵压越高越省灵能，
     * 100 灵压时最低打五折。
     */
    public static float deviceEfficiency(ServerLevel level, LivingEntity user) {
        if (user == null) return 1.0F;
        int ambient = ambientAt(level, user.blockPosition());
        return 1.0F - Math.min(ambient, HIGH_PRESSURE) / (float) HIGH_PRESSURE * 0.5F;
    }

    /** 普通机器（金币系列）在灵压过高时直接停运 */
    public static boolean machineBlocked(ServerLevel level, BlockPos pos) {
        return ambientAt(level, pos) >= HIGH_PRESSURE;
    }

    /**
     * 灵压过高时玩家移速减慢：服务端每秒刷新一次缓慢 I（无粒子、不显示图标粒子），
     * 环境灵能回落后效果自然到期。
     */
    @Mod.EventBusSubscriber(modid = "goldworks", bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class PlayerTicker {
        @SubscribeEvent
        public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Level level = event.player.level();
            if (level.isClientSide) return;
            if (level.getGameTime() % 20 != 0) return;
            if (!(level instanceof ServerLevel serverLevel)) return;
            ServerPlayer player = (ServerPlayer) event.player;
            if (player.isSpectator()) return;
            if (ambientAt(serverLevel, player.blockPosition()) >= HIGH_PRESSURE) {
                player.addEffect(new MobEffectInstance(
                        MobEffects.MOVEMENT_SLOWDOWN, 60, 0, true, false));
            }
        }
    }
}
