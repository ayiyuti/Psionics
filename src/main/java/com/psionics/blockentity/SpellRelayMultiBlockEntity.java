package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 多相中继器方块实体：单相中继器的多目标版。
 * 可绑定最多 MAX_TARGETS 个目标，光束到来时同时朝每个绑定目标续射，
 * 每个目标都完整落一次术式效果；没绑定时沿自身朝向续射（与单相同款）。
 * 绑定/瞄准数据与发射器同款：权杖两步绑定，每次绑定追加一个目标。
 */
public class SpellRelayMultiBlockEntity extends BlockEntity implements RelayBeamCarrier {

    public static final double RANGE = SpellRelayBlockEntity.RANGE;
    public static final int MAX_CHAIN = SpellRelayBlockEntity.MAX_CHAIN;
    /** 最多同时命中的目标数 */
    public static final int MAX_TARGETS = 5;

    /** 绑定的目标方块（与 aimTargets 一一对应） */
    private final List<BlockPos> boundPositions = new ArrayList<>();
    /** 绑定目标的瞄准点（碰撞箱中心） */
    private final List<Vec3> aimTargets = new ArrayList<>();

    public SpellRelayMultiBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPELL_RELAY_MULTI_BE.get(), pos, state);
    }

    public List<BlockPos> getBoundPositions() {
        return boundPositions;
    }

    public List<Vec3> getAimTargets() {
        return aimTargets;
    }

    public int getTargetCount() {
        return boundPositions.size();
    }

    /** 绑定结果 */
    public enum BindResult { ADDED, UPDATED, REMOVED, FULL }

    /**
     * 权杖两步绑定完成：目标已绑定过就解绑（再点一次解绑），
     * 同位置重复出现视为重新对准，否则追加新目标。
     */
    public BindResult toggleBinding(BlockPos target, net.minecraft.world.level.Level level) {
        for (int i = 0; i < boundPositions.size(); i++) {
            if (boundPositions.get(i).equals(target)) {
                boundPositions.remove(i);
                aimTargets.remove(i);
                setChanged();
                syncToClient();
                return BindResult.REMOVED;
            }
        }
        Vec3 aim = RelayBeamUtil.computeAim(target, level);
        if (boundPositions.size() >= MAX_TARGETS) {
            return BindResult.FULL;
        }
        boundPositions.add(target.immutable());
        aimTargets.add(aim);
        setChanged();
        syncToClient();
        return BindResult.ADDED;
    }

    /** 清除全部绑定，恢复沿朝向续射 */
    public void clearBindings() {
        boundPositions.clear();
        aimTargets.clear();
        setChanged();
        syncToClient();
    }

    private void syncToClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /**
     * 续射：有绑定目标时同时朝每个目标各射一道（每个目标完整落一次效果）；
     * 没绑定时沿朝向续射（与单相中继器同款）。命中的还是中继器就链式续射。
     *
     * @param round  发射器里的术式弹
     * @param rgb    光束颜色（跟发射器染色走）
     * @param depth  当前链式深度（发射器直接命中为 0）
     */
    @Override
    public void continueBeam(ServerLevel serverLevel, ItemStack round, int rgb, int depth) {
        if (depth > MAX_CHAIN) return;
        Vec3 center = Vec3.atCenterOf(worldPosition);

        if (aimTargets.isEmpty()) {
            Direction facing = getBlockState().getValue(
                    com.psionics.block.SpellRelayMultiBlock.FACING);
            Vec3 dir = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
            RelayBeamUtil.fireToward(serverLevel, center, center.add(dir.scale(RANGE)), round, rgb, depth);
            return;
        }

        // 效果按光束量均分：每个目标吃到 1/N 的效果数值，总量与单相一发相当
        float scale = 1.0F / aimTargets.size();
        for (Vec3 target : aimTargets) {
            Vec3 dir = target.subtract(center);
            if (dir.lengthSqr() < 0.01) continue;
            dir = dir.normalize();
            Vec3 end = target.add(dir.scale(0.5));
            RelayBeamUtil.fireToward(serverLevel, center, end, round, rgb, depth, scale);
        }
    }

    // ===== 客户端同步（照发射器三件套） =====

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

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        boundPositions.clear();
        aimTargets.clear();
        ListTag list = tag.getList("Targets", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            boundPositions.add(new BlockPos(t.getInt("BoundX"), t.getInt("BoundY"), t.getInt("BoundZ")));
            aimTargets.add(new Vec3(t.getDouble("AimX"), t.getDouble("AimY"), t.getDouble("AimZ")));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < boundPositions.size(); i++) {
            CompoundTag t = new CompoundTag();
            BlockPos p = boundPositions.get(i);
            Vec3 a = aimTargets.get(i);
            t.putInt("BoundX", p.getX());
            t.putInt("BoundY", p.getY());
            t.putInt("BoundZ", p.getZ());
            t.putDouble("AimX", a.x);
            t.putDouble("AimY", a.y);
            t.putDouble("AimZ", a.z);
            list.add(t);
        }
        tag.put("Targets", list);
    }
}
