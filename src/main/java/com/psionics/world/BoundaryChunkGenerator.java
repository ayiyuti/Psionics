package com.psionics.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * 交界维度生成器：沿 X 正负半轴铺一条 3 格宽的交界框架长廊（顶面 y=64），
 * 长廊两侧无限生成真实地形：z >= 0 生灵之地（灵尘地表），z < 0 血灵之森（灰烬地表）。
 * 靠近长廊的地形压平到 y=63，让长廊贴在地表上；传送门固定在 x=0, z=0 的长廊顶面。
 */
public class BoundaryChunkGenerator extends ChunkGenerator {

    public static final Codec<BoundaryChunkGenerator> CODEC = RecordCodecBuilder.create(
            inst -> inst.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource))
                    .apply(inst, BoundaryChunkGenerator::new));

    /** 长廊顶面高度 */
    public static final int CORRIDOR_Y = 64;

    /** 大起伏噪声频率 */
    private static final double HILL_SCALE = 0.012;
    /** 小细节噪声频率 */
    private static final double DETAIL_SCALE = 0.05;
    /** 大起伏幅度 */
    private static final double HILL_AMP = 10.0;
    /** 小细节幅度 */
    private static final double DETAIL_AMP = 3.0;
    /** 长廊两侧压平半宽：|z| <= FLAT_HALF_W 地表固定为 y=63 */
    private static final int FLAT_HALF_W = 4;
    /** 从 FLAT_HALF_W 到 BLEND_END 逐渐过渡到自然地形 */
    private static final int BLEND_END = 16;

    private final Block corridorBlock;
    private final NormalNoise terrainNoise;

    public BoundaryChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource);
        this.corridorBlock = com.psionics.GoldWorks.BOUNDARY_FRAME.get();
        this.terrainNoise = NormalNoise.create(new LegacyRandomSource(20261228L), 4);
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    /** 地表方块：两侧均为草方块 */
    private Block surfaceFor(int z) {
        return Blocks.GRASS_BLOCK;
    }

    /**
     * 地形最高实心方块 y 值（不含长廊）。
     * 靠近长廊压平到 y=63，向外平滑过渡到噪声地形。
     */
    private int groundHeight(int x, int z) {
        double hill = terrainNoise.getValue(x * HILL_SCALE, 0.0, z * HILL_SCALE);
        double detail = terrainNoise.getValue(x * DETAIL_SCALE + 137.19, 0.0, z * DETAIL_SCALE - 71.37);
        double natural = CORRIDOR_Y + hill * HILL_AMP + detail * DETAIL_AMP;
        double az = Math.abs(z);
        double blend;
        if (az <= FLAT_HALF_W) {
            blend = 0.0;
        } else if (az >= BLEND_END) {
            blend = 1.0;
        } else {
            blend = (az - FLAT_HALF_W) / (double) (BLEND_END - FLAT_HALF_W);
            blend = blend * blend * (3.0 - 2.0 * blend);
        }
        double h = 63.0 + (natural - 63.0) * blend;
        int ih = (int) Math.floor(h);
        if (ih < getMinY() + 8) {
            ih = getMinY() + 8;
        }
        if (ih > CORRIDOR_Y + 40) {
            ih = CORRIDOR_Y + 40;
        }
        return ih;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender,
                                                        RandomState random, StructureManager structureManager,
                                                        ChunkAccess chunk) {
        ChunkPos cpos = chunk.getPos();
        int minX = cpos.getMinBlockX();
        int minZ = cpos.getMinBlockZ();
        BlockState frame = corridorBlock.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        int minY = getMinY();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int wx = minX + x;
                int wz = minZ + z;
                int h = groundHeight(wx, wz);
                BlockState surface = surfaceFor(wz).defaultBlockState();
                for (int y = minY; y <= h; y++) {
                    BlockState st;
                    if (y == h) {
                        st = surface;
                    } else if (y >= h - 2) {
                        st = dirt;
                    } else {
                        st = stone;
                    }
                    chunk.setBlockState(new BlockPos(wx, y, wz), st, false);
                }
                if (wz >= -1 && wz <= 1) {
                    chunk.setBlockState(new BlockPos(wx, CORRIDOR_Y, wz), frame, false);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public CompletableFuture<ChunkAccess> createBiomes(Executor executor, RandomState random,
                                                       Blender blender, StructureManager structureManager,
                                                       ChunkAccess chunk) {
        // 按世界 Z 坐标分配群系：z >= 0 生灵之地，z < 0 血灵之森
        chunk.fillBiomesFromNoise(this.biomeSource, random.sampler());
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void addDebugScreenInfo(java.util.List<String> info, RandomState random, BlockPos pos) {
        // 无需调试信息
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        if (z >= -1 && z <= 1) {
            return CORRIDOR_Y + 1;
        }
        return groundHeight(x, z) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        BlockState[] states = new BlockState[getGenDepth()];
        java.util.Arrays.fill(states, Blocks.AIR.defaultBlockState());
        int minY = getMinY();
        int h = groundHeight(x, z);
        BlockState surface = surfaceFor(z).defaultBlockState();
        for (int y = minY; y <= h; y++) {
            BlockState st;
            if (y == h) {
                st = surface;
            } else if (y >= h - 2) {
                st = Blocks.DIRT.defaultBlockState();
            } else {
                st = Blocks.STONE.defaultBlockState();
            }
            states[y - minY] = st;
        }
        if (z >= -1 && z <= 1) {
            states[CORRIDOR_Y - minY] = corridorBlock.defaultBlockState();
        }
        return new NoiseColumn(minY, states);
    }

    @Override
    public int getGenDepth() {
        return 384;
    }

    @Override
    public int getSeaLevel() {
        return getMinY();
    }

    @Override
    public int getMinY() {
        return -64;
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager,
                             RandomState random, ChunkAccess chunk) {
        // 表面已在 fillFromNoise 中铺好
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
        // 不挖洞，保持长廊下方完整
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        // 交由群系自身配置决定（血灵之森的怪物在夜间自然生成）
    }
}
