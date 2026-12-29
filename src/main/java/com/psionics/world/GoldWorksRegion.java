package com.psionics.world;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import terrablender.api.Region;
import terrablender.api.RegionType;
import terrablender.api.Regions;

import java.util.function.Consumer;

/**
 * TerraBlender 主世界群系区域：把生灵之地与血灵之森接入主世界生成。
 * Forge 1.20.1 没有「加群系」的 biome_modifier 序列化器，必须走 TerraBlender。
 */
public class GoldWorksRegion extends Region {
    public static final ResourceKey<Biome> SPIRIT_LAND =
            ResourceKey.create(Registries.BIOME, new ResourceLocation("goldworks", "spirit_land"));
    public static final ResourceKey<Biome> BLOOD_SPIRIT_FOREST =
            ResourceKey.create(Registries.BIOME, new ResourceLocation("goldworks", "blood_spirit_forest"));

    private final ResourceKey<Biome> vanillaBiome;
    private final ResourceKey<Biome> modBiome;

    public GoldWorksRegion(ResourceLocation name, int weight,
                           ResourceKey<Biome> vanillaBiome, ResourceKey<Biome> modBiome) {
        super(name, RegionType.OVERWORLD, weight);
        this.vanillaBiome = vanillaBiome;
        this.modBiome = modBiome;
    }

    @Override
    public void addBiomes(Registry<Biome> registry, Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
        this.addModifiedVanillaOverworldBiomes(mapper, builder -> builder.replaceBiome(vanillaBiome, modBiome));
    }

    /** 在模组构造阶段调用，客户端与服务端都会执行 */
    public static void register() {
        // 生灵之地：高权重，主世界大范围生成（替换部分平原）
        Regions.register(new ResourceLocation("goldworks", "goldworks_spirit_region"),
                new GoldWorksRegion(new ResourceLocation("goldworks", "goldworks_spirit_region"),
                        30, Biomes.PLAINS, SPIRIT_LAND));
        // 血灵之森：低权重，主世界零星生成（替换部分森林）
        Regions.register(new ResourceLocation("goldworks", "goldworks_blood_region"),
                new GoldWorksRegion(new ResourceLocation("goldworks", "goldworks_blood_region"),
                        1, Biomes.FOREST, BLOOD_SPIRIT_FOREST));
    }
}
