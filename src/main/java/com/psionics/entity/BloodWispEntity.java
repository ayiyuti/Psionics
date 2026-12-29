package com.psionics.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * 血雾妖：血灵之森的自爆骚扰者。
 * 拳头大的血色漂浮小妖，成群挂在树冠下；玩家靠近就尖啸自爆，
 * 炸出血雾——视野发红（反胃）、持续掉血、减速。血量极低，一下就爆。
 */
public class BloodWispEntity extends Monster {
    private int fuse = 0;

    public BloodWispEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
        this.moveControl = new FlyingMoveControl(this, 10, true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FLYING_SPEED, 0.5D)
                .add(Attributes.FOLLOW_RANGE, 12.0D);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanFloat(false);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            // 血色雾气粒子环绕
            if (this.random.nextInt(4) == 0) {
                this.level().addParticle(ParticleTypes.CRIMSON_SPORE,
                        this.getRandomX(0.5D), this.getRandomY(), this.getRandomZ(0.5D),
                        0.0D, 0.0D, 0.0D);
            }
            return;
        }
        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive() && this.distanceToSqr(target) < 2.25D) {
            this.fuse++;
            if (this.fuse % 5 == 0) {
                this.playSound(SoundEvents.BEE_LOOP, 0.8F, 1.6F);
            }
            if (this.fuse > 10) {
                this.bloodMistBurst();
            }
        } else {
            this.fuse = 0;
        }
        // 悬浮上下轻晃
        this.setDeltaMovement(this.getDeltaMovement().add(0.0D, Math.sin(this.tickCount * 0.2D) * 0.002D, 0.0D));
    }

    /** 自爆：小型无破坏爆炸 + 血雾（掉血、减速、视野发红） */
    private void bloodMistBurst() {
        this.level().explode(this, this.getX(), this.getY(), this.getZ(), 1.2F, Level.ExplosionInteraction.NONE);
        List<LivingEntity> nearby = this.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(this.blockPosition()).inflate(4.0D),
                e -> e != this && e.isAlive());
        for (LivingEntity living : nearby) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0), this);
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1), this);
            living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0), this);
        }
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CRIMSON_SPORE,
                    this.getX(), this.getY(), this.getZ(), 60, 1.2D, 0.8D, 1.2D, 0.05D);
        }
        this.playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 1.4F);
        this.discard();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BEE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEE_DEATH;
    }

    @Override
    public boolean canBeLeashed(net.minecraft.world.entity.player.Player player) {
        return false;
    }
}
