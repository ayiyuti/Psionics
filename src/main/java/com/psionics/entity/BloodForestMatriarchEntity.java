package com.psionics.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.UUID;

/**
 * 血林之母：血灵之森的精英首领。
 * 两格高的树人，会不断召唤血藤尸；血量掉到一半进入狂暴（攻速移速大增）。
 */
public class BloodForestMatriarchEntity extends Monster {
    private static final UUID ENRAGE_MODIFIER_UUID = UUID.fromString("5b2e7a91-8c4d-4f3a-9d21-6e8f0a77c1b4");
    private boolean enraged = false;
    private int summonCooldown = 100;

    public BloodForestMatriarchEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 60;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.ARMOR, 6.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0D, false));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            // 身上飘血色孢子；狂暴后更密
            if (this.random.nextInt(this.enraged ? 3 : 10) == 0) {
                this.level().addParticle(ParticleTypes.CRIMSON_SPORE,
                        this.getRandomX(1.2D), this.getRandomY() + this.random.nextDouble() * 2.4D,
                        this.getRandomZ(1.2D), 0.0D, 0.03D, 0.0D);
            }
            return;
        }
        // 狂暴：血量过半一次性提升攻速移速
        if (!this.enraged && this.getHealth() <= this.getMaxHealth() / 2.0F) {
            this.enrage();
        }
        // 召唤血藤尸：战斗中每 10 秒，场上最多 3 只
        if (--this.summonCooldown <= 0) {
            this.summonCooldown = 200;
            if (this.getTarget() != null) {
                List<BloodVineCorpseEntity> children = this.level().getEntitiesOfClass(BloodVineCorpseEntity.class,
                        new AABB(this.blockPosition()).inflate(16.0D));
                if (children.size() < 3) {
                    this.summonVineCorpse();
                }
            }
        }
    }

    private void enrage() {
        this.enraged = true;
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance attack = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (speed != null) {
            speed.addTransientModifier(new AttributeModifier(ENRAGE_MODIFIER_UUID,
                    "goldworks_matriarch_enrage_speed", 0.06D, AttributeModifier.Operation.ADDITION));
        }
        if (attack != null) {
            attack.addTransientModifier(new AttributeModifier(ENRAGE_MODIFIER_UUID,
                    "goldworks_matriarch_enrage_attack", 4.0D, AttributeModifier.Operation.ADDITION));
        }
        this.playSound(SoundEvents.WARDEN_ROAR, 1.2F, 0.7F);
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CRIMSON_SPORE,
                    this.getX(), this.getY() + 1.5D, this.getZ(), 40, 1.0D, 1.0D, 1.0D, 0.05D);
        }
    }

    private void summonVineCorpse() {
        double angle = this.random.nextDouble() * Math.PI * 2;
        double dist = 3.0D + this.random.nextDouble() * 3.0D;
        double x = this.getX() + Math.cos(angle) * dist;
        double z = this.getZ() + Math.sin(angle) * dist;
        BloodVineCorpseEntity child = com.psionics.GoldWorks.BLOOD_VINE_CORPSE.get().create(this.level());
        if (child != null) {
            child.moveTo(x, this.getY(), z, this.getYRot(), 0.0F);
            child.finalizeSpawn((ServerLevel) this.level(),
                    this.level().getCurrentDifficultyAt(child.blockPosition()),
                    net.minecraft.world.entity.MobSpawnType.MOB_SUMMONED, null, null);
            this.level().addFreshEntity(child);
            this.playSound(SoundEvents.CAVE_VINES_BREAK, 1.0F, 0.6F);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Enraged", this.enraged);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.enraged = tag.getBoolean("Enraged");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOD_BREAK;
    }

    @Override
    public boolean canBeLeashed(net.minecraft.world.entity.player.Player player) {
        return false;
    }
}
