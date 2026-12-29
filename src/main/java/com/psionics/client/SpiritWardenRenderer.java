package com.psionics.client;

import com.psionics.GoldWorks;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import com.psionics.entity.SpiritWardenEntity;

public class SpiritWardenRenderer extends MobRenderer<SpiritWardenEntity, SpiritWardenModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GoldWorks.MODID, "textures/entity/spirit_warden.png");

    public SpiritWardenRenderer(EntityRendererProvider.Context context) {
        super(context, new SpiritWardenModel(context.bakeLayer(SpiritWardenModel.LAYER)), 0.7F);
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritWardenEntity entity) {
        return TEXTURE;
    }
}
