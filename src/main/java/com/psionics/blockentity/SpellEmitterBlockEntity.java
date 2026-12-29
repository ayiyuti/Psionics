package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.spell.SpellGraph;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 术式发射器方块实体：单弹槽 + 内置灵能，红石触发。
 * 红石上升沿时由方块调用 fire()：朝绑定目标或沿朝向做射线，命中即画光束并落术式效果；
 * 老式术式走 applySpell，PSI 图术式走 applyGraph；每次开火扣自身灵能。
 * 外形仿植物魔法魔力发射器：模型由方块实体渲染器整体旋转，rotationX/rotationY 存 NBT 并同步客户端。
 */
public class SpellEmitterBlockEntity extends BlockEntity {

    public static final int CAPACITY = 3000;
    public static final double RANGE = 24.0;

    private int energy = 0;
    private int colorRgb = com.psionics.item.SpiritGunItem.DEFAULT_COLOR;
    /** 血灵浸染：被血灵石板供能后，特效强制血红，染色剂无法修改 */
    private boolean bloodTint = false;
    private ItemStack round = ItemStack.EMPTY;
    /** 已嵌入的术式增幅水晶数（0..3）：每颗射程 +8、耗能 -10% */
    private int amplifiers = 0;
    /** 绑定的目标方块（两步绑定完成后的目标）；null 时沿朝向发射 */
    @Nullable
    private BlockPos boundPos = null;
    /** 权杖瞄准的目标点（指哪瞄哪）；null 时沿朝向发射 */
    private Vec3 aimTarget = null;
    /** 模型旋转角（度）：rotationX = 水平角，rotationY = 俯仰角；渲染器绕方块中心旋转 */
    public float rotationX = 270.0F;
    public float rotationY = 0.0F;

    public SpellEmitterBlockEntity(BlockPos pos, BlockState state) {
        this(GoldWorks.SPELL_EMITTER_BE.get(), pos, state);
    }

    /** 子类（高级术式发射器）用自己的 BE 类型构造 */
    protected SpellEmitterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int getEnergy() {
        return energy;
    }

    public int getColorRgb() {
        return bloodTint ? 0xFF2020 : colorRgb;
    }

    public void setColorRgb(int rgb) {
        if (bloodTint) return; // 血灵浸染后无法改色
        colorRgb = rgb;
        setChanged();
    }

    public boolean isBloodTint() {
        return bloodTint;
    }

    public void setBloodTint(boolean value) {
        if (bloodTint == value) return;
        bloodTint = value;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public void setEnergy(int value) {
        energy = Math.max(0, Math.min(getCapacity(), value));
        setChanged();
    }

    public int getCapacity() {
        return CAPACITY;
    }

    public ItemStack getRound() {
        return round;
    }

    public void setRound(ItemStack stack) {
        round = stack == null ? ItemStack.EMPTY : stack;
        setChanged();
    }

    public int getAmplifiers() {
        return amplifiers;
    }

    public static final int MAX_AMPLIFIERS = 3;

    /** 嵌入一颗增幅水晶（调用方负责扣物品） */
    public void addAmplifier() {
        amplifiers = Math.min(MAX_AMPLIFIERS, amplifiers + 1);
        setChanged();
    }

    /** 取出一颗增幅水晶（调用方负责把物品还给玩家） */
    public boolean removeAmplifier() {
        if (amplifiers <= 0) return false;
        amplifiers--;
        setChanged();
        return true;
    }

    /** 有效射程：基础射程 + 每颗增幅水晶 +8 */
    public double effectiveRange() {
        return RANGE + 8.0 * amplifiers;
    }

    /** 权杖瞄准的目标点（null = 未瞄准，沿朝向发射） */
    @Nullable
    public Vec3 getAimTarget() {
        return aimTarget;
    }

    /** 设置/清除瞄准目标（传 null 清除） */
    public void setAimTarget(@Nullable Vec3 target) {
        aimTarget = target;
        setChanged();
    }

    /** 绑定的目标方块（null = 未绑定） */
    @Nullable
    public BlockPos getBoundPos() {
        return boundPos;
    }

    /** 两步绑定完成：记住目标方块，瞄准其碰撞箱中心，模型转向目标 */
    public void bindTo(BlockPos target, Level level) {
        boundPos = target.immutable();
        VoxelShape shape = level.getBlockState(target).getShape(level, target);
        Vec3 aim;
        if (shape.isEmpty()) {
            aim = Vec3.atCenterOf(target);
        } else {
            var b = shape.bounds();
            aim = new Vec3(target.getX() + b.getCenter().x,
                    target.getY() + b.getCenter().y,
                    target.getZ() + b.getCenter().z);
        }
        aimTarget = aim;
        updateRotation(aim);
        setChanged();
        syncToClient();
    }

    /** 清除绑定与瞄准，恢复沿朝向发射 */
    public void clearBinding() {
        boundPos = null;
        aimTarget = null;
        setChanged();
        syncToClient();
    }

    /** 按瞄准点更新模型旋转角（仿植物魔法：水平角 + 俯仰角，360° 无死角） */
    private void updateRotation(Vec3 aim) {
        Vec3 center = Vec3.atCenterOf(getBlockPos());
        double dx = aim.x - center.x, dy = aim.y - center.y, dz = aim.z - center.z;
        double yaw = Math.toDegrees(Math.atan2(-dx, -dz));
        rotationX = (float) (yaw - 90.0);
        if (rotationX < 0) rotationX += 360.0F;
        if (rotationX >= 360.0F) rotationX -= 360.0F;
        rotationY = (float) Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
    }

    /** 未绑定时按朝向给默认角度（模型北向基准） */
    public static float[] facingAngles(Direction facing) {
        return switch (facing) {
            case NORTH -> new float[]{270.0F, 0.0F};
            case SOUTH -> new float[]{90.0F, 0.0F};
            case EAST -> new float[]{180.0F, 0.0F};
            case WEST -> new float[]{0.0F, 0.0F};
            case UP -> new float[]{270.0F, 90.0F};
            case DOWN -> new float[]{270.0F, -90.0F};
        };
    }

    /** 绑定/清除后立刻把数据推给客户端（渲染器与连接线要用） */
    private void syncToClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // ===== 客户端同步 =====

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        load(tag);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket pkt) {
        load(pkt.getTag());
    }

    public static String roundDisplayName(ItemStack round) {
        if (round.isEmpty()) return "空";
        SpellGraph graph = SpellGraph.fromRound(round);
        if (graph != null) return round.getHoverName().getString();
        String spell = com.psionics.item.SpellRoundItem.getSpell(round);
        return com.psionics.item.SpellRoundItem.spellName(spell);
    }

    /** 单发术式的灵能消耗（图术式按总耗能，老式按核心定价） */
    private static int roundCost(ItemStack round) {
        SpellGraph graph = SpellGraph.fromRound(round);
        if (graph != null) return graph.totalCost();
        String spell = com.psionics.item.SpellRoundItem.getSpell(round);
        return switch (spell) {
            case "burn" -> ((com.psionics.item.SpellCoreItem) GoldWorks.SPELL_CORE_BURN.get()).energyCost();
            case "heal" -> ((com.psionics.item.SpellCoreItem) GoldWorks.SPELL_CORE_HEAL.get()).energyCost();
            case "blink" -> ((com.psionics.item.SpellCoreItem) GoldWorks.SPELL_CORE_BLINK.get()).energyCost();
            default -> ((com.psionics.item.SpellCoreItem) GoldWorks.SPELL_CORE_BOLT.get()).energyCost();
        };
    }

    /** 红石上升沿发射一次：有权杖瞄准点就朝目标射，没瞄准就沿朝向射线，命中实体或方块就落效果 */
    public void fire(Level level, BlockPos pos, Direction facing) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (round.isEmpty()) {
            serverLevel.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                    net.minecraft.sounds.SoundEvents.DISPENSER_FAIL, SoundSource.BLOCKS, 0.6F, 1.2F);
            return;
        }

        // 增幅水晶：每颗耗能 -10%（乘法叠加后取整）
        int cost = (int) Math.round(roundCost(round) * Math.pow(0.9, amplifiers));
        if (energy < cost) {
            serverLevel.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                    net.minecraft.sounds.SoundEvents.DISPENSER_FAIL, SoundSource.BLOCKS, 0.6F, 0.7F);
            return;
        }

        // 灵能环境：含量过低时术式无法凝聚
        if (!com.psionics.spirit.SpiritEnvironmentEffects.magicUsable(serverLevel, pos)) return;

        Vec3 center = Vec3.atCenterOf(pos);
        // 瞄准目标优先：指哪瞄哪；未瞄准就沿朝向
        Vec3 dir;
        Vec3 end;
        if (aimTarget != null) {
            dir = aimTarget.subtract(center);
            if (dir.lengthSqr() < 0.01) return;
            dir = dir.normalize();
            end = aimTarget.add(dir.scale(0.5));
        } else {
            dir = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
            end = center.add(dir.scale(effectiveRange()));
        }
        // 枪口：从方块中心沿发射方向偏移约 0.7，避开自身碰撞
        Vec3 muzzle = center.add(dir.scale(0.7));

        // 射线：先找方块遮挡点，再找路径上的第一个实体
        BlockHitResult blockHit = serverLevel.clip(new ClipContext(muzzle, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
        Vec3 blockPos = blockHit.getLocation();
        double maxDist = blockPos.distanceTo(muzzle);

        EntityHitResult entityHit = findEntity(serverLevel, muzzle, dir, maxDist);

        int rgb = getColorRgb();

        // 命中的是术式中继器（单相/多相，且没有更近的实体）：交给中继器续射，不在这里落效果
        if (entityHit == null
                && serverLevel.getBlockEntity(blockHit.getBlockPos())
                        instanceof com.psionics.blockentity.RelayBeamCarrier relay) {
            Vec3 relayHit = blockHit.getLocation();
            Vec3 segDir = relayHit.subtract(muzzle);
            if (segDir.lengthSqr() >= 0.01) {
                com.psionics.entity.SpiritBulletEntity.spawnBeam(serverLevel,
                        muzzle.add(segDir.normalize().scale(0.3)), relayHit, rgb);
            }
            relay.continueBeam(serverLevel, round, rgb, 1);
            energy -= cost;
            setChanged();
            serverLevel.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                    SoundEvents.EVOKER_CAST_SPELL, SoundSource.BLOCKS, 0.8F, 1.4F);
            return;
        }

        Vec3 hitPos = entityHit != null ? entityHit.getLocation() : blockPos;
        applyRoundAt(serverLevel, round, hitPos, entityHit, rgb, muzzle);

        energy -= cost;
        setChanged();
        serverLevel.playSound(null, pos.getX(), pos.getY(), pos.getZ(),
                SoundEvents.EVOKER_CAST_SPELL, SoundSource.BLOCKS, 0.8F, 1.4F);
    }

    /**
     * 落术式效果（发射器与中继器共用）：画一段光束到命中点，按弹的类型落效果。
     *
     * @param from 光束起点（枪口/中继器出口），用于计算光束方向
     */
    static void applyRoundAt(ServerLevel serverLevel, ItemStack round, Vec3 hitPos,
                             @Nullable EntityHitResult entityHit, int rgb, Vec3 from) {
        applyRoundAt(serverLevel, round, hitPos, entityHit, rgb, from, 1.0F);
    }

    /** 带均分系数的版本：scale = 1/光束数，多相中继器按光束量把效果均分到每个目标 */
    static void applyRoundAt(ServerLevel serverLevel, ItemStack round, Vec3 hitPos,
                             @Nullable EntityHitResult entityHit, int rgb, Vec3 from, float scale) {
        Vec3 hitDir = hitPos.subtract(from);
        if (hitDir.lengthSqr() < 0.01) return;
        hitDir = hitDir.normalize();

        com.psionics.entity.SpiritBulletEntity.spawnBeam(serverLevel,
                from.add(hitDir.scale(0.3)), hitPos, rgb);

        SpellGraph graph = SpellGraph.fromRound(round);
        if (graph != null) {
            graph.attachModifiers();
            if (graph.validate() == null) {
                com.psionics.entity.SpiritBulletEntity.applyGraph(serverLevel, graph, hitPos,
                        entityHit != null ? List.of(entityHit.getEntity()) : List.of(), null, scale);
            }
        } else {
            String spell = com.psionics.item.SpellRoundItem.getSpell(round);
            com.psionics.entity.SpiritBulletEntity.applySpell(serverLevel, spell, hitPos,
                    entityHit != null ? entityHit.getEntity() : null, null, scale);
        }
    }

    /** 在射线方向上找第一个命中的实体（忽略自身，发射器没有实体，直接全查） */
    public static EntityHitResult findEntity(ServerLevel level, Vec3 from, Vec3 dir, double maxDist) {
        Vec3 view = from.add(dir.scale(maxDist));
        var aabb = new net.minecraft.world.phys.AABB(from, view).inflate(1.0);
        net.minecraft.world.entity.Entity closest = null;
        double best = Double.MAX_VALUE;
        for (var e : level.getEntities(null, aabb)) {
            var hit = e.getBoundingBox().clip(from, view);
            if (hit.isEmpty()) continue;
            double d = hit.get().distanceToSqr(from);
            if (d < best) {
                best = d;
                closest = e;
            }
        }
        return closest == null ? null : new EntityHitResult(closest, closest.position());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energy = tag.getInt("Energy");
        bloodTint = tag.getBoolean("BloodTint");
        round = tag.contains("Round") ? ItemStack.of(tag.getCompound("Round")) : ItemStack.EMPTY;
        amplifiers = Math.max(0, Math.min(MAX_AMPLIFIERS, tag.getInt("Amplifiers")));
        aimTarget = tag.contains("AimX")
                ? new Vec3(tag.getDouble("AimX"), tag.getDouble("AimY"), tag.getDouble("AimZ"))
                : null;
        boundPos = tag.contains("BoundX")
                ? new BlockPos(tag.getInt("BoundX"), tag.getInt("BoundY"), tag.getInt("BoundZ"))
                : null;
        rotationX = tag.getFloat("RotX");
        rotationY = tag.getFloat("RotY");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Energy", energy);
        tag.putBoolean("BloodTint", bloodTint);
        tag.putInt("Amplifiers", amplifiers);
        if (!round.isEmpty()) {
            CompoundTag t = new CompoundTag();
            round.save(t);
            tag.put("Round", t);
        }
        if (aimTarget != null) {
            tag.putDouble("AimX", aimTarget.x);
            tag.putDouble("AimY", aimTarget.y);
            tag.putDouble("AimZ", aimTarget.z);
        }
        if (boundPos != null) {
            tag.putInt("BoundX", boundPos.getX());
            tag.putInt("BoundY", boundPos.getY());
            tag.putInt("BoundZ", boundPos.getZ());
        }
        tag.putFloat("RotX", rotationX);
        tag.putFloat("RotY", rotationY);
    }
}
