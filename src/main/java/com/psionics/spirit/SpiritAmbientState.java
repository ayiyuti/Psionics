package com.psionics.spirit;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

/**
 * 灵能环境的动态层：在基础噪声值之上叠加两块会缓慢变化的状态。
 *
 * - 消耗（drain）：附近正在充能的灵能台座变多时，环境灵能被慢慢抽走。
 *   只有一台在充时不抽（充能本身不直接扣环境灵气），两台起才按台数抬目标值。
 * - 提升（boost）：灵能台座进入充能模式后，缓慢消耗石板能量抬高环境灵能，
 *   可以突破 100 上限；停止供能后自然回落。
 *
 * 状态按 32x32 方块的格子记账，随维度存盘（SavedData），重启不丢。
 * 实际读数：环境灵能 = 基础噪声 + 扩散核心加成 + 提升 - 消耗，最低 0，上限不封。
 */
public class SpiritAmbientState extends SavedData {

    public static final int CELL = 32;                // 状态格子边长（方块）
    public static final float DRAIN_CAP = 60;         // 消耗上限
    public static final float DRAIN_PER_EXTRA = 8;    // 每多一台正在充能的台座，目标消耗值 +8
    public static final float DRAIN_RATE = 1.0f;      // 每秒向目标靠拢的速度（下降）
    public static final float RECOVER_RATE = 0.5f;    // 没人充能时每秒恢复速度
    public static final float BOOST_CAP = 50;         // 提升上限
    public static final float BOOST_DECAY = 1.0f;     // 提升每秒自然回落
    public static final float BOOST_PER_SECOND = 2.0f;// 每台充能中的台座每秒抬升量

    private final Map<Long, float[]> cells = new HashMap<>();

    /** 格子键：32x32 方块一格（与 SpiritPedestalRegistry 共用口径） */
    public static long cellKey(int x, int z) {
        return ((long) (x >> 5) << 32) | ((z >> 5) & 0xFFFFFFFFL);
    }

    public static SpiritAmbientState get(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) return null;
        return serverLevel.getDataStorage().computeIfAbsent(
                SpiritAmbientState::load, SpiritAmbientState::new, "goldworks_spirit_ambient");
    }

    public float drainAt(int x, int z) {
        float[] c = cells.get(cellKey(x, z));
        return c == null ? 0 : c[0];
    }

    public float boostAt(int x, int z) {
        float[] c = cells.get(cellKey(x, z));
        return c == null ? 0 : c[1];
    }

    /** 台座充能模式每秒调用：抬升所在格子的环境灵能 */
    public void addBoost(int x, int z, float amount) {
        float[] c = cells.computeIfAbsent(cellKey(x, z), k -> new float[2]);
        c[1] = Math.min(BOOST_CAP, c[1] + amount);
        setDirty();
    }

    /** 每秒维护：消耗向目标靠拢（充得越多目标越高），提升自然回落 */
    public void tickSecond(Level level) {
        Map<Long, Integer> charging = SpiritPedestalRegistry.countChargingByCell(level.dimension());
        java.util.Set<Long> keys = new HashSet<>(cells.keySet());
        keys.addAll(charging.keySet());
        for (Long key : keys) {
            float[] c = cells.computeIfAbsent(key, k -> new float[2]);
            int count = charging.getOrDefault(key, 0);
            float target = Math.min(DRAIN_CAP, Math.max(0, count - 1) * DRAIN_PER_EXTRA);
            if (c[0] < target) c[0] = Math.min(target, c[0] + DRAIN_RATE);
            else if (c[0] > target) c[0] = Math.max(target, c[0] - RECOVER_RATE);
            if (c[1] > 0) c[1] = Math.max(0, c[1] - BOOST_DECAY);
            if (c[0] == 0 && c[1] == 0) cells.remove(key);
        }
        setDirty();
    }

    /** 实际环境灵能：基础噪声 + 扩散核心加成 + 提升 - 消耗，最低 0，不封顶 */
    public static int effectiveEnergy(ServerLevel level, int x, int z) {
        long seed = level.getServer().getWorldData().worldGenOptions().seed();
        int base = SpiritAmbient.getEnergy(seed, x, z);
        int bonus = SpiritDiffusion.bonusAt(level, new net.minecraft.core.BlockPos(x, 0, z));
        SpiritAmbientState state = get(level);
        float dyn = state == null ? 0 : state.boostAt(x, z) - state.drainAt(x, z);
        int result = Math.max(0, (int) Math.round(base + bonus + dyn));
        // 生灵之地：灵能起步 60（基础再低也按 60 算），上限 300
        net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome =
                level.getBiome(new net.minecraft.core.BlockPos(x, 64, z));
        if (biome.is(new net.minecraft.resources.ResourceLocation("goldworks", "spirit_land"))) {
            result = Math.min(300, Math.max(60, result));
        }
        return result;
    }

    // ===== 每秒维护入口 =====
    @Mod.EventBusSubscriber(modid = "goldworks", bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class Ticker {
        @SubscribeEvent
        public static void onLevelTick(TickEvent.LevelTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Level level = event.level;
            if (level.isClientSide) return;
            if (level.getGameTime() % 20 != 0) return;
            SpiritAmbientState state = get(level);
            if (state != null) state.tickSecond(level);
        }
    }

    // ===== 存盘 =====
    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag root = new CompoundTag();
        for (Map.Entry<Long, float[]> e : cells.entrySet()) {
            CompoundTag c = new CompoundTag();
            c.putFloat("Drain", e.getValue()[0]);
            c.putFloat("Boost", e.getValue()[1]);
            root.put(Long.toString(e.getKey()), c);
        }
        tag.put("Cells", root);
        return tag;
    }

    public static SpiritAmbientState load(CompoundTag tag) {
        SpiritAmbientState s = new SpiritAmbientState();
        CompoundTag root = tag.getCompound("Cells");
        for (String key : root.getAllKeys()) {
            try {
                long k = Long.parseLong(key);
                CompoundTag c = root.getCompound(key);
                s.cells.put(k, new float[]{c.getFloat("Drain"), c.getFloat("Boost")});
            } catch (NumberFormatException ignored) {
            }
        }
        return s;
    }
}
