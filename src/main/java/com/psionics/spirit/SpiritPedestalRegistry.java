package com.psionics.spirit;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 正在充能的灵能台座登记表（内存态，与 SpiritDiffusion 同风格）。
 * 台座上有石板且未充满时登记；充满、取出、拆掉或区块卸载时注销。
 * 环境灵能的消耗按这里统计的台数计算。
 */
public final class SpiritPedestalRegistry {

    private static final Map<ResourceKey<Level>, Map<BlockPos, Boolean>> ACTIVE = new ConcurrentHashMap<>();

    private SpiritPedestalRegistry() {}

    /** 更新台座的充能状态：charging = 有石板且未充满 */
    public static void setCharging(Level level, BlockPos pos, boolean charging) {
        Map<BlockPos, Boolean> map = ACTIVE.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>());
        if (charging) map.put(pos.immutable(), Boolean.TRUE);
        else map.remove(pos.immutable());
    }

    /** 按环境状态格子统计正在充能的台座数量 */
    public static Map<Long, Integer> countChargingByCell(ResourceKey<Level> dim) {
        Map<BlockPos, Boolean> map = ACTIVE.get(dim);
        Map<Long, Integer> out = new HashMap<>();
        if (map == null || map.isEmpty()) return out;
        for (BlockPos pos : map.keySet()) {
            out.merge(SpiritAmbientState.cellKey(pos.getX(), pos.getZ()), 1, Integer::sum);
        }
        return out;
    }
}
