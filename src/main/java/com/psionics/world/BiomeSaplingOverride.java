package com.psionics.world;

import com.psionics.GoldWorks;
import com.psionics.block.GoldTreeGrower;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.SaplingGrowTreeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 群系强制树种设定：
 * 生灵之地内种任何树苗，树苗本身立刻变成生灵树苗；血灵之森内同理变成血灵树苗。
 * 通过拦截方块放置事件实现，覆盖原版与模组树苗（含杜鹃）。
 * 另保留生长拦截兜底：个别漏网的树苗（如更新前已种下的）生长时仍会被强制成本地树。
 */
@Mod.EventBusSubscriber(modid = GoldWorks.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BiomeSaplingOverride {

    private static final ResourceLocation SPIRIT_LAND =
            new ResourceLocation(GoldWorks.MODID, "spirit_land");
    private static final ResourceLocation BLOOD_FOREST =
            new ResourceLocation(GoldWorks.MODID, "blood_spirit_forest");

    /** 放置瞬间：树苗在两个群系内强制变成本地树苗 */
    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() == null || event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Block block = event.getPlacedBlock().getBlock();
        boolean isSapling = block instanceof SaplingBlock
                || block == Blocks.AZALEA || block == Blocks.FLOWERING_AZALEA;
        if (!isSapling) return;

        BlockPos pos = event.getPos();
        if (level.getBiome(pos).is(SPIRIT_LAND)) {
            level.setBlock(pos, GoldWorks.SPIRIT_SAPLING.get().defaultBlockState(), 3);
        } else if (level.getBiome(pos).is(BLOOD_FOREST)) {
            level.setBlock(pos, GoldWorks.BLOOD_SAPLING.get().defaultBlockState(), 3);
        }
    }

    /** 兜底：漏网的树苗生长时强制成本地树；装了动态树时优先长成动态树（带树枝分叉） */
    @SubscribeEvent
    public static void onSaplingGrow(SaplingGrowTreeEvent event) {
        if (event.getLevel().isClientSide()) return;
        ServerLevel level = (ServerLevel) event.getLevel();
        BlockPos pos = event.getPos();
        Block block = level.getBlockState(pos).getBlock();

        // 目标树种：两个群系内强制本地树种；群系外本模组树苗也转对应动态树
        String species;
        if (level.getBiome(pos).is(SPIRIT_LAND)) {
            species = "goldworks:spirit";
        } else if (level.getBiome(pos).is(BLOOD_FOREST)) {
            species = "goldworks:blood";
        } else if (block == GoldWorks.SPIRIT_SAPLING.get()) {
            species = "goldworks:spirit";
        } else if (block == GoldWorks.BLOOD_SAPLING.get()) {
            species = "goldworks:blood";
        } else {
            return; // 别的树苗不归我们管
        }

        event.setCanceled(true);
        if (net.minecraftforge.fml.ModList.get().isLoaded("dynamictrees")
                && com.psionics.compat.DynamicTreesCompat.growTree(level, pos, species)) {
            return;
        }
        new GoldTreeGrower(species.endsWith("blood") ? "blood_tree" : "spirit_tree").growTree(level,
                level.getChunkSource().getGenerator(), pos, level.getBlockState(pos), event.getRandomSource());
    }
}
