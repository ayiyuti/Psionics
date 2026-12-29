package com.psionics.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 灵射手：生灵之地的中立远程骚扰者。
 * 平时不理会玩家（猪灵/狼式中立），主动攻击血灵之森的怪物；
 * 被任何生物（含玩家）打伤后按狼的规则反击仇恨来源。
 * 远程扔青色灵能弹（直伤），每隔几发夹一发缠绕弹（命中减速+虚弱）。
 */
public class SpiritArcherEntity extends Monster implements net.minecraft.world.entity.monster.RangedAttackMob, SpiritCreature {
    /** 已发射的弹数：每第 3 发是缠绕弹 */
    private int shotCount = 0;

    public SpiritArcherEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 14;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 22.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 20.0D);
    }

    /** 是否为血灵之森阵营的怪物（灵射手的主动猎杀对象；灵纹守卫两种地形都刷，一并计入） */
    private static boolean isBloodForestMob(net.minecraft.world.entity.LivingEntity e) {
        return e instanceof BloodVineCorpseEntity || e instanceof BloodBoneArcherEntity
                || e instanceof BloodWispEntity || e instanceof BloodForestMatriarchEntity
                || e instanceof SpiritGuardianEntity;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(3, new RangedAttackGoal(this, 1.0D, 30, 15.0F));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // 狼式反击：谁打我我就打谁（含玩家），并呼叫同伴
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        // 猪灵式中立：主动索敌血灵之森怪物，玩家不惹不打
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this,
                net.minecraft.world.entity.monster.Monster.class, 10, false, false,
                SpiritArcherEntity::isBloodForestMob));
        // 护鹿：附近有灵鹿时跟随并保护，每只鹿最多 3 名护卫
        this.goalSelector.addGoal(4, new ProtectDeerGoal());
    }

    /** 发射灵能弹：普通发直伤（青色），每 3 发夹一发缠绕弹（绿青色） */
    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        this.shotCount++;
        boolean snare = this.shotCount % 3 == 0;
        String spell = snare ? "snare" : "bolt";
        int color = snare ? 0x7de8a0 : 0x4fd8e8;
        SpiritBulletEntity bullet = new SpiritBulletEntity(this.level(), this, spell, color);
        double dx = target.getX() - this.getX();
        double dy = target.getEyeY() - 1.1D - bullet.getY();
        double dz = target.getZ() - this.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        bullet.shoot(dx, dy + dist * 0.08D, dz, 1.2F, 1.0F);
        this.playSound(SoundEvents.TRIDENT_THROW, 1.0F, 1.4F);
        this.level().addFreshEntity(bullet);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // 生灵之地群系加成
        if (this.tickCount % 20 == 0) {
            SpiritBiomeBonus.apply(this);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ALLAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }

    @Override
    public boolean canBeLeashed(net.minecraft.world.entity.player.Player player) {
        return false;
    }

    /** 护鹿目标：附近有灵鹿时跟随并保护，每只灵鹿最多 3 名灵射手护卫 */
    private class ProtectDeerGoal extends net.minecraft.world.entity.ai.goal.Goal {
        private SpiritDeerEntity deer;

        ProtectDeerGoal() {
            this.setFlags(java.util.EnumSet.of(net.minecraft.world.entity.ai.goal.Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            // 一秒扫一次，省性能；有战斗目标时不护鹿
            if (SpiritArcherEntity.this.tickCount % 20 != 0) return false;
            if (SpiritArcherEntity.this.getTarget() != null) return false;
            for (SpiritDeerEntity d : SpiritArcherEntity.this.level().getEntitiesOfClass(
                    SpiritDeerEntity.class, SpiritArcherEntity.this.getBoundingBox().inflate(24.0D),
                    LivingEntity::isAlive)) {
                // 每只鹿最多 3 名护卫：数一数离鹿更近的其他灵射手
                int closer = SpiritArcherEntity.this.level().getEntitiesOfClass(
                        SpiritArcherEntity.class, d.getBoundingBox().inflate(16.0D),
                        a -> a != SpiritArcherEntity.this && a.isAlive()
                                && a.distanceToSqr(d) < SpiritArcherEntity.this.distanceToSqr(d)).size();
                if (closer < 3) {
                    this.deer = d;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return this.deer != null && this.deer.isAlive()
                    && SpiritArcherEntity.this.getTarget() == null
                    && SpiritArcherEntity.this.distanceToSqr(this.deer) < 48.0D * 48.0D;
        }

        @Override
        public void stop() {
            this.deer = null;
            SpiritArcherEntity.this.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (this.deer == null) return;
            double distSq = SpiritArcherEntity.this.distanceToSqr(this.deer);
            if (distSq > 36.0D) {
                SpiritArcherEntity.this.getNavigation().moveTo(this.deer, 1.0D);
            } else if (distSq < 9.0D) {
                SpiritArcherEntity.this.getNavigation().stop();
            }
        }
    }
}
