package com.psionics.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 灵气粒子：手持灵能透镜时从空中缓缓飘落的半透明蓝色光点。
 * 半透明（TRANSLUCENT 渲染层）、无重力、缓慢下落 + 轻微水平摆动，
 * 生命周期内先淡入后淡出，峰值透明度约 0.6，颜色偏蓝。
 */
@OnlyIn(Dist.CLIENT)
public class SpiritMoteParticle extends TextureSheetParticle {

    private final double wobblePhase;
    private final double baseX;
    private final double baseZ;

    private SpiritMoteParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z, 0, 0, 0);
        this.baseX = x;
        this.baseZ = z;
        this.wobblePhase = this.random.nextDouble() * Math.PI * 2;

        // 天降灵气：从空中缓缓飘落，带轻微水平漂移
        this.yd = -(0.03 + this.random.nextDouble() * 0.03);
        this.xd = (this.random.nextDouble() - 0.5) * 0.01;
        this.zd = (this.random.nextDouble() - 0.5) * 0.01;

        this.lifetime = 100 + this.random.nextInt(80); // 5~9 秒，够从空中落到近地面
        this.hasPhysics = false;
        this.gravity = 0.0F;

        // 偏蓝色调
        this.rCol = 0.55F;
        this.gCol = 0.75F;
        this.bCol = 1.0F;

        this.quadSize = 0.08F + this.random.nextFloat() * 0.06F;
        this.alpha = 0.0F; // 从透明开始，tick 里淡入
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

        // 轻微水平摆动（绕初始位置的正弦漂移）
        double t = this.age * 0.08 + this.wobblePhase;
        this.x = this.baseX + this.xd * this.age + Math.sin(t) * 0.12;
        this.z = this.baseZ + this.zd * this.age + Math.cos(t * 0.8) * 0.12;
        this.y += this.yd;

        // 淡入淡出：前 1/4 淡入，后 1/3 淡出，峰值 0.6
        float fadeIn = Math.min(1.0F, this.age / (this.lifetime * 0.25F));
        float fadeOut = Math.min(1.0F, (this.lifetime - this.age) / (this.lifetime * 0.33F));
        this.alpha = 0.6F * fadeIn * fadeOut;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xs, double ys, double zs) {
            SpiritMoteParticle p = new SpiritMoteParticle(level, x, y, z);
            p.pickSprite(this.sprites);
            return p;
        }
    }
}
