package com.psionics.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * 地下城维度生成器：整片实心岩层里凿出无限延伸的大型地下城。
 * 世界按 64x64 的单元划分，分上下两个横移区域：
 * 上层区域大厅地面 y=32（空间 33..44），下层区域（Z+ 平移 4 千格）大厅地面 y=8（空间 9..20），
 * 每根区块柱只属于一个区域，走到传送阵才加载另一层。
 * 上下层的布局各自独立随机（88% 有厅、78% 连通），下层材质换成深板岩系，更深更暗。
 * 相邻单元之间用 5 格宽的走廊连接；少数单元没有大厅，少数走廊断开，
 * 形成有岔路、有死路的迷宫网络。
 * 大厅分 6 种主题（经典/图书馆/储藏/喷泉/废墟/营地）；
 * 机关贴墙对称布局：宝箱居中、祭坛北墙、传送阵南墙（带背板和灯）。
 * 约 30% 的上层单元有免费传送阵，下层每个大厅都有回程传送阵。
 * 单元 (0,0) 固定为入口大厅（经典厅），中央放着地城之门（回程用）。
 * 全维度无天然光照，怪物按群系配置生成。
 */
public class DungeonChunkGenerator extends ChunkGenerator {

    public static final Codec<DungeonChunkGenerator> CODEC = RecordCodecBuilder.create(
            inst -> inst.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource))
                    .apply(inst, DungeonChunkGenerator::new));

    /** 单元边长 */
    public static final int CELL = 64;
    /** 上层大厅地面高度（地面方块所在 y，空间从 33 开始） */
    public static final int FLOOR_Y = 32;
    /** 上层大厅天花板高度 */
    public static final int CEIL_Y = 45;
    /** 下层大厅地面高度 */
    public static final int FLOOR_Y_L1 = 8;
    /** 下层大厅天花板高度 */
    public static final int CEIL_Y_L1 = 21;
    /** 大厅半宽（含墙）：中心 ±16 */
    public static final int HALL_HALF = 16;
    /** 走廊半宽：中心线 ±2 */
    public static final int CORR_HALF = 2;
    /** 上层走廊高度顶 */
    public static final int CORR_TOP = 37;
    /** 下层走廊高度顶 */
    public static final int CORR_TOP_L1 = 13;
    /** 下层区域整体向 Z+ 平移的格数：上下层不再同柱叠层，走到传送阵才加载那一带 */
    public static final int LOWER_REGION_Z = 4096;
    /** 下层区域在 cell 坐标上的偏移（4096 / 64） */
    public static final int LOWER_CELL_SHIFT = LOWER_REGION_Z / CELL;

    // ===== 大厅主题 =====
    /** 经典厅：四柱 + 金砖拼花（约 30%） */
    private static final int THEME_CLASSIC = 0;
    /** 图书馆：书架带 + 蛛网 + 雕纹地面（约 18%） */
    private static final int THEME_LIBRARY = 1;
    /** 储藏厅：中央木桶堆 + 木板堆（约 18%） */
    private static final int THEME_STORAGE = 2;
    /** 喷泉厅：中央水池（约 12%） */
    private static final int THEME_FOUNTAIN = 3;
    /** 废墟厅：地面破损 + 圆石墙残块 + 蛛网（约 12%） */
    private static final int THEME_RUIN = 4;
    /** 营地厅：中央营火 + 围坐原木（约 10%） */
    private static final int THEME_CAMP = 5;

    public DungeonChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    /** 单元确定性随机数：同一单元每次生成结果一致，跨区块无缝（固定种子，布局稳定） */
    private static final long LAYOUT_SEED = 20261228L;

    private static RandomSource cellRandom(int cx, int cz) {
        return RandomSource.create(LAYOUT_SEED * 341873128712L + (long) cx * 132897987541L + (long) cz * 25214903917L);
    }

    /** 带层号偏移的单元随机数：上下层用不同序列，互不干扰 */
    private static RandomSource cellRandom(int cx, int cz, int lvl) {
        return RandomSource.create(cellRandom(cx, cz).nextLong() + lvl * 0x9E3779B97F4A7C15L);
    }

    /** 该单元上层是否有大厅（约 88% 有） */
    private static boolean cellHasHall(int cx, int cz) {
        if (cx == 0 && cz == 0) {
            return true; // 入口大厅永远存在
        }
        return cellRandom(cx, cz).nextInt(100) < 88;
    }

    /** 该单元下层是否有大厅（约 88% 有，独立 roll） */
    private static boolean cellHasHallL1(int cx, int cz) {
        return cellRandom(cx, cz, 1).nextInt(100) < 88;
    }

    /** 该单元到东边单元的上层走廊是否存在（约 78% 连通） */
    private static boolean corridorEast(int cx, int cz) {
        if (cx == 0 && cz == 0) {
            return true; // 入口大厅至少保证一条路
        }
        return cellRandom(cx, cz).nextInt(100) < 78;
    }

    /** 该单元到南边单元的上层走廊是否存在（约 78% 连通） */
    private static boolean corridorSouth(int cx, int cz) {
        return cellRandom(cx, cz).nextInt(100) < 78;
    }

    /** 该单元到东边单元的下层走廊是否存在（约 78% 连通，独立 roll） */
    private static boolean corridorEastL1(int cx, int cz) {
        return cellRandom(cx, cz, 1).nextInt(100) < 78;
    }

    /** 该单元到南边单元的下层走廊是否存在（约 78% 连通，独立 roll） */
    private static boolean corridorSouthL1(int cx, int cz) {
        return cellRandom(cx, cz, 2).nextInt(100) < 78;
    }

    /** 该单元是否有免费传送阵（约 30%，上下层互访的免费入口）；入口单元不放 */
    private static boolean cellHasShaft(int cx, int cz) {
        if (cx == 0 && cz == 0) {
            return false;
        }
        return cellRandom(cx, cz, 3).nextInt(100) < 30;
    }

    /** 主题判定：独立随机序列，与大厅/走廊/机关判定互不干扰 */
    private static RandomSource themeRandom(int cx, int cz, int lvl) {
        return RandomSource.create(LAYOUT_SEED * 1299709L + (long) cx * 715827883L
                + (long) cz * 998244353L + lvl * 614231L);
    }

    /** 大厅主题：入口大厅固定经典厅，其余按权重随机 */
    private static int hallTheme(int cx, int czCell, int lvl) {
        if (lvl == 0 && cx == 0 && czCell == 0) {
            return THEME_CLASSIC;
        }
        int roll = themeRandom(cx, czCell, lvl).nextInt(100);
        if (roll < 30) {
            return THEME_CLASSIC;
        } else if (roll < 48) {
            return THEME_LIBRARY;
        } else if (roll < 66) {
            return THEME_STORAGE;
        } else if (roll < 78) {
            return THEME_FOUNTAIN;
        } else if (roll < 90) {
            return THEME_RUIN;
        }
        return THEME_CAMP;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender,
                                                        RandomState random, StructureManager structureManager,
                                                        ChunkAccess chunk) {
        ChunkPos cpos = chunk.getPos();
        int minX = cpos.getMinBlockX();
        int minZ = cpos.getMinBlockZ();

        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        int minY = getMinY();
        int topY = CEIL_Y + 1; // 只填到上层天花板高度，上方保持空气，减少一半以上的方块写入

        // ===== 1. 实心岩层 =====
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = minY; y < topY; y++) {
                    chunk.setBlockState(new BlockPos(minX + x, y, minZ + z), stone, false);
                }
            }
        }

        // ===== 2. 凿出大厅与走廊（每根区块柱只属于一层：上层区域或下层横移区域） =====
        boolean lowerRegion = cpos.getMinBlockZ() >= LOWER_REGION_Z;
        int lvl = lowerRegion ? 1 : 0;
        int zShift = lowerRegion ? LOWER_CELL_SHIFT : 0;
        int minCx = (minX - CELL + HALL_HALF + 1) >> 6; // floorDiv
        int maxCx = (minX + 15 + HALL_HALF) >> 6;
        int minCz = ((minZ - CELL + HALL_HALF + 1) >> 6) - zShift;
        int maxCz = ((minZ + 15 + HALL_HALF) >> 6) - zShift;
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                if (lvl == 0) {
                    // 上层区域
                    if (cellHasHall(cx, cz)) {
                        carveHall(chunk, cx, cz, minX, minZ, 0);
                    }
                    if (corridorEast(cx, cz) && cellHasHall(cx + 1, cz)) {
                        carveCorridorX(chunk, cx, cz, minX, minZ, 0);
                    }
                    if (corridorSouth(cx, cz) && cellHasHall(cx, cz + 1)) {
                        carveCorridorZ(chunk, cx, cz, minX, minZ, 0);
                    }
                } else {
                    // 下层横移区域（独立布局）
                    if (cellHasHallL1(cx, cz)) {
                        carveHall(chunk, cx, cz, minX, minZ, 1);
                    }
                    if (corridorEastL1(cx, cz) && cellHasHallL1(cx + 1, cz)) {
                        carveCorridorX(chunk, cx, cz, minX, minZ, 1);
                    }
                    if (corridorSouthL1(cx, cz) && cellHasHallL1(cx, cz + 1)) {
                        carveCorridorZ(chunk, cx, cz, minX, minZ, 1);
                    }
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    /** 判断世界坐标是否落在本区块内 */
    private static boolean inChunk(int x, int z, int minX, int minZ) {
        return x >= minX && x < minX + 16 && z >= minZ && z < minZ + 16;
    }

    private static void setAir(ChunkAccess chunk, int x, int y, int z, int minX, int minZ) {
        if (inChunk(x, z, minX, minZ)) {
            chunk.setBlockState(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), false);
        }
    }

    /** 按层号取大厅地面/天花板高度 */
    private static int floorY(int lvl) {
        return lvl == 0 ? FLOOR_Y : FLOOR_Y_L1;
    }

    private static int ceilY(int lvl) {
        return lvl == 0 ? CEIL_Y : CEIL_Y_L1;
    }

    private static int corrTop(int lvl) {
        return lvl == 0 ? CORR_TOP : CORR_TOP_L1;
    }

    /** 大厅地面：废墟厅破损翻倍（40%），图书馆撒雕纹砖，其余按层系正常破损 */
    private static BlockState hallFloor(int lvl, RandomSource rand, int theme) {
        int roll = rand.nextInt(100);
        int brokenPct = theme == THEME_RUIN ? 40 : 16;
        if (roll < brokenPct) {
            return lvl == 0
                    ? (roll % 2 == 0 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                            : Blocks.MOSSY_STONE_BRICKS.defaultBlockState())
                    : (roll % 2 == 0 ? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState()
                            : Blocks.COBBLED_DEEPSLATE.defaultBlockState());
        }
        if (theme == THEME_LIBRARY && roll < brokenPct + 25) {
            return lvl == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                    : Blocks.CHISELED_DEEPSLATE.defaultBlockState();
        }
        return lvl == 0 ? Blocks.STONE_BRICKS.defaultBlockState()
                : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    }

    /** 凿大厅：33x33，地面铺砖（按主题变化），四根承重柱，中央按主题布置 */
    private void carveHall(ChunkAccess chunk, int cx, int czCell, int minX, int minZ, int lvl) {
        int fY = floorY(lvl);
        int cY = ceilY(lvl);
        int centerX = cx * CELL;
        int centerZ = (czCell + (lvl == 1 ? LOWER_CELL_SHIFT : 0)) * CELL;
        RandomSource rand = cellRandom(cx, czCell, lvl == 0 ? 4 : 5);
        int theme = hallTheme(cx, czCell, lvl);

        for (int dx = -HALL_HALF; dx <= HALL_HALF; dx++) {
            for (int dz = -HALL_HALF; dz <= HALL_HALF; dz++) {
                int x = centerX + dx;
                int z = centerZ + dz;
                if (!inChunk(x, z, minX, minZ)) {
                    continue;
                }
                // 空间
                for (int y = fY + 1; y <= cY; y++) {
                    chunk.setBlockState(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), false);
                }
                chunk.setBlockState(new BlockPos(x, fY, z), hallFloor(lvl, rand, theme), false);
            }
        }

        // 四根 2x2 承重柱（±10, ±10），从地面到天花板
        BlockState pillarMain = lvl == 0 ? Blocks.STONE_BRICKS.defaultBlockState()
                : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState pillarEnd = lvl == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                : Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        int[][] pillars = {{-10, -10}, {10, -10}, {-10, 10}, {10, 10}};
        for (int[] p : pillars) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    int x = centerX + p[0] + dx;
                    int z = centerZ + p[1] + dz;
                    if (!inChunk(x, z, minX, minZ)) {
                        continue;
                    }
                    for (int y = fY + 1; y <= cY; y++) {
                        chunk.setBlockState(new BlockPos(x, y, z),
                                (y == fY + 1 || y == cY) ? pillarEnd : pillarMain, false);
                    }
                }
            }
        }

        // 中央主题装饰（避开四角柱与南北机关带，只布置 |dx|<=8 且 |dz|<=8 的中央区）
        decorateHall(chunk, cx, czCell, minX, minZ, lvl, centerX, centerZ, fY, theme);
        if (lvl == 0 && cx == 0 && czCell == 0 && inChunk(centerX, centerZ, minX, minZ)) {
            chunk.setBlockState(new BlockPos(centerX, FLOOR_Y + 1, centerZ),
                    com.psionics.GoldWorks.DUNGEON_GATE.get().defaultBlockState(), false);
        }
    }

    /** 区块内放置（生成阶段） */
    private static void place(ChunkAccess chunk, int x, int y, int z, int minX, int minZ, BlockState state) {
        if (inChunk(x, z, minX, minZ)) {
            chunk.setBlockState(new BlockPos(x, y, z), state, false);
        }
    }

    /** 大厅中央主题装饰 */
    private void decorateHall(ChunkAccess chunk, int cx, int czCell, int minX, int minZ,
                              int lvl, int centerX, int centerZ, int fY, int theme) {
        RandomSource tr = themeRandom(cx, czCell, lvl);
        switch (theme) {
            case THEME_LIBRARY -> {
                // 两条书架带（dz=-2 / +2，dx=-3..3）+ 散落蛛网
                BlockState shelf = Blocks.BOOKSHELF.defaultBlockState();
                for (int dx = -3; dx <= 3; dx++) {
                    place(chunk, centerX + dx, fY + 1, centerZ - 2, minX, minZ, shelf);
                    place(chunk, centerX + dx, fY + 1, centerZ + 2, minX, minZ, shelf);
                }
                int webs = 2 + tr.nextInt(2);
                for (int i = 0; i < webs; i++) {
                    place(chunk, centerX + tr.nextInt(9) - 4, fY + 1, centerZ + tr.nextInt(9) - 4,
                            minX, minZ, Blocks.COBWEB.defaultBlockState());
                }
            }
            case THEME_STORAGE -> {
                // 中央 3x3 木桶 + 2-3 组橡木木板堆
                BlockState barrel = Blocks.BARREL.defaultBlockState();
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        place(chunk, centerX + dx, fY + 1, centerZ + dz, minX, minZ, barrel);
                    }
                }
                int piles = 2 + tr.nextInt(2);
                for (int i = 0; i < piles; i++) {
                    int px = centerX + tr.nextInt(13) - 6;
                    int pz = centerZ + tr.nextInt(13) - 6;
                    boolean alongX = tr.nextBoolean();
                    for (int k = 0; k < 2; k++) {
                        place(chunk, px + (alongX ? k : 0), fY + 1, pz + (alongX ? 0 : k),
                                minX, minZ, Blocks.OAK_PLANKS.defaultBlockState());
                    }
                }
            }
            case THEME_FOUNTAIN -> {
                // 中央水池：中央有宝箱/刷怪笼时改 5x5 环形不带中心水
                boolean centerMech = lvl == 0
                        ? chestRandom(cx, czCell).nextInt(100) < 30
                        : spawnerRandom(cx, czCell).nextInt(100) < 20
                                || deepChestRandom(cx, czCell).nextInt(100) < 50;
                BlockState border = lvl == 0 ? Blocks.STONE_BRICKS.defaultBlockState()
                        : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                int r = centerMech ? 1 : 0; // 有机关：5x5 环形（边框 md=2 + 水 md=1，中心留空）；无机关：3x3（边框 md=1 + 中心水）
                for (int dx = -r - 1; dx <= r + 1; dx++) {
                    for (int dz = -r - 1; dz <= r + 1; dz++) {
                        int md = Math.max(Math.abs(dx), Math.abs(dz));
                        if (md == r + 1) {
                            place(chunk, centerX + dx, fY + 1, centerZ + dz, minX, minZ, border);
                        } else if (md >= 1 && md <= r) {
                            place(chunk, centerX + dx, fY + 1, centerZ + dz, minX, minZ,
                                    Blocks.WATER.defaultBlockState());
                        }
                        // md == 0：中心留空（无机关时是水池中心水源位，留作地板/机关）
                    }
                }
                if (!centerMech) {
                    place(chunk, centerX, fY + 1, centerZ, minX, minZ, Blocks.WATER.defaultBlockState());
                }
            }
            case THEME_RUIN -> {
                // 2-3 堆圆石墙残块 + 较多蛛网
                int piles = 2 + tr.nextInt(2);
                for (int i = 0; i < piles; i++) {
                    int px = centerX + tr.nextInt(11) - 5;
                    int pz = centerZ + tr.nextInt(11) - 5;
                    int h = 1 + tr.nextInt(2);
                    for (int k = 0; k < h; k++) {
                        place(chunk, px, fY + 1 + k, pz, minX, minZ,
                                Blocks.COBBLESTONE_WALL.defaultBlockState());
                    }
                }
                int webs = 4 + tr.nextInt(2);
                for (int i = 0; i < webs; i++) {
                    place(chunk, centerX + tr.nextInt(9) - 4, fY + 1, centerZ + tr.nextInt(9) - 4,
                            minX, minZ, Blocks.COBWEB.defaultBlockState());
                }
            }
            case THEME_CAMP -> {
                // 中央营火 + 围坐原木
                place(chunk, centerX, fY + 1, centerZ, minX, minZ, Blocks.CAMPFIRE.defaultBlockState());
                int logs = 4 + tr.nextInt(2);
                for (int i = 0; i < logs; i++) {
                    double ang = Math.PI * 2 * i / logs + tr.nextDouble() * 0.4;
                    int lx = centerX + (int) Math.round(Math.cos(ang) * 3);
                    int lz = centerZ + (int) Math.round(Math.sin(ang) * 3);
                    place(chunk, lx, fY + 1, lz, minX, minZ, Blocks.OAK_LOG.defaultBlockState());
                }
            }
            default -> {
                // 经典厅：金砖拼花 3x3
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        place(chunk, centerX + dx, fY, centerZ + dz, minX, minZ,
                                Blocks.GOLD_BLOCK.defaultBlockState());
                    }
                }
            }
        }
    }

    /** 东西向走廊：从本单元大厅东缘到下一单元大厅西缘 */
    private void carveCorridorX(ChunkAccess chunk, int cx, int czCell, int minX, int minZ, int lvl) {
        int fY = floorY(lvl);
        int cT = corrTop(lvl);
        int x0 = cx * CELL + HALL_HALF;      // 大厅墙外第一格
        int x1 = (cx + 1) * CELL - HALL_HALF; // 下一大厅墙外第一格
        int zc = (czCell + (lvl == 1 ? LOWER_CELL_SHIFT : 0)) * CELL;
        RandomSource deco = RandomSource.create(LAYOUT_SEED * 7919L + (long) cx * 31337L + (long) czCell * 10007L + lvl * 31L);
        BlockState floor = lvl == 0 ? Blocks.STONE_BRICKS.defaultBlockState()
                : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        for (int x = x0; x <= x1; x++) {
            for (int dz = -CORR_HALF; dz <= CORR_HALF; dz++) {
                int z = zc + dz;
                if (!inChunk(x, z, minX, minZ)) {
                    continue;
                }
                for (int y = fY + 1; y <= cT; y++) {
                    chunk.setBlockState(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), false);
                }
                chunk.setBlockState(new BlockPos(x, fY, z), floor, false);
                if (deco.nextInt(12) == 0) {
                    chunk.setBlockState(new BlockPos(x, cT, z),
                            Blocks.COBWEB.defaultBlockState(), false);
                }
            }
        }
    }

    /** 南北向走廊 */
    private void carveCorridorZ(ChunkAccess chunk, int cx, int czCell, int minX, int minZ, int lvl) {
        int fY = floorY(lvl);
        int cT = corrTop(lvl);
        int z0 = (czCell + (lvl == 1 ? LOWER_CELL_SHIFT : 0)) * CELL + HALL_HALF;
        int z1 = (czCell + (lvl == 1 ? LOWER_CELL_SHIFT : 0) + 1) * CELL - HALL_HALF;
        int xc = cx * CELL;
        RandomSource deco = RandomSource.create(LAYOUT_SEED * 7919L + (long) cx * 10007L + (long) czCell * 31337L + lvl * 31L);
        BlockState floor = lvl == 0 ? Blocks.STONE_BRICKS.defaultBlockState()
                : Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        for (int z = z0; z <= z1; z++) {
            for (int dx = -CORR_HALF; dx <= CORR_HALF; dx++) {
                int x = xc + dx;
                if (!inChunk(x, z, minX, minZ)) {
                    continue;
                }
                for (int y = fY + 1; y <= cT; y++) {
                    chunk.setBlockState(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), false);
                }
                chunk.setBlockState(new BlockPos(x, fY, z), floor, false);
                if (deco.nextInt(12) == 0) {
                    chunk.setBlockState(new BlockPos(x, cT, z),
                            Blocks.COBWEB.defaultBlockState(), false);
                }
            }
        }
    }

    @Override
    public CompletableFuture<ChunkAccess> createBiomes(Executor executor, RandomState random,
                                                       Blender blender, StructureManager structureManager,
                                                       ChunkAccess chunk) {
        chunk.fillBiomesFromNoise(this.biomeSource, random.sampler());
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void addDebugScreenInfo(java.util.List<String> info, RandomState random, BlockPos pos) {
        // 无需调试信息
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        return CEIL_Y + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] states = new BlockState[getGenDepth()];
        java.util.Arrays.fill(states, Blocks.AIR.defaultBlockState());
        int minY = getMinY();
        for (int y = minY; y <= CEIL_Y; y++) {
            states[y - minY] = Blocks.STONE.defaultBlockState();
        }
        return new NoiseColumn(minY, states);
    }

    @Override
    public int getGenDepth() {
        return 128;
    }

    @Override
    public int getSeaLevel() {
        return getMinY();
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager,
                             RandomState random, ChunkAccess chunk) {
        // 表面已在 fillFromNoise 中铺好；这里给大厅中央补上宝箱、祭坛、传送阵与刷怪笼
        ChunkPos cpos = chunk.getPos();
        int minX = cpos.getMinBlockX();
        int minZ = cpos.getMinBlockZ();
        boolean lowerRegion = cpos.getMinBlockZ() >= LOWER_REGION_Z;
        int lvl = lowerRegion ? 1 : 0;
        int zShift = lowerRegion ? LOWER_CELL_SHIFT : 0;
        int minCx = (minX - CELL + HALL_HALF + 1) >> 6;
        int maxCx = (minX + 15 + HALL_HALF) >> 6;
        int minCz = ((minZ - CELL + HALL_HALF + 1) >> 6) - zShift;
        int maxCz = ((minZ + 15 + HALL_HALF) >> 6) - zShift;
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                int worldCz = (cz + zShift) * CELL;
                if (lvl == 0) {
                    // ===== 上层区域：中央宝箱，北墙祭坛，南墙传送阵 =====
                    boolean entry = cx == 0 && cz == 0;
                    int centerX = cx * CELL;
                    int fY = FLOOR_Y + 1;
                    if (cellHasHall(cx, cz) && !entry) {
                        // 中央宝箱（30%）
                        if (chestRandom(cx, cz).nextInt(100) < 30) {
                            BlockPos pos = new BlockPos(centerX, fY, worldCz);
                            if (inChunk(pos.getX(), pos.getZ(), minX, minZ)) {
                                placeChest(region, pos, new net.minecraft.resources.ResourceLocation(
                                        "goldworks", "chests/dungeon_hall"));
                            }
                        }
                        // 北墙正中祭坛（40%）：背板 + 双灯
                        if (altarRandom(cx, cz).nextInt(100) < 40) {
                            placeWallMechanism(region, new BlockPos(centerX, fY, worldCz - 13),
                                    minX, minZ, lvl, false, false,
                                    com.psionics.GoldWorks.DUNGEON_ALTAR.get().defaultBlockState());
                        }
                    }
                    // 南墙正中传送阵（30%）：背板 + 双灵魂灯
                    if (cellHasHall(cx, cz) && cellHasShaft(cx, cz)) {
                        placeWallMechanism(region, new BlockPos(centerX, fY, worldCz + 13),
                                minX, minZ, lvl, true, true,
                                com.psionics.GoldWorks.DUNGEON_PAD.get().defaultBlockState());
                    }
                } else {
                    // ===== 下层横移区域：中央刷怪笼/豪华宝箱，南墙回程传送阵 =====
                    if (cellHasHallL1(cx, cz)) {
                        int centerX = cx * CELL;
                        int fY = FLOOR_Y_L1 + 1;
                        BlockPos pos = new BlockPos(centerX, fY, worldCz);
                        if (!inChunk(pos.getX(), pos.getZ(), minX, minZ)) {
                            continue;
                        }
                        if (spawnerRandom(cx, cz).nextInt(100) < 20) {
                            region.setBlock(pos, Blocks.SPAWNER.defaultBlockState(), 2);
                            if (region.getBlockEntity(pos)
                                    instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity spawner) {
                                spawner.getSpawner().setEntityId(spawnerRandom(cx, cz).nextBoolean()
                                                ? net.minecraft.world.entity.EntityType.ZOMBIE
                                                : net.minecraft.world.entity.EntityType.SKELETON,
                                        region.getLevel(), region.getRandom(), pos);
                            }
                        } else if (deepChestRandom(cx, cz).nextInt(100) < 50) {
                            placeChest(region, pos, new net.minecraft.resources.ResourceLocation(
                                    "goldworks", "chests/dungeon_deep"));
                        }
                        // 南墙正中回程传送阵：背板 + 双灵魂灯
                        placeWallMechanism(region, new BlockPos(centerX, fY, worldCz + 13),
                                minX, minZ, lvl, true, true,
                                com.psionics.GoldWorks.DUNGEON_PAD.get().defaultBlockState());
                    }
                }
            }
        }
    }

    /**
     * 贴墙对称机关：机关方块居中，背后 3 格宽雕纹砖背板，两侧各一盏灯。
     * 祭坛用普通灯笼（北墙），传送阵用灵魂灯笼（南墙，青色光呼应）。
     */
    private static void placeWallMechanism(WorldGenRegion region, BlockPos center, int minX, int minZ,
                                           int lvl, boolean southWall, boolean soulLantern, BlockState mech) {
        if (!inChunk(center.getX(), center.getZ(), minX, minZ)) {
            return;
        }
        int backZ = southWall ? center.getZ() + 1 : center.getZ() - 1;
        BlockState backplate = (lvl == 0
                ? Blocks.CHISELED_STONE_BRICKS : Blocks.CHISELED_DEEPSLATE).defaultBlockState();
        BlockState lamp = (soulLantern ? Blocks.SOUL_LANTERN : Blocks.LANTERN).defaultBlockState();
        for (int dx = -1; dx <= 1; dx++) {
            BlockPos bp = new BlockPos(center.getX() + dx, center.getY(), backZ);
            if (inChunk(bp.getX(), bp.getZ(), minX, minZ)) {
                region.setBlock(bp, backplate, 2);
            }
        }
        for (int dx : new int[]{-2, 2}) {
            BlockPos lp = new BlockPos(center.getX() + dx, center.getY(), backZ);
            if (inChunk(lp.getX(), lp.getZ(), minX, minZ)) {
                region.setBlock(lp, lamp, 2);
            }
        }
        region.setBlock(center, mech, 2);
    }

    /** 放置宝箱并挂战利品表：Lootr 等模组按 loot table 识别并接管容器 */
    private static void placeChest(WorldGenRegion region, BlockPos pos, net.minecraft.resources.ResourceLocation table) {
        region.setBlock(pos, Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING,
                        net.minecraft.core.Direction.SOUTH), 2);
        if (region.getBlockEntity(pos)
                instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity container) {
            container.setLootTable(region, region.getRandom(), pos, table);
        }
    }

    /** 宝箱判定：与大厅/走廊判定用不同随机序列，互不干扰 */
    private static RandomSource chestRandom(int cx, int cz) {
        return RandomSource.create(LAYOUT_SEED * 104729L + (long) cx * 678679677L + (long) cz * 777756755L);
    }

    /** 祭坛判定：独立随机序列 */
    private static RandomSource altarRandom(int cx, int cz) {
        return RandomSource.create(LAYOUT_SEED * 15485863L + (long) cx * 2862933555777941757L + (long) cz * 9007199254740881L);
    }

    /** 刷怪笼判定：独立随机序列 */
    private static RandomSource spawnerRandom(int cx, int cz) {
        return RandomSource.create(LAYOUT_SEED * 32452843L + (long) cx * 4759123141L + (long) cz * 2147483647L);
    }

    /** 下层豪华宝箱判定：独立随机序列 */
    private static RandomSource deepChestRandom(int cx, int cz) {
        return RandomSource.create(LAYOUT_SEED * 49979687L + (long) cx * 6364136223846793005L + (long) cz * 1442695040888963407L);
    }


    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
        // 不再挖洞，保持岩层完整
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        // 交由群系配置在运行时自然生成（地下城全黑，怪物高密度刷新）
    }
}
