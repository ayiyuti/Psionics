package com.psionics.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * 交界维度群系分配：Z 正半轴（含原点）是生灵之地，Z 负半轴是血灵之森，
 * 长廊所在的 z=0 直线（群系按 4 格精度，覆盖 z=0..3）不属于任何群系（虚空群系）。
 * 三个群系从维度 JSON 传入；corridor_biome 可省略（兼容 1.98.0 之前的旧存档，
 * 此时长廊带沿用生灵群系）。
 */
public class BoundaryBiomeSource extends BiomeSource {

    public static final Codec<BoundaryBiomeSource> CODEC = RecordCodecBuilder.create(
            inst -> inst.group(
                    Biome.CODEC.fieldOf("spirit_biome").forGetter(g -> g.spirit),
                    Biome.CODEC.fieldOf("blood_biome").forGetter(g -> g.blood),
                    Biome.CODEC.optionalFieldOf("corridor_biome").forGetter(g -> Optional.ofNullable(g.corridor))
            ).apply(inst, BoundaryBiomeSource::new));

    private final Holder<Biome> spirit;
    private final Holder<Biome> blood;
    private final Holder<Biome> corridor;

    public BoundaryBiomeSource(Holder<Biome> spirit, Holder<Biome> blood, Optional<Holder<Biome>> corridor) {
        this.spirit = spirit;
        this.blood = blood;
        this.corridor = corridor.orElse(null);
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(spirit, blood, corridor).filter(Objects::nonNull);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        // 群系坐标是四分之一格：z=0..3 是长廊带（无群系），z>=4 生灵之地，z<0 血灵之森
        return biomeFor(z << 2);
    }

    /** 按世界 Z 坐标取群系：z=0..3 长廊带，z>=4 生灵之地，z<0 血灵之森 */
    public Holder<Biome> biomeFor(int worldZ) {
        if (worldZ >= 0 && worldZ <= 3) {
            return corridor != null ? corridor : spirit;
        }
        return worldZ >= 0 ? spirit : blood;
    }
}
