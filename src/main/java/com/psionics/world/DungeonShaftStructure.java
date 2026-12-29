package com.psionics.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

import java.util.Optional;

/**
 * 地城竖井：主世界地表随机生成的地下城入口。
 * 一圈石砖围出的竖井，井壁有梯子直通井底密室，
 * 密室中央是地城之门，踩上去进入地下城维度。
 */
public class DungeonShaftStructure extends Structure {

    public static final Codec<DungeonShaftStructure> CODEC = simpleCodec(DungeonShaftStructure::new);

    public DungeonShaftStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return onTopOfChunkCenter(context, Heightmap.Types.WORLD_SURFACE_WG,
                builder -> generatePieces(builder, context));
    }

    private static void generatePieces(StructurePiecesBuilder builder, GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        int y = context.chunkGenerator().getFirstOccupiedHeight(x, z,
                Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
        builder.addPiece(new DungeonShaftPiece(new BlockPos(x, y, z)));
    }

    @Override
    public StructureType<?> type() {
        return GoldWorksStructures.DUNGEON_SHAFT_TYPE;
    }
}
