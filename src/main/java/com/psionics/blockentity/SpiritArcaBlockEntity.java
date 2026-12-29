package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.compat.GoetySoulCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 灵能方舟：与诡厄巫法联动的灵魂方舟（简化便宜版）。
 * - 放置时绑定拥有者（放置者），并激活其灵魂网络（镜像原版方舟，但不设复活点——没有复活能量）。
 * - 内部灵魂能量存储 50000（原版方舟上限 100000 的一半，便宜=半容量）。
 * - 灵能汇聚器和灵能球术式可以往里充能（灵能按通用转化比换成灵魂能量）。
 * - 拥有者右键把存储的灵魂能量转进自己的灵魂网络；拥有者在附近时被动缓慢供给。
 */
public class SpiritArcaBlockEntity extends BlockEntity {

    /** 灵魂能量存储上限（原版方舟 100000 的一半） */
    public static final int CAPACITY = 50_000;
    /** 拥有者在附近时，每秒被动供给的灵魂能量点数 */
    public static final int PASSIVE_SUPPLY_PER_SECOND = 10;
    /** 被动供给的搜索半径 */
    private static final double SUPPLY_RANGE = 8.0;

    private java.util.UUID ownerUUID;
    private int souls = 0;

    public SpiritArcaBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPIRIT_ARCA_BE.get(), pos, state);
    }

    public java.util.UUID getOwnerUUID() {
        return ownerUUID;
    }

    public void setOwner(java.util.UUID uuid) {
        this.ownerUUID = uuid;
        setChanged();
    }

    public int getSouls() {
        return souls;
    }

    public int getCapacity() {
        return CAPACITY;
    }

    /** 往方舟里充 souls 点灵魂能量，返回实际充入的点数 */
    public int addSouls(int souls) {
        if (souls <= 0) return 0;
        int actual = Math.min(souls, CAPACITY - this.souls);
        if (actual <= 0) return 0;
        this.souls += actual;
        setChanged();
        return actual;
    }

    /** 从方舟里取 souls 点灵魂能量，返回实际取出的点数 */
    public int drainSouls(int souls) {
        if (souls <= 0) return 0;
        int actual = Math.min(souls, this.souls);
        if (actual <= 0) return 0;
        this.souls -= actual;
        setChanged();
        return actual;
    }

    /** 拥有者玩家，不在线返回 null */
    public Player getOwnerPlayer() {
        if (ownerUUID == null || !(level instanceof ServerLevel serverLevel)) return null;
        ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(ownerUUID);
        return player;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritArcaBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        // 拥有者在附近时被动缓慢供给（每秒少量）
        if (be.souls > 0 && level.getGameTime() % 20L == 0L) {
            Player owner = be.getOwnerPlayer();
            if (owner != null && owner.blockPosition().distSqr(pos) <= SUPPLY_RANGE * SUPPLY_RANGE) {
                int give = Math.min(be.souls, PASSIVE_SUPPLY_PER_SECOND);
                int added = GoetySoulCompat.addPlayerSouls(owner, give);
                if (added > 0) {
                    be.drainSouls(added);
                    // 灵魂光点从方舟飘向拥有者
                    serverLevel.sendParticles(ParticleTypes.SOUL,
                            pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                            1, 0.2, 0.3, 0.2, 0.01);
                }
            }
        }

        // 存有灵魂能量时偶尔冒灵魂粒子（满的时候更明显）
        if (be.souls > 0 && level.getGameTime() % 40L == 0L) {
            serverLevel.sendParticles(ParticleTypes.SOUL,
                    pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                    be.souls >= CAPACITY ? 2 : 1, 0.25, 0.2, 0.25, 0.01);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (ownerUUID != null) tag.putUUID("Owner", ownerUUID);
        tag.putInt("Souls", souls);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ownerUUID = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        souls = Math.max(0, Math.min(CAPACITY, tag.getInt("Souls")));
    }
}
