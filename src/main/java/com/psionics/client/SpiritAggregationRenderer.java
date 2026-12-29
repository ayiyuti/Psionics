package com.psionics.client;

import com.psionics.blockentity.SpiritAggregationTableBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 灵能聚合台渲染：核心材料悬浮在台面上方缓慢旋转，
 * 聚合进行中转速加快并轻微上下浮动。
 */
public class SpiritAggregationRenderer implements BlockEntityRenderer<SpiritAggregationTableBlockEntity> {

    public SpiritAggregationRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(SpiritAggregationTableBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int light, int overlay) {
        Level level = be.getLevel();
        float time = (level == null ? 0 : level.getGameTime()) + partialTick;
        ItemStack core = be.getCore();
        if (core.isEmpty()) return;

        boolean crafting = be.getProgress() >= 0;
        float spin = crafting ? time * 4.0F : time * 0.8F;
        float bob = crafting ? (float) Math.sin(time * 0.2) * 0.05F : (float) Math.sin(time * 0.05) * 0.03F;

        pose.pushPose();
        pose.translate(0.5, 1.25 + bob, 0.5);
        pose.scale(0.45F, 0.45F, 0.45F);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        Minecraft.getInstance().getItemRenderer().renderStatic(core, ItemDisplayContext.GROUND,
                light, overlay, pose, buffer, level, (int) be.getBlockPos().asLong());
        pose.popPose();
    }
}
