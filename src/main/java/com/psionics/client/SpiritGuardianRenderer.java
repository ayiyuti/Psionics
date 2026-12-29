package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.SpiritGuardianEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SpiritGuardianRenderer extends MobRenderer<SpiritGuardianEntity, SpiritGuardianModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(GoldWorks.MODID, "textures/entity/spirit_guardian.png");

    public SpiritGuardianRenderer(EntityRendererProvider.Context context) {
        super(context, new SpiritGuardianModel(context.bakeLayer(SpiritGuardianModel.LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritGuardianEntity entity) {
        return TEXTURE;
    }
}
