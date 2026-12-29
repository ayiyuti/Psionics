package com.psionics.particle;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

/**
 * 灵能光束粒子参数：携带颜色（int RGB）与尺寸倍率，
 * 让服务端指定颜色的发光粒子能同步到客户端渲染。
 */
public class SpiritBeamOptions implements ParticleOptions {

    public static final Deserializer<SpiritBeamOptions> DESERIALIZER = new Deserializer<>() {
        @Override
        public SpiritBeamOptions fromCommand(ParticleType<SpiritBeamOptions> type,
                                             com.mojang.brigadier.StringReader reader) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
            reader.expect(' ');
            int rgb = reader.readInt();
            reader.expect(' ');
            float scale = reader.readFloat();
            return new SpiritBeamOptions(type, rgb, scale);
        }

        @Override
        public SpiritBeamOptions fromNetwork(ParticleType<SpiritBeamOptions> type, FriendlyByteBuf buf) {
            return new SpiritBeamOptions(type, buf.readInt(), buf.readFloat());
        }
    };

    private final ParticleType<SpiritBeamOptions> type;
    private final int rgb;
    private final float scale;

    public SpiritBeamOptions(ParticleType<SpiritBeamOptions> type, int rgb, float scale) {
        this.type = type;
        this.rgb = rgb;
        this.scale = scale;
    }

    public int getRgb() {
        return rgb;
    }

    public float getScale() {
        return scale;
    }

    @Override
    public ParticleType<SpiritBeamOptions> getType() {
        return type;
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeInt(rgb);
        buf.writeFloat(scale);
    }

    @Override
    public String writeToString() {
        return rgb + " " + scale;
    }
}
