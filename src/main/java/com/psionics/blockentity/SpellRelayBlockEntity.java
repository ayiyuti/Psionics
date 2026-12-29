package com.psionics.blockentity;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * 术式中继器方块实体：接收发射器光束并朝自己的朝向（或权杖绑定目标）续射，
 * 延长射程；可链式串联（深度上限 8）。中继器不耗灵能（发射器已扣）。
 * 绑定/瞄准数据与发射器同款：权杖两步绑定后朝绑定目标续射。
 */
public class SpellRelayBlockEntity extends BlockEntity implements RelayBeamCarrier {

    public static final double RANGE = 24.0;
    public static final int MAX_CHAIN = 8;

    /** 权杖绑定的续射目标；null 时沿朝向续射 */
    @Nullable
    private Vec3 aimTarget = null;
    /** 绑定的目标方块（记录用，续射以 aimTarget 为准） */
    @Nullable
    private BlockPos boundPos = null;

    public SpellRelayBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPELL_RELAY_BE.get(), pos, state);
    }

    @Nullable
    public Vec3 getAimTarget() {
        return aimTarget;
    }

    @Nullable
    public BlockPos getBoundPos() {
        return boundPos;
    }

    /** 权杖两步绑定完成：记住目标，续射朝它（与发射器 bindTo 同款） */
    public void bindTo(BlockPos target, net.minecraft.world.level.Level level) {
        boundPos = target.immutable();
        aimTarget = RelayBeamUtil.computeAim(target, level);
        setChanged();
        syncToClient();
    }

    /** 清除绑定，恢复沿朝向续射 */
    public void clearBinding() {
        boundPos = null;
        aimTarget = null;
        setChanged();
        syncToClient();
    }

    private void syncToClient() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /**
     * 续射：从中继器中心沿朝向（或绑定目标）做射线，命中实体或方块就落术式效果；
     * 命中的还是中继器就继续链式续射（深度上限 MAX_CHAIN）。
     *
     * @param round  发射器里的术式弹
     * @param rgb    光束颜色（跟发射器染色走）
     * @param depth  当前链式深度（发射器直接命中为 0）
     */
    @Override
    public void continueBeam(ServerLevel serverLevel, net.minecraft.world.item.ItemStack round, int rgb, int depth) {
        if (depth > MAX_CHAIN) return;
        Vec3 center = Vec3.atCenterOf(worldPosition);
        Vec3 end;
        if (aimTarget != null) {
            Vec3 dir = aimTarget.subtract(center);
            if (dir.lengthSqr() < 0.01) return;
            dir = dir.normalize();
            end = aimTarget.add(dir.scale(0.5));
        } else {
            Direction facing = getBlockState().getValue(
                    com.psionics.block.SpellRelayBlock.FACING);
            Vec3 dir = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
            end = center.add(dir.scale(RANGE));
        }
        RelayBeamUtil.fireToward(serverLevel, center, end, round, rgb, depth);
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
        aimTarget = tag.contains("AimX")
                ? new Vec3(tag.getDouble("AimX"), tag.getDouble("AimY"), tag.getDouble("AimZ"))
                : null;
        boundPos = tag.contains("BoundX")
                ? new BlockPos(tag.getInt("BoundX"), tag.getInt("BoundY"), tag.getInt("BoundZ"))
                : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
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
    }
}
