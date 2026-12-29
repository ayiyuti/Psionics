package com.psionics.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 中继器续射的共用射线逻辑：单相与多相中继器都从这里出光束。
 * 从起点朝终点做射线，命中实体或方块就落术式效果；
 * 命中的还是中继器（单相/多相）就链式续射（深度上限 MAX_CHAIN）。
 */
public final class RelayBeamUtil {

    private RelayBeamUtil() {
    }

    /**
     * 朝一个目标点续射。
     *
     * @param center 中继器方块中心（光束起点基准）
     * @param end    射线终点（绑定目标点略过中心，或沿朝向的射程尽头）
     * @param round  发射器里的术式弹
     * @param rgb    光束颜色
     * @param depth  当前链式深度
     */
    public static void fireToward(ServerLevel serverLevel, Vec3 center, Vec3 end,
                                  ItemStack round, int rgb, int depth) {
        fireToward(serverLevel, center, end, round, rgb, depth, 1.0F);
    }

    /** 带均分系数的版本：scale = 1/光束数，多相中继器按光束量把效果均分到每个目标 */
    public static void fireToward(ServerLevel serverLevel, Vec3 center, Vec3 end,
                                  ItemStack round, int rgb, int depth, float scale) {
        if (depth > SpellRelayBlockEntity.MAX_CHAIN) return;
        Vec3 dir = end.subtract(center);
        if (dir.lengthSqr() < 0.01) return;
        dir = dir.normalize();
        Vec3 muzzle = center.add(dir.scale(0.6));

        BlockHitResult blockHit = serverLevel.clip(new net.minecraft.world.level.ClipContext(muzzle, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, null));
        Vec3 blockPos = blockHit.getLocation();
        double maxDist = blockPos.distanceTo(muzzle);

        EntityHitResult entityHit = SpellEmitterBlockEntity.findEntity(serverLevel, muzzle, dir, maxDist);

        // 命中的还是中继器（单相/多相）：先画到它的一段光束，再由它续射
        if (entityHit == null
                && serverLevel.getBlockEntity(blockHit.getBlockPos()) instanceof RelayBeamCarrier next) {
            Vec3 relayHit = blockHit.getLocation();
            Vec3 segDir = relayHit.subtract(muzzle);
            if (segDir.lengthSqr() >= 0.01) {
                com.psionics.entity.SpiritBulletEntity.spawnBeam(serverLevel,
                        muzzle.add(segDir.normalize().scale(0.3)), relayHit, rgb);
            }
            next.continueBeam(serverLevel, round, rgb, depth + 1);
            return;
        }

        Vec3 hitPos = entityHit != null ? entityHit.getLocation() : blockPos;
        SpellEmitterBlockEntity.applyRoundAt(serverLevel, round, hitPos, entityHit, rgb, muzzle, scale);
    }

    /** 计算绑定目标的瞄准点：取目标方块碰撞箱中心（与发射器 bindTo 同款） */
    public static Vec3 computeAim(BlockPos target, net.minecraft.world.level.Level level) {
        var shape = level.getBlockState(target).getShape(level, target);
        if (shape.isEmpty()) {
            return Vec3.atCenterOf(target);
        }
        var b = shape.bounds();
        return new Vec3(target.getX() + b.getCenter().x,
                target.getY() + b.getCenter().y,
                target.getZ() + b.getCenter().z);
    }
}
