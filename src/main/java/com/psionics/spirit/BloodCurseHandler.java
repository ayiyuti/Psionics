package com.psionics.spirit;

import com.psionics.GoldWorks;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 血的诅咒的运行时效果：
 * - 诅咒期间所有中立生物对玩家直接敌对（Angerable 类走愤怒机制，被动生物惊慌逃离）
 * - 诅咒期间所有负面效果时长翻倍
 * - 诅咒期间被火焰灼烧时间翻倍
 */
@Mod.EventBusSubscriber(modid = GoldWorks.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BloodCurseHandler {

    /** 重入标记：翻倍后重新挂效果时会再触发 Applied 事件，避免无限翻倍 */
    private static final ThreadLocal<Boolean> DOUBLING = ThreadLocal.withInitial(() -> false);

    /** 给玩家挂血的诅咒（5 分钟，重复使用刷新）；首次附带提示 */
    public static void applyTo(Player player) {
        if (player.level().isClientSide) return;
        if (!player.hasEffect(GoldWorks.BLOOD_CURSE.get())) {
            player.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable("msg.goldworks.blood_curse_applied"), true);
        }
        player.addEffect(new MobEffectInstance(GoldWorks.BLOOD_CURSE.get(), 6000, 0, false, true));
    }

    /** 给指定点附近（半径内）的所有玩家挂血的诅咒（发射器等自动装置使用血灵能时调用） */
    public static void applyToNearby(net.minecraft.server.level.ServerLevel level,
                                     net.minecraft.world.phys.Vec3 center, double radius) {
        for (Player p : level.players()) {
            if (p.distanceToSqr(center) <= radius * radius) {
                applyTo(p);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        if (!entity.hasEffect(GoldWorks.BLOOD_CURSE.get())) return;

        // 火焰灼烧时间翻倍：每 tick 补回 1 tick 燃烧时间
        if (entity.isOnFire()) {
            entity.setRemainingFireTicks(entity.getRemainingFireTicks() + 1);
        }

        // 中立生物敌对：每秒刷新一次
        if (entity.tickCount % 20 != 0 || !(entity instanceof Player player)) return;

        double range = 32.0;
        var mobs = player.level().getEntitiesOfClass(PathfinderMob.class,
                AABB.ofSize(player.position(), range * 2, 32, range * 2),
                m -> m.isAlive() && !(m instanceof Monster));

        for (PathfinderMob mob : mobs) {
            if (mob instanceof net.minecraft.world.entity.monster.Enemy) continue; // 本来就敌对
            if (mob instanceof NeutralMob neutralMob) {
                // 狼、蜜蜂、铁傀儡、猪灵、末影人、山羊、北极熊等：走愤怒机制
                neutralMob.setPersistentAngerTarget(player.getUUID());
                neutralMob.setRemainingPersistentAngerTime(600);
                mob.setTarget(player);
            } else {
                // 牛羊猪鸡等被动生物：记仇（会惊慌逃离）；有攻击 AI 的中立生物（羊驼等）会反击
                mob.setLastHurtByMob(player);
                mob.setTarget(player);
            }
        }
    }

    /** 诅咒期间：新挂的负面效果时长翻倍（Applicable 在效果真正生效前触发，可拦截改写） */
    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (DOUBLING.get()) return;
        LivingEntity entity = event.getEntity();
        if (entity == null || entity.level().isClientSide) return;
        if (!entity.hasEffect(GoldWorks.BLOOD_CURSE.get())) return;

        MobEffectInstance inst = event.getEffectInstance();
        if (inst == null || inst.getEffect() == GoldWorks.BLOOD_CURSE.get()) return;
        if (inst.getEffect().isBeneficial()) return;

        DOUBLING.set(true);
        try {
            event.setResult(Event.Result.DENY);
            entity.addEffect(new MobEffectInstance(inst.getEffect(),
                    inst.getDuration() * 2, inst.getAmplifier(), inst.isAmbient(), inst.isVisible()));
        } finally {
            DOUBLING.set(false);
        }
    }
}
