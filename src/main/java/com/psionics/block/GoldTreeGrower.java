package com.psionics.block;

import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/**
 * 指向本模组数据包树配置的树苗生长器。
 * Forge 1.20.1 的 AbstractTreeGrower.growTree 用 level.registryAccess().registryOrThrow(
 * Registries.CONFIGURED_FEATURE).getHolder(key) 查找，数据包里的 configured_feature 可直接解析。
 */
public class GoldTreeGrower extends net.minecraft.world.level.block.grower.AbstractTreeGrower {
    private final ResourceKey<ConfiguredFeature<?, ?>> feature;

    public GoldTreeGrower(String path) {
        this.feature = ResourceKey.create(Registries.CONFIGURED_FEATURE, new ResourceLocation("goldworks", path));
    }

    @Nullable
    @Override
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers) {
        return feature;
    }
}
