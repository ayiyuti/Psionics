package com.psionics.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 加色发光粒子渲染层：混合函数用 SRC_ALPHA / ONE，
 * 粒子颜色直接往画面上叠加——重叠处更亮，纯发光效果，
 * 不受场景光照影响，比原版半透明粒子亮得多。
 */
@OnlyIn(Dist.CLIENT)
public final class AdditiveParticleRenderType implements ParticleRenderType {

    public static final AdditiveParticleRenderType INSTANCE = new AdditiveParticleRenderType();

    private AdditiveParticleRenderType() {
    }

    @Override
    public void begin(com.mojang.blaze3d.vertex.BufferBuilder buffer,
                      net.minecraft.client.renderer.texture.TextureManager textures) {
        RenderSystem.depthMask(false);
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE);
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
    }

    @Override
    public void end(Tesselator tesselator) {
        tesselator.end();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    @Override
    public String toString() {
        return "goldworks:additive";
    }
}
