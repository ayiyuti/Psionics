package com.psionics.spirit;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * 灵灾：周期性的灵能躁动事件。
 * 主世界每 2 个游戏日，在随机玩家周围 96~160 格处爆发一次，持续 12000 tick：
 * 期间定期在灵灾中心附近刷出灵系怪物，空气里飘灵气光点；
 * 灵能躁动让精魄复制阵的充能效率翻倍（见 EssenceCopierBlockEntity.chargePerHit）。
 */
@Mod.EventBusSubscriber(modid = "goldworks", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SpiritCalamity extends net.minecraft.world.level.saveddata.SavedData {

    private static final String DATA_NAME = "goldworks_spirit_calamity";
    /** 灵灾怪标记：带此标记的生物死后必掉灵灾精魄 */
    public static final String CALAMITY_TAG = "goldworks_calamity";
    /** 灵灾影响半径（方块） */
    private static final int RADIUS = 96;
    /** 灵灾间隔：2 个游戏日 */
    private static final long INTERVAL = 48000L;
    /** 灵灾持续：12000 tick */
    private static final long DURATION = 12000L;

    private long nextStart = -1;
    private boolean active = false;
    private int cx, cz;
    private long endTick = -1;

    public SpiritCalamity() {
    }

    public static SpiritCalamity get(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) return null;
        return serverLevel.getDataStorage().computeIfAbsent(
                SpiritCalamity::load, SpiritCalamity::new, DATA_NAME);
    }

    /** 指定位置是否处于灵灾影响范围（仅主世界有灵灾） */
    public static boolean isActive(ServerLevel level, BlockPos pos) {
        if (level.dimension() != Level.OVERWORLD) return false;
        SpiritCalamity c = get(level);
        if (c == null || !c.active) return false;
        return pos.distSqr(new BlockPos(c.cx, pos.getY(), c.cz)) <= (double) RADIUS * RADIUS;
    }

    public static void tick(ServerLevel level) {
        SpiritCalamity c = get(level);
        if (c == null) return;
        long now = level.getGameTime();
        if (c.nextStart < 0) c.nextStart = now + 12000L; // 首次：10 分钟后

        if (c.active) {
            if (now >= c.endTick) {
                c.active = false;
                c.nextStart = now + INTERVAL;
                broadcast(level, Component.translatable("msg.goldworks.calamity_end"));
                c.setDirty();
                return;
            }
            if (now % 600 == 0) {
                c.spawnCalamityMobs(level, now);
                c.ambientParticles(level);
            }
        } else if (now >= c.nextStart) {
            c.start(level, now);
        }
    }

    private void start(ServerLevel level, long now) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            nextStart = now + 1200L; // 没人在场，稍后再试
            setDirty();
            return;
        }
        ServerPlayer anchor = players.get(level.random.nextInt(players.size()));
        RandomSource rand = level.random;
        double angle = rand.nextDouble() * Math.PI * 2;
        double dist = 96 + rand.nextDouble() * 64;
        cx = (int) (anchor.getX() + Math.cos(angle) * dist);
        cz = (int) (anchor.getZ() + Math.sin(angle) * dist);
        endTick = now + DURATION;
        active = true;

        broadcast(level, Component.translatable("msg.goldworks.calamity_start"));
        // 中心一圈灵气光点
        for (int i = 0; i < 40; i++) {
            double a = rand.nextDouble() * Math.PI * 2;
            double r = rand.nextDouble() * RADIUS;
            level.sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                    cx + Math.cos(a) * r, 80 + rand.nextDouble() * 20, cz + Math.sin(a) * r,
                    1, 0.0, 0.0, 0.0, 0.0);
        }
        setDirty();
    }

    /** 灵灾期间刷灵系怪物：中心 64 格内、离所有玩家 24 格以外 */
    private void spawnCalamityMobs(ServerLevel level, long now) {
        RandomSource rand = level.random;
        int count = 1 + rand.nextInt(2);
        for (int i = 0; i < count; i++) {
            EntityType<?> type = switch (rand.nextInt(3)) {
                case 0 -> GoldWorks.SPIRIT_GUARDIAN.get();
                case 1 -> GoldWorks.SPIRIT_ARCHER.get();
                default -> GoldWorks.ANCIENT_TREE_SPIRIT.get();
            };
            for (int attempt = 0; attempt < 8; attempt++) {
                double a = rand.nextDouble() * Math.PI * 2;
                double r = rand.nextDouble() * 64;
                int x = (int) (cx + Math.cos(a) * r);
                int z = (int) (cz + Math.sin(a) * r);
                boolean tooClose = false;
                for (ServerPlayer p : level.players()) {
                    if (p.distanceToSqr(x, p.getY(), z) < 24 * 24) {
                        tooClose = true;
                        break;
                    }
                }
                if (tooClose) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                var spawnPos = new BlockPos(x, y, z);
                var mob = type.create(level);
                if (mob != null) {
                    mob.moveTo(x + 0.5, y, z + 0.5, rand.nextFloat() * 360.0F, 0.0F);
                    if (mob instanceof net.minecraft.world.entity.Mob m) {
                        m.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos),
                                MobSpawnType.EVENT, null, null);
                    }
                    // 灵灾标记：这种怪死后必掉灵灾精魄（见 SpiritEssenceDrops）
                    mob.getPersistentData().putBoolean(CALAMITY_TAG, true);
                    level.addFreshEntity(mob);
                    level.sendParticles(ParticleTypes.END_ROD,
                            x + 0.5, y + 1.0, z + 0.5, 8, 0.3, 0.5, 0.3, 0.02);
                }
                break;
            }
        }
    }

    /** 灵灾氛围：给区域内玩家周围飘灵气光点 */
    private void ambientParticles(ServerLevel level) {
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(cx, p.getY(), cz) > (double) RADIUS * RADIUS) continue;
            level.sendParticles(GoldWorks.SPIRIT_MOTE.get(),
                    p.getX(), p.getY() + 2, p.getZ(), 4, 6.0, 2.0, 6.0, 0.01);
        }
    }

    private static void broadcast(ServerLevel level, Component msg) {
        for (ServerPlayer p : level.players()) {
            p.sendSystemMessage(msg);
        }
    }

    // ===== 存盘 =====

    public CompoundTag save(CompoundTag tag) {
        tag.putLong("NextStart", nextStart);
        tag.putBoolean("Active", active);
        tag.putInt("Cx", cx);
        tag.putInt("Cz", cz);
        tag.putLong("EndTick", endTick);
        return tag;
    }

    public static SpiritCalamity load(CompoundTag tag) {
        SpiritCalamity c = new SpiritCalamity();
        c.nextStart = tag.contains("NextStart") ? tag.getLong("NextStart") : -1;
        c.active = tag.getBoolean("Active");
        c.cx = tag.getInt("Cx");
        c.cz = tag.getInt("Cz");
        c.endTick = tag.contains("EndTick") ? tag.getLong("EndTick") : -1;
        return c;
    }

    // ===== 每 100 tick 检查一次 =====

    @Mod.EventBusSubscriber(modid = "goldworks", bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class Ticker {
        @SubscribeEvent
        public static void onLevelTick(TickEvent.LevelTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            if (!(event.level instanceof ServerLevel serverLevel)) return;
            if (serverLevel.dimension() != Level.OVERWORLD) return;
            if (serverLevel.getGameTime() % 100 != 0) return;
            tick(serverLevel);
        }
    }
}
