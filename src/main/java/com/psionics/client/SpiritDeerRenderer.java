package com.psionics.client;

import com.psionics.GoldWorks;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import com.psionics.entity.SpiritDeerEntity;

public class SpiritDeerRenderer extends MobRenderer<SpiritDeerEntity, SpiritDeerModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GoldWorks.MODID, "textures/entity/spirit_deer.png");

    public SpiritDeerRenderer(EntityRendererProvider.Context context) {
        super(context, new SpiritDeerModel(context.bakeLayer(SpiritDeerModel.LAYER)), 0.6F);
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritDeerEntity entity) {
        return TEXTURE;
    }
}
