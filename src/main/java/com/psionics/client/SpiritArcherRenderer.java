package com.psionics.client;

import com.psionics.GoldWorks;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import com.psionics.entity.SpiritArcherEntity;

public class SpiritArcherRenderer extends MobRenderer<SpiritArcherEntity, SpiritArcherModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GoldWorks.MODID, "textures/entity/spirit_archer.png");

    public SpiritArcherRenderer(EntityRendererProvider.Context context) {
        super(context, new SpiritArcherModel(context.bakeLayer(SpiritArcherModel.LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritArcherEntity entity) {
        return TEXTURE;
    }
}
