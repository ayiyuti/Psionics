package com.psionics.client;

import com.psionics.blockentity.SpiritPedestalBlockEntity;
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
 * 灵能台座渲染：把石板物品平放在台座顶面，充能时缓缓旋转，
 * 充能模式开启时轻微上下浮动。
 */
public class SpiritPedestalRenderer implements BlockEntityRenderer<SpiritPedestalBlockEntity> {

    public SpiritPedestalRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(SpiritPedestalBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int light, int overlay) {
        Level level = be.getLevel();
        float time = (level == null ? 0 : level.getGameTime()) + partialTick;
        boolean boosting = be.isBoostLatch();

        // 展示台：展示物悬浮在顶面上方，缓慢旋转（高度可用权杖潜行右键调整）
        ItemStack display = be.getDisplay();
        if (!display.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5, be.getDisplayHeight(), 0.5);
            pose.translate(0, Math.sin(time * 0.05) * 0.03, 0);
            pose.scale(0.45F, 0.45F, 0.45F);
            pose.mulPose(Axis.YP.rotationDegrees(time * 0.8F));
            Minecraft.getInstance().getItemRenderer().renderStatic(display, ItemDisplayContext.GROUND,
                    light, overlay, pose, buffer, level, (int) be.getBlockPos().asLong());
            pose.popPose();
        }

        ItemStack slate = be.getSlate();
        if (slate.isEmpty()) return;

        pose.pushPose();
        // 平放在台座顶面：中心对齐，稍微抬高避免 z-fighting
        pose.translate(0.5, 1.02, 0.5);
        if (boosting) {
            pose.translate(0, Math.sin(time * 0.1) * 0.03, 0);
        }
        pose.scale(0.5F, 0.5F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(time * 0.6F));
        Minecraft.getInstance().getItemRenderer().renderStatic(slate, ItemDisplayContext.GROUND,
                light, overlay, pose, buffer, level, (int) be.getBlockPos().asLong());
        pose.popPose();
    }
}
