package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.block.SpellEmitterBlock;
import com.psionics.blockentity.SpellEmitterBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 术式发射器渲染器（仿植物魔法魔力发射器）：
 * 方块本体模型不再静态渲染（RenderShape.ENTITYBLOCK_ANIMATED），
 * 由这里取方块模型，绕方块中心按水平角 + 俯仰角整体旋转后绘制——
 * 绑定目标后模型 360° 无死角对准目标，未绑定时按放置朝向。
 */
public class SpellEmitterRenderer implements BlockEntityRenderer<SpellEmitterBlockEntity> {

    public SpellEmitterRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(SpellEmitterBlockEntity emitter, float partialTicks, PoseStack ms,
                       MultiBufferSource buffers, int light, int overlay) {
        BlockState state = emitter.getBlockState();
        BakedModel model = Minecraft.getInstance().getBlockRenderer()
                .getBlockModelShaper().getBlockModel(state);
        if (model == null || state.getRenderShape() != RenderShape.ENTITYBLOCK_ANIMATED) return;

        // 旋转角：绑定了目标用存的水平角/俯仰角，未绑定按朝向
        float rotX;
        float rotY;
        if (emitter.getBoundPos() != null) {
            rotX = emitter.rotationX;
            rotY = emitter.rotationY;
        } else {
            float[] angles = SpellEmitterBlockEntity.facingAngles(state.getValue(SpellEmitterBlock.FACING));
            rotX = angles[0];
            rotY = angles[1];
        }

        ms.pushPose();
        ms.translate(0.5, 0.5, 0.5);
        ms.mulPose(Axis.YP.rotationDegrees(rotX + 90.0F));
        ms.mulPose(Axis.XP.rotationDegrees(rotY));
        ms.translate(-0.5, -0.5, -0.5);

        VertexConsumer buffer = buffers.getBuffer(ItemBlockRenderTypes.getRenderType(state, false));
        ModelBlockRenderer modelRenderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        if (emitter.getLevel() != null) {
            modelRenderer.tesselateBlock(emitter.getLevel(), model, state, emitter.getBlockPos(),
                    ms, buffer, false, net.minecraft.util.RandomSource.create(421L), 421L, overlay);
        }
        ms.popPose();
    }
}
