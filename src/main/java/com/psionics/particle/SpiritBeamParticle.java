package com.psionics.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 灵能光束粒子：加色发光渲染（ADDITIVE），纯发光、不受光照影响，
 * 颜色由灵能枪的染色决定，重叠处会更亮——光束看起来是实打实的发光束。
 */
@OnlyIn(Dist.CLIENT)
public class SpiritBeamParticle extends TextureSheetParticle {

    private SpiritBeamParticle(ClientLevel level, SpiritBeamOptions opts,
                               double x, double y, double z) {
        super(level, x, y, z, 0, 0, 0);
        int rgb = opts.getRgb();
        this.rCol = ((rgb >> 16) & 0xFF) / 255.0F;
        this.gCol = ((rgb >> 8) & 0xFF) / 255.0F;
        this.bCol = (rgb & 0xFF) / 255.0F;

        this.lifetime = 6 + this.random.nextInt(4);
        this.quadSize = 0.22F * opts.getScale();
        this.alpha = 1.0F;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.xd = 0;
        this.yd = 0;
        this.zd = 0;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.age++;
        if (this.age >= this.lifetime) {
            this.remove();
            return;
        }
        // 生命末端快速淡出，前段保持全亮
        float remain = (float) (this.lifetime - this.age) / this.lifetime;
        this.alpha = Math.min(1.0F, remain * 2.5F);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return com.psionics.particle.AdditiveParticleRenderType.INSTANCE;
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SpiritBeamOptions> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SpiritBeamOptions opts, ClientLevel level,
                                       double x, double y, double z,
                                       double xs, double ys, double zs) {
            SpiritBeamParticle p = new SpiritBeamParticle(level, opts, x, y, z);
            p.pickSprite(this.sprites);
            return p;
        }
    }
}
