package com.psionics.world;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

import java.util.Map;

/**
 * 灵能遗迹结构注册：改用 RegisterEvent 手动注册，
 * 绕开 DeferredRegister/RegistryObject 在部分启动器（FCL/Forge 47.4.32）
 * 下 worldgen 注册表校验导致的启动崩溃。
 */
@Mod.EventBusSubscriber(modid = com.psionics.GoldWorks.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GoldWorksStructures {
    public static StructureType<com.psionics.world.SpiritRuinsStructure> SPIRIT_RUINS_TYPE;
    public static Structure SPIRIT_RUINS;
    public static StructurePieceType SPIRIT_RUINS_PIECE;
    public static StructureType<com.psionics.world.DungeonShaftStructure> DUNGEON_SHAFT_TYPE;
    public static Structure DUNGEON_SHAFT;
    public static StructurePieceType DUNGEON_SHAFT_PIECE;

    private static final String MODID = com.psionics.GoldWorks.MODID;

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.STRUCTURE_TYPE)) {
            SPIRIT_RUINS_TYPE = () -> com.psionics.world.SpiritRuinsStructure.CODEC;
            event.register(Registries.STRUCTURE_TYPE, new ResourceLocation(MODID, "spirit_ruins"), () -> SPIRIT_RUINS_TYPE);
            DUNGEON_SHAFT_TYPE = () -> com.psionics.world.DungeonShaftStructure.CODEC;
            event.register(Registries.STRUCTURE_TYPE, new ResourceLocation(MODID, "dungeon_shaft"), () -> DUNGEON_SHAFT_TYPE);
        } else if (event.getRegistryKey().equals(Registries.STRUCTURE)) {
            SPIRIT_RUINS = new com.psionics.world.SpiritRuinsStructure(
                    new Structure.StructureSettings(net.minecraft.core.HolderSet.direct(), Map.of(),
                            GenerationStep.Decoration.SURFACE_STRUCTURES, TerrainAdjustment.NONE));
            event.register(Registries.STRUCTURE, new ResourceLocation(MODID, "spirit_ruins"), () -> SPIRIT_RUINS);
            DUNGEON_SHAFT = new com.psionics.world.DungeonShaftStructure(
                    new Structure.StructureSettings(net.minecraft.core.HolderSet.direct(), Map.of(),
                            GenerationStep.Decoration.SURFACE_STRUCTURES, TerrainAdjustment.NONE));
            event.register(Registries.STRUCTURE, new ResourceLocation(MODID, "dungeon_shaft"), () -> DUNGEON_SHAFT);
        } else if (event.getRegistryKey().equals(Registries.STRUCTURE_PIECE)) {
            SPIRIT_RUINS_PIECE = (StructurePieceType) com.psionics.world.SpiritRuinsPiece::new;
            event.register(Registries.STRUCTURE_PIECE, new ResourceLocation(MODID, "spirit_ruins_piece"), () -> SPIRIT_RUINS_PIECE);
            DUNGEON_SHAFT_PIECE = (StructurePieceType) com.psionics.world.DungeonShaftPiece::new;
            event.register(Registries.STRUCTURE_PIECE, new ResourceLocation(MODID, "dungeon_shaft_piece"), () -> DUNGEON_SHAFT_PIECE);
        }
    }
}
