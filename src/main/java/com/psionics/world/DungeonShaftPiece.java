package com.psionics.world;

import com.psionics.GoldWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.util.RandomSource;

/**
 * 地城竖井主体：从地表往下凿的垂直通道。
 * 地表 7x7 石砖平台 + 3x3 井口，井壁 5x5 石砖圈直通 y=13；
 * 井底 7x7 密室（y=8..13），中央地城之门，井壁一侧梯子到底。
 * 井口四角火把照明，夜里远远能看到光。
 */
public class DungeonShaftPiece extends StructurePiece {

    public DungeonShaftPiece(BlockPos origin) {
        super(GoldWorksStructures.DUNGEON_SHAFT_PIECE, 0,
                new BoundingBox(origin.getX() - 3, 7, origin.getZ() - 3,
                        origin.getX() + 3, origin.getY() + 3, origin.getZ() + 3));
        // 同灵能遗迹：显式置空朝向，postProcess 全用世界坐标直传
        this.setOrientation(null);
    }

    public DungeonShaftPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(GoldWorksStructures.DUNGEON_SHAFT_PIECE, tag);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        // 无额外数据
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager manager,
                            net.minecraft.world.level.chunk.ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos blockSize) {
        int surfaceY = this.boundingBox.maxY() - 3; // 井口平台高度
        int cx = (this.boundingBox.minX() + this.boundingBox.maxX()) / 2;
        int cz = (this.boundingBox.minZ() + this.boundingBox.maxZ()) / 2;
        BlockState brick = Blocks.STONE_BRICKS.defaultBlockState();

        // ===== 井底密室：7x7，y=8..13 挖空，四周石砖墙，底面石砖 =====
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                for (int y = 8; y <= 13; y++) {
                    this.placeBlock(level, wall ? brick : Blocks.AIR.defaultBlockState(),
                            cx + dx, y, cz + dz, box);
                }
                this.placeBlock(level, brick, cx + dx, 7, cz + dz, box);
            }
        }
        // 密室顶：7x7 石砖，中间 3x3 留井口
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean opening = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                this.placeBlock(level, opening ? Blocks.AIR.defaultBlockState() : brick,
                        cx + dx, 14, cz + dz, box);
            }
        }

        // ===== 井筒：从 y=15 到地表，5x5 石砖圈，中间 3x3 挖空 =====
        for (int y = 15; y <= surfaceY; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean ring = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    this.placeBlock(level, ring ? brick : Blocks.AIR.defaultBlockState(),
                            cx + dx, y, cz + dz, box);
                }
            }
        }

        // ===== 地表平台：7x7 石砖，中间 3x3 井口敞开 =====
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean opening = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                this.placeBlock(level, opening ? Blocks.AIR.defaultBlockState() : brick,
                        cx + dx, surfaceY, cz + dz, box);
            }
        }
        // 井口四角火把：夜里远远可见
        this.placeBlock(level, Blocks.TORCH.defaultBlockState(), cx - 3, surfaceY + 1, cz - 3, box);
        this.placeBlock(level, Blocks.TORCH.defaultBlockState(), cx + 3, surfaceY + 1, cz - 3, box);
        this.placeBlock(level, Blocks.TORCH.defaultBlockState(), cx - 3, surfaceY + 1, cz + 3, box);
        this.placeBlock(level, Blocks.TORCH.defaultBlockState(), cx + 3, surfaceY + 1, cz + 3, box);

        // ===== 梯子：北壁内侧（z=cz-1）从井底密室一直爬到地表 =====
        BlockState ladder = Blocks.LADDER.defaultBlockState()
                .setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = 8; y < surfaceY; y++) {
            this.placeBlock(level, ladder, cx, y, cz - 1, box);
        }

        // ===== 地城之门：密室中央，踩上去进地下城 =====
        this.placeBlock(level, GoldWorks.DUNGEON_GATE.get().defaultBlockState(),
                cx, 8, cz, box);
    }
}
