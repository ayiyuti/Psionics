package com.psionics.client;

import com.psionics.GoldWorks;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import com.psionics.entity.SpiritButterflyEntity;

public class SpiritButterflyRenderer extends MobRenderer<SpiritButterflyEntity, SpiritButterflyModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GoldWorks.MODID, "textures/entity/spirit_butterfly.png");

    public SpiritButterflyRenderer(EntityRendererProvider.Context context) {
        super(context, new SpiritButterflyModel(context.bakeLayer(SpiritButterflyModel.LAYER)), 0.1F);
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritButterflyEntity entity) {
        return TEXTURE;
    }
}
