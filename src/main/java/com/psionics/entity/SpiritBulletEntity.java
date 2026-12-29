package com.psionics.entity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 灵能弹：灵能枪发射的术式投射物。
 * 弹种由装载的术式决定：灵能弹（直伤）、灼烧弹（点燃）、
 * 治愈弹（治疗命中目标）、跃迁弹（把射手传送到命中点）。
 */
public class SpiritBulletEntity extends ThrowableProjectile implements ItemSupplier {

    private static final EntityDataAccessor<ItemStack> DATA_ITEM =
            SynchedEntityData.defineId(SpiritBulletEntity.class, EntityDataSerializers.ITEM_STACK);

    /** 弹体颜色（int RGB），由枪的染色决定，同步给客户端渲染尾迹 */
    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(SpiritBulletEntity.class, EntityDataSerializers.INT);

    /** 弹种：bolt / burn / heal / blink */
    private String spell = "bolt";

    public SpiritBulletEntity(EntityType<? extends SpiritBulletEntity> type, Level level) {
        super(type, level);
    }

    public SpiritBulletEntity(Level level, LivingEntity shooter, String spell) {
        this(level, shooter, spell, com.psionics.item.SpiritGunItem.DEFAULT_COLOR);
    }

    public SpiritBulletEntity(Level level, LivingEntity shooter, String spell, int colorRgb) {
        super(GoldWorks.SPIRIT_BULLET.get(), shooter, level);
        this.spell = spell;
        this.setItem(new ItemStack(coreItem(spell)));
        this.entityData.set(DATA_COLOR, colorRgb);
    }

    public int getColorRgb() {
        return this.entityData.get(DATA_COLOR);
    }

    public String getSpell() {
        return spell;
    }

    /** 渲染用：显示对应术式核心物品（ThrownItemRenderer 需要） */
    @Override
    public ItemStack getItem() {
        return this.entityData.get(DATA_ITEM);
    }

    public void setItem(ItemStack stack) {
        this.entityData.set(DATA_ITEM, stack);
    }

    /** 各弹种对应的术式核心物品（用于渲染与存档恢复） */
    public static net.minecraft.world.item.Item coreItem(String spell) {
        return switch (spell) {
            case "burn" -> GoldWorks.SPELL_CORE_BURN.get();
            case "heal" -> GoldWorks.SPELL_CORE_HEAL.get();
            case "blink" -> GoldWorks.SPELL_CORE_BLINK.get();
            default -> GoldWorks.SPELL_CORE_BOLT.get();
        };
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ITEM, ItemStack.EMPTY);
        this.entityData.define(DATA_COLOR, com.psionics.item.SpiritGunItem.DEFAULT_COLOR);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        spell = tag.getString("Spell");
        if (tag.contains("ColorRgb")) this.entityData.set(DATA_COLOR, tag.getInt("ColorRgb"));
        if (getItem().isEmpty()) setItem(new ItemStack(coreItem(spell)));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Spell", spell);
        tag.putInt("ColorRgb", getColorRgb());
    }

    @Override
    public void tick() {
        super.tick();
        // 灵能粒子尾迹：颜色跟枪的染色走（红石粉粒子支持任意 RGB）
        if (level() instanceof ServerLevel serverLevel) {
            int rgb = getColorRgb();
            float r = ((rgb >> 16) & 0xFF) / 255.0F;
            float g = ((rgb >> 8) & 0xFF) / 255.0F;
            float b = (rgb & 0xFF) / 255.0F;
            serverLevel.sendParticles(
                    new net.minecraft.core.particles.DustParticleOptions(
                            new org.joml.Vector3f(r, g, b), 1.0F),
                    getX(), getY() + 0.1, getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        }
        if (tickCount > 60) discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (!(level() instanceof ServerLevel serverLevel)) return;
        DamageSource src = damageSources().indirectMagic(this, getOwner());

        switch (spell) {
            case "burn" -> {
                if (target instanceof LivingEntity living) {
                    living.hurt(src, 3.0F);
                    living.setSecondsOnFire(5);
                }
                serverLevel.sendParticles(ParticleTypes.FLAME,
                        getX(), getY(), getZ(), 8, 0.1, 0.1, 0.1, 0.02);
            }
            case "heal" -> {
                if (target instanceof LivingEntity living) {
                    living.heal(6.0F);
                    serverLevel.sendParticles(ParticleTypes.HEART,
                            getX(), getY() + 0.5, getZ(), 3, 0.2, 0.2, 0.2, 0.0);
                }
            }
            case "blink" -> {
                if (getOwner() instanceof LivingEntity shooter) {
                    shooter.teleportTo(getX(), getY(), getZ());
                    shooter.hurtMarked = true;
                }
                serverLevel.sendParticles(ParticleTypes.PORTAL,
                        getX(), getY(), getZ(), 12, 0.2, 0.3, 0.2, 0.1);
            }
            case "snare" -> {
                // 缠绕弹：小伤害 + 减速虚弱（灵射手用）
                if (target instanceof LivingEntity living) {
                    living.hurt(src, 2.0F);
                    living.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                    living.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.WEAKNESS, 80, 0));
                }
                serverLevel.sendParticles(ParticleTypes.ENTITY_EFFECT,
                        getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0.0);
            }
            default -> {
                if (target instanceof LivingEntity living) {
                    living.hurt(src, 6.0F);
                    living.knockback(0.5F,
                            getX() - living.getX(), getZ() - living.getZ());
                }
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                        getX(), getY(), getZ(), 6, 0.1, 0.1, 0.1, 0.02);
            }
        }
        level().playSound(null, getX(), getY(), getZ(),
                SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8F, 1.2F);
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!(level() instanceof ServerLevel serverLevel)) return;
        if ("blink".equals(spell) && getOwner() instanceof LivingEntity shooter) {
            // 跃迁弹：把射手传送到命中点上方
            shooter.teleportTo(getX(), getY() + 0.5, getZ());
            shooter.hurtMarked = true;
            serverLevel.sendParticles(ParticleTypes.PORTAL,
                    getX(), getY() + 0.5, getZ(), 12, 0.2, 0.3, 0.2, 0.1);
        } else {
            serverLevel.sendParticles(ParticleTypes.END_ROD,
                    getX(), getY(), getZ(), 5, 0.1, 0.1, 0.1, 0.02);
        }
        level().playSound(null, getX(), getY(), getZ(),
                SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.6F, 1.0F);
        discard();
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        // 客户端重建时按物品恢复弹种
        ItemStack stack = getItem();
        if (!stack.isEmpty() && stack.getItem() instanceof com.psionics.item.SpellCoreItem core) {
            spell = core.getSpell();
        }
    }

    // ===== 光束武器（灵能枪改为瞬时射线后，效果与光束绘制集中在这里） =====

    /** int RGB → 粒子颜色向量 */
    private static org.joml.Vector3f colorVec(int rgb) {
        return new org.joml.Vector3f(
                ((rgb >> 16) & 0xFF) / 255.0F,
                ((rgb >> 8) & 0xFF) / 255.0F,
                (rgb & 0xFF) / 255.0F);
    }

    /**
     * 沿弹道画一条光束：从枪口到命中点，用自制加色发光粒子
     * （spirit_beam，颜色跟枪的染色走），命中点加一圈爆闪。
     */
    public static void spawnBeam(ServerLevel level, Vec3 from, Vec3 to, int rgb) {
        var type = GoldWorks.SPIRIT_BEAM.get();
        com.psionics.particle.SpiritBeamOptions beam =
                new com.psionics.particle.SpiritBeamOptions(type, rgb, 1.0F);
        Vec3 delta = to.subtract(from);
        double len = delta.length();
        if (len < 0.05) return;
        Vec3 step = delta.normalize().scale(0.3);
        Vec3 p = from;
        for (double d = 0; d <= len; d += 0.3) {
            level.sendParticles(beam, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            p = p.add(step);
        }
        // 命中点爆闪：大一号的发光粒子
        level.sendParticles(new com.psionics.particle.SpiritBeamOptions(type, rgb, 2.8F),
                to.x, to.y, to.z, 6, 0.1, 0.1, 0.1, 0.0);
    }

    /**
     * 术式命中效果：target 为命中的实体（可能为 null，表示打中方块/悬空）。
     * bolt=直伤+击退，burn=点燃，heal=治疗，blink=把射手传送到命中点。
     */
    public static void applySpell(ServerLevel level, String spell, Vec3 hitPos,
                                  Entity target, LivingEntity shooter) {
        applySpell(level, spell, hitPos, target, shooter, 1.0F);
    }

    /** 带均分系数的版本：scale = 1/光束数，多相中继器按光束量把效果均分到每个目标 */
    public static void applySpell(ServerLevel level, String spell, Vec3 hitPos,
                                  Entity target, LivingEntity shooter, float scale) {
        applySpell(level, spell, hitPos, target, shooter, scale, 1.0F);
    }

    /** 带伤害倍率的版本：powerMul = 精魄弹匣等外部强化（2.0 = 伤害翻倍） */
    public static void applySpell(ServerLevel level, String spell, Vec3 hitPos,
                                  Entity target, LivingEntity shooter, float scale, float powerMul) {
        DamageSource src = level.damageSources().indirectMagic(shooter, shooter);
        // 灵压越高武器威力越大（最高 +50%），再乘精魄弹匣等外部倍率
        float power = com.psionics.spirit.SpiritEnvironmentEffects.weaponPower(level, shooter) * powerMul;
        switch (spell) {
            case "burn" -> {
                if (target instanceof LivingEntity living) {
                    living.hurt(src, 3.0F * scale * power);
                    living.setSecondsOnFire(5);
                }
                level.sendParticles(ParticleTypes.FLAME,
                        hitPos.x, hitPos.y, hitPos.z, 8, 0.1, 0.1, 0.1, 0.02);
            }
            case "heal" -> {
                if (target instanceof LivingEntity living) {
                    living.heal(6.0F * scale);
                    level.sendParticles(ParticleTypes.HEART,
                            hitPos.x, hitPos.y + 0.5, hitPos.z, 3, 0.2, 0.2, 0.2, 0.0);
                }
            }
            case "blink" -> {
                if (shooter != null) {
                    double ty = target == null ? hitPos.y + 0.5 : hitPos.y;
                    shooter.teleportTo(hitPos.x, ty, hitPos.z);
                    shooter.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.PORTAL,
                        hitPos.x, hitPos.y + 0.3, hitPos.z, 12, 0.2, 0.3, 0.2, 0.1);
            }
            default -> {
                if (target instanceof LivingEntity living) {
                    living.hurt(src, 6.0F * scale * power);
                    living.knockback(0.5F,
                            (shooter != null ? shooter.getX() : hitPos.x) - living.getX(),
                            (shooter != null ? shooter.getZ() : hitPos.z) - living.getZ());
                }
                level.sendParticles(ParticleTypes.END_ROD,
                        hitPos.x, hitPos.y, hitPos.z, 6, 0.1, 0.1, 0.1, 0.02);
            }
        }
        level.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    /**
     * PSI 式函数求值执行：按阅读顺序逐效果施加。
     * 效果吃到的参数片段决定目标/位置：选择符·目标=枪收集的目标，选择符·射手=射手自己，
     * 向量·命中点=命中点，向量·射手位置=射手脚下；没吃到参数走默认（目标/命中点）。
     * 修饰符（damage_up）放大该效果的数值；双唱=触发两次；延续=时长类效果 ×2。
     */
    public static void applyGraph(ServerLevel level, com.psionics.spell.SpellGraph graph, Vec3 hitPos,
                                  List<Entity> targets, LivingEntity shooter) {
        applyGraph(level, graph, hitPos, targets, shooter, 1.0F);
    }

    /** 带均分系数的版本：scale = 1/光束数，多相中继器按光束量把效果均分到每个目标 */
    public static void applyGraph(ServerLevel level, com.psionics.spell.SpellGraph graph, Vec3 hitPos,
                                  List<Entity> targets, LivingEntity shooter, float scale) {
        applyGraph(level, graph, hitPos, targets, shooter, scale, 1.0F);
    }

    /** 带伤害倍率的版本：powerMul = 精魄弹匣等外部强化（2.0 = 伤害翻倍） */
    public static void applyGraph(ServerLevel level, com.psionics.spell.SpellGraph graph, Vec3 hitPos,
                                  List<Entity> targets, LivingEntity shooter, float scale, float powerMul) {
        DamageSource src = level.damageSources().indirectMagic(shooter, shooter);
        for (com.psionics.spell.SpellGraph.Compiled c : graph.compile()) {
            float mul = scale;
            boolean twin = false, extend = false;
            for (String m : c.effect.mods) {
                if (m.equals("damage_up")) mul *= 1.5F;
                else if (m.equals("twin")) twin = true;
                else if (m.equals("extend")) extend = true;
            }

            // 参数求值：实体与位置（默认 = 枪收集的目标 / 命中点）
            List<Entity> effTargets = targets;
            Vec3 effPos = hitPos;
            if (c.param != null) {
                switch (c.param.id) {
                    case "selector_caster" -> {
                        effTargets = new ArrayList<>();
                        if (shooter != null) effTargets.add(shooter);
                    }
                    case "vector_caster" -> effPos = shooter != null
                            ? shooter.position() : hitPos;
                    default -> { } // selector_target / vector_hit = 默认行为
                }
            }

            int times = twin ? 2 : 1;
            for (int t = 0; t < times; t++) {
                applyOneEffect(level, c.effect.id, effPos, effTargets, shooter, src, mul, extend, powerMul);
            }
        }
        level.playSound(null, hitPos.x, hitPos.y, hitPos.z,
                SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    /** 给玩家的灵能枪充灵能：主手 → 副手 → 背包第一把；返回实际充入量 */
    private static int chargePlayerGun(Player p, int amount) {
        ItemStack gun = ItemStack.EMPTY;
        if (p.getMainHandItem().getItem() instanceof com.psionics.item.SpiritGunItem) {
            gun = p.getMainHandItem();
        } else if (p.getOffhandItem().getItem() instanceof com.psionics.item.SpiritGunItem) {
            gun = p.getOffhandItem();
        }
        if (gun.isEmpty()) {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.getItem() instanceof com.psionics.item.SpiritGunItem) {
                    gun = s;
                    break;
                }
            }
        }
        if (gun.isEmpty()) return 0;
        int before = com.psionics.item.SpiritGunItem.getEnergy(gun);
        int given = Math.min(amount, com.psionics.item.SpiritGunItem.maxEnergy(gun) - before);
        if (given <= 0) return 0;
        com.psionics.item.SpiritGunItem.setEnergy(gun, before + given);
        return given;
    }

    /** 判断方块实体是不是能被灵能球充能的装置（发射器/汇聚器/台座/书架/灵能方舟/精魄复制阵） */
    private static boolean isSpiritDevice(BlockEntity be) {
        return be instanceof com.psionics.blockentity.SpellEmitterBlockEntity
                || be instanceof com.psionics.blockentity.SpiritAggregatorBlockEntity
                || be instanceof com.psionics.blockentity.SpiritPedestalBlockEntity
                || be instanceof com.psionics.blockentity.SpiritBookshelfBlockEntity
                || be instanceof com.psionics.blockentity.SpiritArcaBlockEntity
                || be instanceof com.psionics.blockentity.EssenceCopierBlockEntity
                || be instanceof com.psionics.blockentity.PotionInfuserBlockEntity;
    }

    /** 给掉落物充灵能：灵能石板充 Charge，灵能枪充 Energy，诡厄图腾按比例转灵魂能量；返回实际充入量 */
    private static int chargeItemStack(ItemStack stack, int amount) {
        if (com.psionics.compat.GoetySoulCompat.isTotem(stack)) {
            // 图腾：灵能按通用比例转成灵魂能量，返回实际消耗的灵能
            double rate = com.psionics.compat.GoetySoulCompat.convertRate();
            if (rate <= 0) return 0;
            int souls = (int) Math.min(Integer.MAX_VALUE, amount * rate);
            if (souls <= 0) return 0;
            int added = com.psionics.compat.GoetySoulCompat.addSouls(stack, souls);
            return (int) (added / rate);
        }
        if (stack.getItem() instanceof com.psionics.item.SpiritSlateItem) {
            int before = com.psionics.item.SpiritSlateItem.getCharge(stack);
            int given = Math.min(amount,
                    com.psionics.blockentity.SpiritPedestalBlockEntity.SLATE_CAPACITY - before);
            if (given > 0) {
                com.psionics.item.SpiritSlateItem.setCharge(stack, before + given);
                return given;
            }
            return 0;
        }
        if (stack.getItem() instanceof com.psionics.item.SpiritGunItem) {
            int before = com.psionics.item.SpiritGunItem.getEnergy(stack);
            int given = Math.min(amount, com.psionics.item.SpiritGunItem.maxEnergy(stack) - before);
            if (given > 0) {
                com.psionics.item.SpiritGunItem.setEnergy(stack, before + given);
                return given;
            }
            return 0;
        }
        return 0;
    }

    /** 单个效果的落地实现（双唱时会被调用两次） */
    private static void applyOneEffect(ServerLevel level, String id, Vec3 hitPos,
                                       List<Entity> targets, LivingEntity shooter,
                                       DamageSource src, float mul, boolean extend, float powerMul) {
        // 灵压越高武器威力越大（最高 +50%），再乘精魄弹匣等外部倍率
        float power = com.psionics.spirit.SpiritEnvironmentEffects.weaponPower(level, shooter) * powerMul;
        // 延续：持续时间类效果的时长倍率（浮空/缠绕/点燃/灵盾）
        int dur = extend ? 10 : 5;
        switch (id) {
            case "burn" -> {
                for (Entity t : targets) {
                    if (t instanceof LivingEntity living) {
                        living.hurt(src, 3.0F * mul * power);
                        living.setSecondsOnFire(dur);
                    }
                }
                level.sendParticles(ParticleTypes.FLAME,
                        hitPos.x, hitPos.y, hitPos.z, 8, 0.1, 0.1, 0.1, 0.02);
            }
            case "heal" -> {
                boolean healed = false;
                for (Entity t : targets) {
                    if (t instanceof LivingEntity living) {
                        living.heal(6.0F * mul);
                        healed = true;
                    }
                }
                if (!healed && shooter != null) shooter.heal(6.0F * mul);
                level.sendParticles(ParticleTypes.HEART,
                        hitPos.x, hitPos.y + 0.5, hitPos.z, 3, 0.2, 0.2, 0.2, 0.0);
            }
            case "blink" -> {
                if (shooter != null) {
                    shooter.teleportTo(hitPos.x, hitPos.y + 0.5, hitPos.z);
                    shooter.hurtMarked = true;
                }
                level.sendParticles(ParticleTypes.PORTAL,
                        hitPos.x, hitPos.y + 0.3, hitPos.z, 12, 0.2, 0.3, 0.2, 0.1);
            }
            case "smite" -> {
                // 落雷：命中点劈一道闪电（闪电本身带伤害与引燃）
                var bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(hitPos.x, hitPos.y, hitPos.z);
                    bolt.setCause(shooter instanceof net.minecraft.server.level.ServerPlayer sp ? sp : null);
                    level.addFreshEntity(bolt);
                }
                level.sendParticles(ParticleTypes.END_ROD,
                        hitPos.x, hitPos.y + 0.5, hitPos.z, 10, 0.2, 0.3, 0.2, 0.05);
            }
            case "levitate" -> {
                // 浮空：目标被抛上天（延续时抛得更高更久）
                for (Entity t : targets) {
                    if (t instanceof LivingEntity living) {
                        living.setDeltaMovement(living.getDeltaMovement().add(0.0, extend ? 1.6 : 1.1, 0.0));
                        living.hurtMarked = true;
                        living.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.LEVITATION, dur * 20, 0));
                    }
                }
                level.sendParticles(ParticleTypes.CLOUD,
                        hitPos.x, hitPos.y + 0.3, hitPos.z, 8, 0.2, 0.2, 0.2, 0.02);
            }
            case "ward" -> {
                // 灵盾：给射手叠加伤害吸收（延续时更厚）
                if (shooter != null) {
                    int amount = Math.round((extend ? 8.0F : 4.0F) * mul);
                    var cur = shooter.getAbsorptionAmount();
                    shooter.setAbsorptionAmount(Math.min(cur + amount, 20.0F));
                }
                level.sendParticles(ParticleTypes.AMBIENT_ENTITY_EFFECT,
                        shooter != null ? shooter.getX() : hitPos.x,
                        shooter != null ? shooter.getY() + 1.0 : hitPos.y,
                        shooter != null ? shooter.getZ() : hitPos.z, 6, 0.2, 0.3, 0.2, 0.0);
            }
            case "snare" -> {
                // 缠绕：目标减速 + 虚弱（延续时时间翻倍）
                for (Entity t : targets) {
                    if (t instanceof LivingEntity living) {
                        living.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, dur * 20, 1));
                        living.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                                net.minecraft.world.effect.MobEffects.WEAKNESS, dur * 20, 0));
                    }
                }
                level.sendParticles(ParticleTypes.ENTITY_EFFECT,
                        hitPos.x, hitPos.y + 0.3, hitPos.z, 8, 0.2, 0.2, 0.2, 0.0);
            }
            case "spirit_ball" -> {
                // 灵能球：把灵能充进命中目标——玩家充进灵能枪，掉落物直接充物品，
                // 命中点是装置（发射器/汇聚器/台座）就充设备（命中点在方块表面，本格没有就查相邻格）
                int amount = Math.round(100 * mul);
                int total = 0;
                for (Entity t : targets) {
                    if (t instanceof Player p) {
                        total += chargePlayerGun(p, amount);
                    } else if (t instanceof net.minecraft.world.entity.item.ItemEntity drop) {
                        total += chargeItemStack(drop.getItem(), amount);
                    }
                }
                BlockPos hitBlock = BlockPos.containing(hitPos);
                BlockEntity be = level.getBlockEntity(hitBlock);
                if (!isSpiritDevice(be)) {
                    for (Direction d : Direction.values()) {
                        BlockEntity nb = level.getBlockEntity(hitBlock.relative(d));
                        if (isSpiritDevice(nb)) {
                            be = nb;
                            break;
                        }
                    }
                }
                if (be instanceof com.psionics.blockentity.SpellEmitterBlockEntity em) {
                    int before = em.getEnergy();
                    int given = Math.min(amount, em.getCapacity() - before);
                    if (given > 0) {
                        em.setEnergy(before + given);
                        em.setChanged();
                        total += given;
                    }
                } else if (be instanceof com.psionics.blockentity.SpiritAggregatorBlockEntity agg) {
                    // 汇聚器：把灵能按比例转成相邻魔法模组装置的能量
                    total += agg.receiveSpirit(amount);
                } else if (be instanceof com.psionics.blockentity.SpiritArcaBlockEntity arca) {
                    // 灵能方舟：灵能按通用比例转成灵魂能量存进方舟
                    double rate = com.psionics.compat.GoetySoulCompat.convertRate();
                    if (rate > 0) {
                        int souls = (int) Math.min(Integer.MAX_VALUE, amount * rate);
                        int added = arca.addSouls(souls);
                        if (added > 0) {
                            total += (int) (added / rate);
                            level.sendParticles(ParticleTypes.SOUL,
                                    be.getBlockPos().getX() + 0.5, be.getBlockPos().getY() + 1.0,
                                    be.getBlockPos().getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.01);
                        }
                    }
                } else if (be instanceof com.psionics.blockentity.SpiritBookshelfBlockEntity shelf) {
                    // 灵能书架：充入内置灵能缓冲
                    int before = shelf.getEnergy();
                    int given = Math.min(amount, com.psionics.blockentity.SpiritBookshelfBlockEntity.CAPACITY - before);
                    if (given > 0) {
                        shelf.setEnergy(before + given);
                        shelf.setChanged();
                        total += given;
                    }
                } else if (be instanceof com.psionics.blockentity.SpiritPedestalBlockEntity ped) {
                    // 台座：充台座上的灵能石板和展示物品（灵能枪等可充能物品），石板优先
                    int given = chargeItemStack(ped.getSlate(), amount);
                    if (given > 0) {
                        ped.setChanged();
                        total += given;
                        amount -= given;
                    }
                    given = chargeItemStack(ped.getDisplay(), amount);
                    if (given > 0) {
                        ped.setChanged();
                        total += given;
                    }
                } else if (be instanceof com.psionics.blockentity.EssenceCopierBlockEntity cop) {
                    // 精魄复制阵：灵能球术式充能，攒满复制精魄（灵灾期间充能翻倍）
                    total += cop.receiveSpirit(level, cop.chargePerHit(level));
                } else if (be instanceof com.psionics.blockentity.PotionInfuserBlockEntity inf) {
                    // 药剂灌注器：灵能球术式充能，攒够灵能灌灵能魔药
                    total += inf.receiveSpirit(amount);
                }
                if (total > 0 && shooter instanceof Player sp) {
                    sp.displayClientMessage(net.minecraft.network.chat.Component.literal(
                            "灵能球已充入灵能 +" + total), true);
                }
                level.sendParticles(ParticleTypes.END_ROD,
                        hitPos.x, hitPos.y + 0.2, hitPos.z, 8, 0.15, 0.2, 0.15, 0.02);
            }
            default -> { // bolt
                for (Entity t : targets) {
                    if (t instanceof LivingEntity living) {
                        living.hurt(src, 6.0F * mul * power);
                        living.knockback(0.5F,
                                (shooter != null ? shooter.getX() : hitPos.x) - living.getX(),
                                (shooter != null ? shooter.getZ() : hitPos.z) - living.getZ());
                    }
                }
                level.sendParticles(ParticleTypes.END_ROD,
                        hitPos.x, hitPos.y, hitPos.z, 6, 0.1, 0.1, 0.1, 0.02);
            }
        }
    }
}
