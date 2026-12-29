package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.BloodBoneArcherEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class BloodBoneArcherRenderer extends MobRenderer<BloodBoneArcherEntity, BloodBoneArcherModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GoldWorks.MODID, "textures/entity/blood_bone_archer.png");

    public BloodBoneArcherRenderer(EntityRendererProvider.Context context) {
        super(context, new BloodBoneArcherModel(context.bakeLayer(BloodBoneArcherModel.LAYER)), 0.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodBoneArcherEntity entity) {
        return TEXTURE;
    }
}
