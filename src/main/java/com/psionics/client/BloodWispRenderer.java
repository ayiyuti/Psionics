package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.BloodWispEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BloodWispRenderer extends MobRenderer<BloodWispEntity, BloodWispModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GoldWorks.MODID, "textures/entity/blood_wisp.png");

    public BloodWispRenderer(EntityRendererProvider.Context context) {
        super(context, new BloodWispModel(context.bakeLayer(BloodWispModel.LAYER)), 0.2F);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodWispEntity entity) {
        return TEXTURE;
    }
}
