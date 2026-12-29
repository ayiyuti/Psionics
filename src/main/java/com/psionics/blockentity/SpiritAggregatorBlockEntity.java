package com.psionics.blockentity;

import com.psionics.GoldWorks;
import com.psionics.compat.GoetySoulCompat;
import com.psionics.compat.MagicEnergyCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * 灵能汇聚器：能量转换装置，没有存储。
 * 带灵能球属性的术式打中它时，把灵能按 1:10 转成魔法模组装置的能量——
 * 旁边是魔力盆（植物魔法）就充魔力，魔源罐（新生魔艺）就充魔源，以此类推。
 * 丢在旁边的图腾饰品（诡厄巫法）按配置比例充灵魂能量；
 * 2 格内的灵魂方舟也会充能，灵魂能量进入方舟拥有者的灵魂能量库。
 * 溢出接力：紧贴的装置满了（或只装得下一部分），剩余的顺着连在一起的
 * 存储网络由近到远继续传递——一排魔源罐挨着放，第一个满了自动灌第二个，以此类推。
 * 只对魔法类模组的装置生效，搜索沿存储方块逐格向外，上限 16 格 / 256 个装置。
 */
public class SpiritAggregatorBlockEntity extends BlockEntity {

    /** 接力搜索的最大距离（欧氏距离的平方） */
    private static final int MAX_RANGE_SQR = 16 * 16;
    /** 接力搜索的最大装置数，防止超大连网络卡顿 */
    private static final int MAX_SCAN = 256;

    public SpiritAggregatorBlockEntity(BlockPos pos, BlockState state) {
        super(GoldWorks.SPIRIT_AGGREGATOR_BE.get(), pos, state);
    }

    /** 收到灵能：按比例转成魔法装置的能量，满了由近到远接力，返回实际吸收的灵能点数 */
    public int receiveSpirit(int amount) {
        if (!(level instanceof ServerLevel serverLevel) || amount <= 0) return 0;
        int remaining = amount;

        // 丢在旁边的图腾饰品（诡厄巫法）：灵能按配置比例换灵魂能量，优先充附近掉落物
        remaining -= chargeNearbyTotems(serverLevel, remaining);

        // 由近到广度优先遍历相连的存储网络：先充紧贴的，满了顺着存储方块继续向外找
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        visited.add(worldPosition);
        queue.add(worldPosition);
        int scanned = 0;

        while (!queue.isEmpty() && remaining > 0 && scanned < MAX_SCAN) {
            BlockPos cur = queue.poll();
            for (Direction d : Direction.values()) {
                if (remaining <= 0) break;
                BlockPos next = cur.relative(d);
                if (!visited.add(next)) continue;
                if (next.distSqr(worldPosition) > MAX_RANGE_SQR) continue;
                BlockEntity nb = level.getBlockEntity(next);
                if (nb == null) continue;
                // 灵能方舟：灵能按配置比例转成灵魂能量存进方舟（方舟不中转，到此为止）
                if (nb instanceof SpiritArcaBlockEntity arca) {
                    scanned++;
                    double arcaRate = GoetySoulCompat.convertRate();
                    if (arcaRate > 0 && remaining > 0) {
                        int souls = (int) Math.min(Integer.MAX_VALUE, (double) remaining * arcaRate);
                        int added = arca.addSouls(souls);
                        if (added > 0) {
                            remaining -= (int) (added / arcaRate);
                            serverLevel.sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                                    next.getX() + 0.5, next.getY() + 0.8, next.getZ() + 0.5,
                                    3, 0.2, 0.2, 0.2, 0.0);
                            serverLevel.sendParticles(ParticleTypes.SOUL,
                                    next.getX() + 0.5, next.getY() + 1.0, next.getZ() + 0.5,
                                    1, 0.1, 0.1, 0.1, 0.01);
                        }
                    }
                    continue;
                }
                if (!MagicEnergyCompat.isStorage(nb)) continue;
                scanned++;

                int used = MagicEnergyCompat.receiveSpirit(nb, remaining);
                if (used > 0) {
                    remaining -= used;
                    // 灵气光点飘向被充能的装置
                    serverLevel.sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                            next.getX() + 0.5, next.getY() + 0.5, next.getZ() + 0.5,
                            3, 0.2, 0.2, 0.2, 0.0);
                    serverLevel.sendParticles(ParticleTypes.END_ROD,
                            next.getX() + 0.5, next.getY() + 0.7, next.getZ() + 0.5,
                            2, 0.15, 0.15, 0.15, 0.01);
                }
                // 无论这个装置满没满，都顺着它继续向外接力（只充能不中转的装置到此为止）
                queue.add(next);
            }
        }
        return amount - remaining;
    }

    /**
     * 充能汇聚器周围掉落的图腾饰品（诡厄巫法灵魂图腾等）和灵魂方舟方块。
     * 图腾：直接充入饰品；方舟：充入拥有者玩家的灵魂能量库。
     * 灵能按配置比例换灵魂能量，返回实际消耗的灵能点数。
     */
    private int chargeNearbyTotems(ServerLevel serverLevel, int spirit) {
        double rate = GoetySoulCompat.convertRate();
        if (spirit <= 0 || rate <= 0) return 0;
        int used = 0;
        var aabb = new net.minecraft.world.phys.AABB(worldPosition).inflate(2.0);
        for (net.minecraft.world.entity.item.ItemEntity drop : serverLevel.getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class, aabb)) {
            if (used >= spirit) break;
            ItemStack stack = drop.getItem();
            if (!GoetySoulCompat.isTotem(stack) || GoetySoulCompat.isFull(stack)) continue;
            int souls = (int) Math.min((spirit - used) * rate,
                    (double) GoetySoulCompat.getMaxSouls(stack) - GoetySoulCompat.getSouls(stack));
            if (souls <= 0) continue;
            int added = GoetySoulCompat.addSouls(stack, souls);
            if (added <= 0) continue;
            drop.setItem(stack);
            used += (int) (added / rate);
            // 灵气光点飘向图腾
            serverLevel.sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                    drop.getX(), drop.getY() + 0.3, drop.getZ(), 3, 0.2, 0.2, 0.2, 0.0);
            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL,
                    drop.getX(), drop.getY() + 0.4, drop.getZ(), 1, 0.1, 0.1, 0.1, 0.01);
        }

        // 旁边的灵魂方舟：充能拥有者玩家的灵魂能量库（方舟激活时存身上，未激活时转存随身图腾）
        if (used < spirit && GoetySoulCompat.hasArcaSupport()) {
            BlockPos min = BlockPos.containing(aabb.minX, aabb.minY, aabb.minZ);
            BlockPos max = BlockPos.containing(aabb.maxX, aabb.maxY, aabb.maxZ);
            for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
                if (used >= spirit) break;
                BlockEntity be = serverLevel.getBlockEntity(pos.immutable());
                if (!GoetySoulCompat.isArca(be)) continue;
                Player owner = GoetySoulCompat.getArcaPlayer(be);
                if (owner == null) continue;
                int souls = (int) ((spirit - used) * rate);
                if (souls <= 0) break;
                int added = GoetySoulCompat.addPlayerSouls(owner, souls);
                if (added <= 0) continue;
                used += (int) (added / rate);
                // 灵气光点飘向方舟
                serverLevel.sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                        pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.0);
                serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL,
                        pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 1, 0.1, 0.1, 0.1, 0.01);
            }
        }
        return used;
    }
}
