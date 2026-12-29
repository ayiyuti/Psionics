package com.psionics.spirit;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 灵能扩散登记表：记录当前有灵能粉在工作的扩散核心位置。
 * 透镜读到的含灵能量 = 环境基础值 + 附近工作核心的加成。
 * 核心装填灵能粉时登记，耗尽/被拆/区块卸载时注销。
 */
public final class SpiritDiffusion {

    /** 每个工作核心提供的灵能加成 */
    public static final int BONUS_PER_CORE = 15;
    /** 加成上限（防止堆核心刷满） */
    public static final int BONUS_CAP = 45;
    /** 核心影响半径（水平切比雪夫距离） */
    public static final int RADIUS = 24;

    private static final Map<ResourceKey<Level>, Set<BlockPos>> ACTIVE = new ConcurrentHashMap<>();

    public static void register(Level level, BlockPos pos) {
        ACTIVE.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet())
                .add(pos.immutable());
    }

    public static void unregister(Level level, BlockPos pos) {
        Set<BlockPos> set = ACTIVE.get(level.dimension());
        if (set != null) set.remove(pos.immutable());
    }

    /** 附近工作核心提供的灵能加成（0 ~ BONUS_CAP） */
    public static int bonusAt(Level level, BlockPos pos) {
        Set<BlockPos> set = ACTIVE.get(level.dimension());
        if (set == null || set.isEmpty()) return 0;
        int bonus = 0;
        for (BlockPos core : set) {
            if (Math.abs(core.getX() - pos.getX()) <= RADIUS
                    && Math.abs(core.getZ() - pos.getZ()) <= RADIUS) {
                bonus += BONUS_PER_CORE;
                if (bonus >= BONUS_CAP) return BONUS_CAP;
            }
        }
        return bonus;
    }
}
