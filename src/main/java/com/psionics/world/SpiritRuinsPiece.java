package com.psionics.world;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

/**
 * 灵能遗迹主体：程序化搭建的地表石造遗迹。
 * 11x11 灵纹石台基 + 残破墙体 + 四角灵纹柱 + 灵能灯，
 * 中央宝箱，驻守 2~3 只灵纹守卫。
 */
public class SpiritRuinsPiece extends StructurePiece {
    private static final int SIZE = 15;
    private static final int MAX_WALL = 5;

    public SpiritRuinsPiece(BlockPos origin) {
        super(GoldWorksStructures.SPIRIT_RUINS_PIECE, 0,
                new BoundingBox(origin.getX() - SIZE / 2, origin.getY(),
                        origin.getZ() - SIZE / 2,
                        origin.getX() + SIZE / 2, origin.getY() + MAX_WALL + 1,
                        origin.getZ() + SIZE / 2));
        // 显式置空朝向：postProcess 全部使用世界坐标直传；
        // 不能只删 setOrientation，否则 rotation/mirror 保持 null，placeBlock 里 rotate(null) 会崩
        this.setOrientation(null);
    }

    public SpiritRuinsPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(GoldWorksStructures.SPIRIT_RUINS_PIECE, tag);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        // 无额外数据
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos blockSize) {
        int baseY = this.boundingBox.minY();
        int minX = this.boundingBox.minX();
        int minZ = this.boundingBox.minZ();

        // ===== 台基：两层灵纹石打底，上层铺灵纹石砖 =====
        for (int dx = 0; dx < SIZE; dx++) {
            for (int dz = 0; dz < SIZE; dz++) {
                this.placeBlock(level, GoldWorks.SPIRIT_STONE.get().defaultBlockState(),
                        minX + dx, baseY - 1, minZ + dz, box);
                this.placeBlock(level, GoldWorks.SPIRIT_STONE_BRICKS.get().defaultBlockState(),
                        minX + dx, baseY, minZ + dz, box);
            }
        }

        // ===== 四角柱子：灵纹柱，高 5 =====
        int[][] corners = {{0, 0}, {SIZE - 1, 0}, {0, SIZE - 1}, {SIZE - 1, SIZE - 1}};
        for (int[] c : corners) {
            for (int h = 1; h <= 5; h++) {
                this.placeBlock(level, GoldWorks.SPIRIT_PILLAR.get().defaultBlockState(),
                        minX + c[0], baseY + h, minZ + c[1], box);
            }
        }

        // ===== 残破墙体：沿边缘高 2~4 随机，北面留门洞 =====
        for (int dx = 0; dx < SIZE; dx++) {
            for (int dz : new int[]{0, SIZE - 1}) {
                buildWallColumn(level, random, box, minX + dx, baseY, minZ + dz);
            }
        }
        for (int dz = 1; dz < SIZE - 1; dz++) {
            for (int dx : new int[]{0, SIZE - 1}) {
                buildWallColumn(level, random, box, minX + dx, baseY, minZ + dz);
            }
        }
        // 北面（z=0）中段留 2 宽 3 高门洞：中间两格不砌
        for (int dx = 1; dx < SIZE - 1; dx++) {
            if (dx == SIZE / 2 || dx == SIZE / 2 + 1) {
                continue;
            }
            buildWallColumn(level, random, box, minX + dx, baseY, minZ);
        }

        // ===== 墙内侧灵能灯：东、西两侧中点 =====
        this.placeBlock(level, GoldWorks.SPIRIT_LAMP.get().defaultBlockState(),
                minX + 1, baseY + 1, minZ + SIZE / 2, box);
        this.placeBlock(level, GoldWorks.SPIRIT_LAMP.get().defaultBlockState(),
                minX + SIZE - 2, baseY + 1, minZ + SIZE / 2, box);

        // ===== 中央宝箱：走原版 createChest，自动挂战利品表 =====
        this.createChest(level, box, random,
                SIZE / 2, baseY + 1, SIZE / 2,
                new ResourceLocation(GoldWorks.MODID, "chests/spirit_ruins"));

        // ===== 驻守灵纹守卫：2~3 只 =====
        int count = 2 + random.nextInt(2);
        for (int i = 0; i < count; i++) {
            int sx = minX + 2 + random.nextInt(SIZE - 4);
            int sz = minZ + 2 + random.nextInt(SIZE - 4);
            BlockPos spawnPos = new BlockPos(sx, baseY + 1, sz);
            if (!box.isInside(spawnPos)) {
                continue;
            }
            Monster guardian = GoldWorks.SPIRIT_GUARDIAN.get().create(level.getLevel());
            if (guardian != null) {
                guardian.moveTo(sx + 0.5D, baseY + 1, sz + 0.5D, random.nextFloat() * 360.0F, 0.0F);
                guardian.setPersistenceRequired();
                guardian.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos),
                        MobSpawnType.STRUCTURE, null, null);
                level.addFreshEntity(guardian);
            }
        }
    }

    /** 单列残墙：高 2~4 随机，灵纹石砖与凿制灵纹石混合。 */
    private void buildWallColumn(WorldGenLevel level, RandomSource random, BoundingBox box,
                                 int x, int baseY, int z) {
        int height = 2 + random.nextInt(3);
        for (int h = 1; h <= height; h++) {
            BlockState state = random.nextInt(4) == 0
                    ? GoldWorks.CHISELED_SPIRIT_STONE.get().defaultBlockState()
                    : GoldWorks.SPIRIT_STONE_BRICKS.get().defaultBlockState();
            this.placeBlock(level, state, x, baseY + h, z, box);
        }
    }
}
