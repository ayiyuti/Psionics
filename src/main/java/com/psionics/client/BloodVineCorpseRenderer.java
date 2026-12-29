package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.BloodVineCorpseEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BloodVineCorpseRenderer extends MobRenderer<BloodVineCorpseEntity, BloodVineCorpseModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GoldWorks.MODID, "textures/entity/blood_vine_corpse.png");

    public BloodVineCorpseRenderer(EntityRendererProvider.Context context) {
        super(context, new BloodVineCorpseModel(context.bakeLayer(BloodVineCorpseModel.LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodVineCorpseEntity entity) {
        return TEXTURE;
    }
}
