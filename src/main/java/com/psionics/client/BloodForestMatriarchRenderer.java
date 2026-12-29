package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.BloodForestMatriarchEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BloodForestMatriarchRenderer extends MobRenderer<BloodForestMatriarchEntity, BloodForestMatriarchModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GoldWorks.MODID, "textures/entity/blood_forest_matriarch.png");

    public BloodForestMatriarchRenderer(EntityRendererProvider.Context context) {
        super(context, new BloodForestMatriarchModel(context.bakeLayer(BloodForestMatriarchModel.LAYER)), 0.9F);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodForestMatriarchEntity entity) {
        return TEXTURE;
    }
}
