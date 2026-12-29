package com.psionics.client;

import com.psionics.block.GoldDrawerBlock;
import com.psionics.blockentity.GoldDrawerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * 存储抽屉正面渲染：物品 + 存量数字。
 */
public class GoldDrawerRenderer implements BlockEntityRenderer<GoldDrawerBlockEntity> {

    public GoldDrawerRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(GoldDrawerBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light, int overlay) {
        if (be.isEmpty() || be.getLevel() == null) return;
        ItemStack stack = be.getStored();
        Direction facing = be.getBlockState().getValue(GoldDrawerBlock.FACING);

        // 物品面向正面外侧：FIXED 默认朝 +Z（南），按朝向旋转
        float yRot = switch (facing) {
            case NORTH -> 180.0F;
            case WEST -> -90.0F;
            case EAST -> 90.0F;
            default -> 0.0F;
        };

        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
        poseStack.translate(0, 0.08, 0.506); // 推到正面外一点
        poseStack.scale(0.4F, 0.4F, 0.4F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack, buffer, be.getLevel(), 0);
        poseStack.popPose();

        // 存量数字：物品下方
        String text = be.countText();
        poseStack.pushPose();
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
        poseStack.translate(0, -0.25, 0.507);
        poseStack.scale(0.016F, 0.016F, 0.016F);
        var font = Minecraft.getInstance().font;
        int w = font.width(text);
        font.drawInBatch(text, -w / 2.0F, 0, 0xFFFFFF, false,
                poseStack.last().pose(), buffer, net.minecraft.client.gui.Font.DisplayMode.NORMAL,
                0, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }
}
