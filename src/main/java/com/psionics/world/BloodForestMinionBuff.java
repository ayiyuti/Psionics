package com.psionics.world;

import com.psionics.GoldWorks;
import com.psionics.compat.GoetyMinionCompat;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 血灵之森 Goety 仆从加成（与 BloodForestMobBoost 的一刀切翻倍分开）：
 * - 仆从在血灵之森内获得「血灵狂化」效果（全属性翻倍，见 BloodFrenzyEffect）；
 * - 在群系内时效果剩余时间每秒刷新回 5 分钟，等效常驻；
 * - 离开群系后效果自然倒数，5 分钟后失效（原版自动卸掉属性修饰符）；
 * - 血灵石板改地（台座充能把周围 32 格变成血灵之森）天然被本判定覆盖，
 *   仆从站进改地区域同样算在群系内。
 */
@Mod.EventBusSubscriber(modid = GoldWorks.MODID)
public class BloodForestMinionBuff {

    /** 效果时长：5 分钟 = 6000 tick */
    public static final int DURATION_TICKS = 6000;

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity instanceof Mob mob)) return;
        if (mob.tickCount % 20 != 0) return;
        if (!GoetyMinionCompat.isMinion(mob)) return;

        boolean hasBuff = mob.hasEffect(GoldWorks.BLOOD_FRENZY.get());
        boolean inBloodForest = mob.level().getBiome(mob.blockPosition())
                .is(GoldWorksRegion.BLOOD_SPIRIT_FOREST);

        if (inBloodForest) {
            if (!hasBuff) {
                // 首次获得：记旧上限，挂上效果后把翻倍出来的生命值补上，避免假血条
                double oldMax = mob.getMaxHealth();
                mob.addEffect(new MobEffectInstance(GoldWorks.BLOOD_FRENZY.get(),
                        DURATION_TICKS, 0, false, true));
                float delta = (float) (mob.getMaxHealth() - oldMax);
                if (delta > 0) mob.heal(delta);
            } else {
                // 群系内持续刷新时长，等效常驻
                mob.addEffect(new MobEffectInstance(GoldWorks.BLOOD_FRENZY.get(),
                        DURATION_TICKS, 0, false, true));
            }
        } else if (!hasBuff) {
            // 效果已失效：把生命值钳回真实上限（翻倍修饰符已被原版卸掉）
            if (mob.getHealth() > mob.getMaxHealth()) {
                mob.setHealth(mob.getMaxHealth());
            }
        }
    }
}
