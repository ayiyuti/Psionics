package com.psionics.client;

import com.psionics.item.WrenchItem;
import com.psionics.util.IWrenchConfigurable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 机器面模式条带（通用机械 Mekanism 风格）：
 * 手持扳手时，机器六个面各显示一条横向彩色条带，颜色代表该面当前模式。
 * 双向=金色 / 输入(抽入)=绿色 / 输出(抽出)=蓝色 / 关闭=红色。
 * 不拿扳手时不显示，避免平时花哨。
 */
@OnlyIn(Dist.CLIENT)
public class WrenchModeStripRenderer implements BlockEntityRenderer<BlockEntity> {

    // 条带尺寸（方块内比例）：横向 3/16..13/16，厚 2/16，位于面上部
    private static final float X1 = 3 / 16F, X2 = 13 / 16F;
    private static final float Y1 = 11 / 16F, Y2 = 13 / 16F;
    private static final float OFFSET = 0.005F;
    private static final float BORDER = 0.012F; // 描边外扩量

    public WrenchModeStripRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(BlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        // 只在玩家手持扳手时显示（Mek 风格：配置时才看清每个面的模式）
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!(mc.player.getMainHandItem().getItem() instanceof WrenchItem)
                && !(mc.player.getOffhandItem().getItem() instanceof WrenchItem)) return;
        if (!(be instanceof IWrenchConfigurable cfg)) return;

        VertexConsumer buf = buffers.getBuffer(RenderType.debugQuads());
        for (Direction dir : Direction.values()) {
            int mode = cfg.faceMode(dir);
            int color = WrenchHudOverlay.modeColor(mode);
            renderStrip(pose, buf, dir, color);
        }
    }

    /** 在指定方向的面上画一条横向条带：先深色底（大一圈），再彩色芯（往外错开防闪烁） */
    private static void renderStrip(PoseStack pose, VertexConsumer buf, Direction dir, int color) {
        float r = ((color >> 16) & 0xFF) / 255F;
        float g = ((color >> 8) & 0xFF) / 255F;
        float b = (color & 0xFF) / 255F;

        float x1 = X1, x2 = X2, y1 = Y1, y2 = Y2;
        float bx1 = x1 - BORDER, bx2 = x2 + BORDER, by1 = y1 - BORDER, by2 = y2 + BORDER;

        switch (dir) {
            case NORTH -> { // -Z 面
                rectXY(pose, buf, bx1, by1, bx2, by2, -0.004F, 0.1F, 0.1F, 0.1F);
                rectXY(pose, buf, x1, y1, x2, y2, -OFFSET, r, g, b);
            }
            case SOUTH -> { // +Z 面
                rectXY(pose, buf, bx1, by1, bx2, by2, 1.004F, 0.1F, 0.1F, 0.1F);
                rectXY(pose, buf, x1, y1, x2, y2, 1 + OFFSET, r, g, b);
            }
            case WEST -> { // -X 面（u=z，v=y）
                rectZY(pose, buf, bx1, by1, bx2, by2, -0.004F, 0.1F, 0.1F, 0.1F);
                rectZY(pose, buf, x1, y1, x2, y2, -OFFSET, r, g, b);
            }
            case EAST -> { // +X 面
                rectZY(pose, buf, bx1, by1, bx2, by2, 1.004F, 0.1F, 0.1F, 0.1F);
                rectZY(pose, buf, x1, y1, x2, y2, 1 + OFFSET, r, g, b);
            }
            case DOWN -> { // -Y 面：条带横穿中间（u=x，v=z）
                rectXZ(pose, buf, bx1, 7 / 16F - BORDER, bx2, 9 / 16F + BORDER, -0.004F, 0.1F, 0.1F, 0.1F);
                rectXZ(pose, buf, x1, 7 / 16F, x2, 9 / 16F, -OFFSET, r, g, b);
            }
            case UP -> { // +Y 面
                rectXZ(pose, buf, bx1, 7 / 16F - BORDER, bx2, 9 / 16F + BORDER, 1.004F, 0.1F, 0.1F, 0.1F);
                rectXZ(pose, buf, x1, 7 / 16F, x2, 9 / 16F, 1 + OFFSET, r, g, b);
            }
        }
    }

    /** 北/南面：x-y 平面上的矩形，z 固定 */
    private static void rectXY(PoseStack pose, VertexConsumer buf,
                               float x1, float y1, float x2, float y2, float z,
                               float r, float g, float b) {
        PoseStack.Pose p = pose.last();
        buf.vertex(p.pose(), x1, y1, z).color(r, g, b, 1F).endVertex();
        buf.vertex(p.pose(), x2, y1, z).color(r, g, b, 1F).endVertex();
        buf.vertex(p.pose(), x2, y2, z).color(r, g, b, 1F).endVertex();
        buf.vertex(p.pose(), x1, y2, z).color(r, g, b, 1F).endVertex();
    }

    /** 西/东面：z-y 平面上的矩形，x 固定 */
    private static void rectZY(PoseStack pose, VertexConsumer buf,
                               float z1, float y1, float z2, float y2, float x,
                               float r, float g, float b) {
        PoseStack.Pose p = pose.last();
        buf.vertex(p.pose(), x, y1, z1).color(r, g, b, 1F).endVertex();
        buf.vertex(p.pose(), x, y1, z2).color(r, g, b, 1F).endVertex();
        buf.vertex(p.pose(), x, y2, z2).color(r, g, b, 1F).endVertex();
        buf.vertex(p.pose(), x, y2, z1).color(r, g, b, 1F).endVertex();
    }

    /** 上/下面：x-z 平面上的矩形，y 固定 */
    private static void rectXZ(PoseStack pose, VertexConsumer buf,
                               float x1, float z1, float x2, float z2, float y,
                               float r, float g, float b) {
        PoseStack.Pose p = pose.last();
        buf.vertex(p.pose(), x1, y, z1).color(r, g, b, 1F).endVertex();
        buf.vertex(p.pose(), x2, y, z1).color(r, g, b, 1F).endVertex();
        buf.vertex(p.pose(), x2, y, z2).color(r, g, b, 1F).endVertex();
        buf.vertex(p.pose(), x1, y, z2).color(r, g, b, 1F).endVertex();
    }
}
