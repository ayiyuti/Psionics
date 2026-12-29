package com.psionics.entity;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.UUID;

/**
 * 生灵之地群系加成：灵能生物的阵营增益。
 * 生灵之地内：抗性提升 + 额外护甲 +4 + 持续回血；
 * 离开生灵之地（其他群系）：加成减半（护甲 +2、回血速度减半、无抗性）；
 * 进入血灵之森：加成直接没有；
 * 灵鹿光环：灵鹿附近视为生灵之地群系，且灵能生物额外获得伤害加成。
 */
public final class SpiritBiomeBonus {
    private SpiritBiomeBonus() {
    }

    /** 灵鹿光环半径：视为生灵之地群系 + 伤害加成的作用范围 */
    public static final double DEER_AURA_RADIUS = 16.0D;
    /** 满额护甲加成 */
    private static final double ARMOR_FULL = 4.0D;
    /** 减半护甲加成 */
    private static final double ARMOR_HALF = 2.0D;
    /** 灵鹿光环伤害加成 */
    private static final double DEER_DAMAGE_BONUS = 3.0D;

    private static final UUID ARMOR_MOD_ID = UUID.fromString("5e3a1c72-8f4b-4d0e-9a21-6c07f1b2d3a1");
    private static final UUID DAMAGE_MOD_ID = UUID.fromString("7f4b2d83-9a5c-4e1f-8b32-7d18a2c3e4b2");

    /** 是否为灵能生物 */
    public static boolean isSpiritCreature(LivingEntity e) {
        return e instanceof SpiritCreature;
    }

    /**
     * 每只灵能生物在自己 tick 里每 20 tick 调一次：按所在群系与灵鹿光环
     * 计算加成档位并应用/移除效果与属性修饰符。
     */
    public static void apply(Mob mob) {
        if (mob.level().isClientSide || !mob.isAlive()) return;
        Level level = mob.level();

        boolean nearDeer = !level.getEntitiesOfClass(SpiritDeerEntity.class,
                mob.getBoundingBox().inflate(DEER_AURA_RADIUS),
                d -> d.isAlive() && !d.isBaby()).isEmpty();
        Holder<Biome> biome = level.getBiome(mob.blockPosition());
        boolean inSpiritLand = biome.is(com.psionics.world.GoldWorksRegion.SPIRIT_LAND);
        boolean inBloodForest = biome.is(com.psionics.world.GoldWorksRegion.BLOOD_SPIRIT_FOREST);

        // 档位：灵鹿光环或身处生灵之地=满额；血灵之森=无；其余=减半
        int tier; // 2=满额 1=减半 0=无
        if (nearDeer || inSpiritLand) {
            tier = 2;
        } else if (inBloodForest) {
            tier = 0;
        } else {
            tier = 1;
        }

        // 护甲修饰符
        AttributeInstance armor = mob.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            AttributeModifier existing = armor.getModifier(ARMOR_MOD_ID);
            double want = tier == 2 ? ARMOR_FULL : tier == 1 ? ARMOR_HALF : 0.0D;
            if (existing != null && existing.getAmount() != want) {
                armor.removeModifier(ARMOR_MOD_ID);
                existing = null;
            }
            if (existing == null && want > 0.0D) {
                armor.addTransientModifier(new AttributeModifier(ARMOR_MOD_ID,
                        "goldworks_spirit_biome_armor", want, AttributeModifier.Operation.ADDITION));
            }
        }

        // 灵鹿光环伤害加成（只对灵能生物生效，调用方本身就是灵能生物）
        AttributeInstance attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null) {
            AttributeModifier existing = attack.getModifier(DAMAGE_MOD_ID);
            if (existing != null && !nearDeer) {
                attack.removeModifier(DAMAGE_MOD_ID);
            } else if (existing == null && nearDeer) {
                attack.addTransientModifier(new AttributeModifier(DAMAGE_MOD_ID,
                        "goldworks_deer_aura_damage", DEER_DAMAGE_BONUS, AttributeModifier.Operation.ADDITION));
            }
        }

        // 抗性提升：仅满额档
        if (tier == 2) {
            mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false));
        }
        // 持续回血：满额每 2.5 秒 1 点；减半档拉长到 5 秒
        if (tier == 2 && mob.tickCount % 40 == 0) {
            mob.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
        } else if (tier == 1 && mob.tickCount % 80 == 0) {
            mob.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
        }
    }

    /** 灵鹿死亡/受击时通知范围内可战斗的灵能生物（中立非血灵类）仇恨来源 */
    public static void alertSpiritMobs(Level level, net.minecraft.core.BlockPos pos,
                                       LivingEntity attacker) {
        if (attacker == null) return;
        List<Mob> mobs = level.getEntitiesOfClass(Mob.class,
                new AABB(pos).inflate(DEER_AURA_RADIUS),
                m -> m != attacker && m.isAlive() && isSpiritCreature(m)
                        && !(m instanceof SpiritButterflyEntity) && !(m instanceof SpiritDeerEntity));
        for (Mob m : mobs) {
            m.setTarget(attacker);
        }
    }
}
