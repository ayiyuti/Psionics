package com.psionics.client;

import com.psionics.GoldWorks;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import com.psionics.entity.AncientTreeSpiritEntity;

public class AncientTreeSpiritRenderer extends MobRenderer<AncientTreeSpiritEntity, AncientTreeSpiritModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GoldWorks.MODID, "textures/entity/ancient_tree_spirit.png");

    public AncientTreeSpiritRenderer(EntityRendererProvider.Context context) {
        super(context, new AncientTreeSpiritModel(context.bakeLayer(AncientTreeSpiritModel.LAYER)), 1.2F);
    }

    @Override
    public ResourceLocation getTextureLocation(AncientTreeSpiritEntity entity) {
        return TEXTURE;
    }
}
