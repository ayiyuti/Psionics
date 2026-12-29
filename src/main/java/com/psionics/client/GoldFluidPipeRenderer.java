package com.psionics.client;

import com.psionics.block.GoldFluidPipeBlock;
import com.psionics.block.GoldItemPipeBlock;
import com.psionics.util.IWrenchConfigurable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 管道渲染器：管身由方块模型绘制，连接短管按模式由渲染器绘制（照搬 Mekanism 小型传输器的几何）：
 * - 双向：直管（截面 5..11，伸到方块面）；
 * - 抽入：插座——细颈 + 宽口管（外 4..12、内腔 6..10，能看进管道内部）；
 * - 抽出：喷嘴——三级收窄（6/16 → 4/16 → 2/16 截面）；
 * - 关闭：不绘制任何连接头，管身平齐；原位置仍有隐形点击区，扳手可重新开启。
 * 贴图分工：外壁用 pipe_side（干净无黑边）、端面用 pipe_end（中心带孔）、环面用 pipe（铜圈）。
 * 流体管道和物品管道共用（都实现扳手可配置、同一套连接属性）。
 */
@OnlyIn(Dist.CLIENT)
public class GoldFluidPipeRenderer implements BlockEntityRenderer<BlockEntity> {

    // 敞开管口（关闭）：与管身同截面 5/16..11/16（内腔 6/16..10/16），从管身边缘 11/16 伸到 14/16，与邻居之间留空隙
    private static final float O0 = 5 / 16F, O1 = 11 / 16F;
    private static final float I0 = 6 / 16F, I1 = 10 / 16F;
    private static final float T0 = 11 / 16F, T1 = 14 / 16F;

    // Mekanism 样式连接头（几何尺寸取自 transmitter_small.obj，1 单位 = 1/16 格）：
    private static final float C0 = 4 / 16F, C1 = 12 / 16F;   // 插座外截面 4..12
    private static final float P0 = 6 / 16F, P1 = 10 / 16F;   // 插座内腔 6..10
    private static final float N1 = 12 / 16F;                  // 插座细颈末端（管身边缘往里 1/16）
    private static final float Z1 = 13 / 16F, Z2 = 15 / 16F;   // 喷嘴一二级台阶
    private static final float W0 = 7 / 16F, W1 = 9 / 16F;     // 喷嘴末级截面 7..9
    private static final float[] WHITE = {1, 1, 1};
    private static final float[] DIM = {0.35F, 0.35F, 0.35F};

    /** 一套管道贴图：main=管身（带黑边）、end=端面（中心带孔）、side=侧面（干净） */
    private record PipeSprites(TextureAtlasSprite main, TextureAtlasSprite end, TextureAtlasSprite side) {
    }

    public GoldFluidPipeRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(BlockEntity beRaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        // 连接头已恢复为方块模型绘制（1.21.0 原始外观：短管 + 法兰），渲染器不再重复绘制
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(new ResourceLocation("goldworks", "block/" + name));
    }

    /** 双向：直管，截面 5..11，从管身边缘伸到方块面（Mekanism NORMAL） */
    private static void stubStraight(PoseStack pose, VertexConsumer buf, PipeSprites sp,
                                     Direction dir, int light, int overlay) {
        box(pose, buf, sp, dir, O0, O1, T0, 1.0F, true, light, overlay);
    }

    /** 抽入：插座——细颈（5..11，1/16 长）+ 宽口管（外 4..12、内腔 6..10，伸到方块面）（Mekanism PULL） */
    private static void stubSocket(PoseStack pose, VertexConsumer buf, PipeSprites sp,
                                   Direction dir, int light, int overlay) {
        box(pose, buf, sp, dir, O0, O1, T0, N1, true, light, overlay);       // 细颈
        box(pose, buf, sp, dir, C0, C1, N1, 1.0F, false, light, overlay);    // 宽口外壁（端面开口）
        // 宽口内壁（端面贴图压暗，法线朝管腔内）
        quadSide(pose, buf, sp.end(), dir, P0, true, P0, P1, N1, 1.0F, true, DIM, light, overlay);
        quadSide(pose, buf, sp.end(), dir, P1, true, P0, P1, N1, 1.0F, false, DIM, light, overlay);
        quadSide(pose, buf, sp.end(), dir, P0, false, P0, P1, N1, 1.0F, true, DIM, light, overlay);
        quadSide(pose, buf, sp.end(), dir, P1, false, P0, P1, N1, 1.0F, false, DIM, light, overlay);
        // 端面环带：外圈 4..12 与内腔 6..10 之间的四条边带（铜圈）
        quadRim(pose, buf, sp.main(), dir, 1.0F, C0, C1, C0, P0, WHITE, light, overlay);
        quadRim(pose, buf, sp.main(), dir, 1.0F, C0, C1, P1, C1, WHITE, light, overlay);
        quadRim(pose, buf, sp.main(), dir, 1.0F, C0, P0, P0, P1, WHITE, light, overlay);
        quadRim(pose, buf, sp.main(), dir, 1.0F, P1, C1, P0, P1, WHITE, light, overlay);
    }

    /** 抽出：喷嘴——三级收窄台阶（6/16 → 4/16 → 2/16 截面），伸到方块面（Mekanism PUSH） */
    private static void stubNozzle(PoseStack pose, VertexConsumer buf, PipeSprites sp,
                                   Direction dir, int light, int overlay) {
        box(pose, buf, sp, dir, O0, O1, T0, Z1, true, light, overlay);       // 一级 6/16 截面
        box(pose, buf, sp, dir, I0, I1, Z1, Z2, true, light, overlay);       // 二级 4/16 截面
        box(pose, buf, sp, dir, W0, W1, Z2, 1.0F, true, light, overlay);     // 三级 2/16 截面
    }

    /** 方管段：正方形外截面 a1..a2（两轴同），t0..t1 沿连接方向；endFace=true 时画端面（端面贴图，中心带孔） */
    private static void box(PoseStack pose, VertexConsumer buf, PipeSprites sp, Direction dir,
                            float a1, float a2, float t0, float t1,
                            boolean endFace, int light, int overlay) {
        // 外壁四面（干净侧面贴图）
        quadSide(pose, buf, sp.side(), dir, a1, true, a1, a2, t0, t1, false, WHITE, light, overlay);
        quadSide(pose, buf, sp.side(), dir, a2, true, a1, a2, t0, t1, true, WHITE, light, overlay);
        quadSide(pose, buf, sp.side(), dir, a1, false, a1, a2, t0, t1, false, WHITE, light, overlay);
        quadSide(pose, buf, sp.side(), dir, a2, false, a1, a2, t0, t1, true, WHITE, light, overlay);
        if (endFace) {
            quadRim(pose, buf, sp.end(), dir, t1, a1, a2, a1, a2, WHITE, light, overlay);
        }
    }

    /** 环面的一条边带：t 端面上，a 轴 a1..a2、b 轴 b1..b2，法线朝连接方向 */
    private static void quadRim(PoseStack pose, VertexConsumer buf, TextureAtlasSprite sprite, Direction dir,
                                float t, float a1, float a2, float b1, float b2, float[] rgb, int light, int overlay) {
        float[] p1 = v(dir, t, a1, b1), p2 = v(dir, t, a2, b1), p3 = v(dir, t, a2, b2), p4 = v(dir, t, a1, b2);
        quadTex(pose.last(), buf, sprite, p1, p2, p3, p4, normalOf(dir), rgb, light, overlay);
    }

    /**
     * 侧面四边形：fixed 为固定在 a 或 b 轴上的截面坐标，c1..c2 是另一轴的范围，
     * t0..t1 是沿连接方向的范围；positive=true 时法线朝该轴正方向。
     */
    private static void quadSide(PoseStack pose, VertexConsumer buf, TextureAtlasSprite sprite, Direction dir,
                                 float fixed, boolean fixedIsA, float c1, float c2, float t0, float t1,
                                 boolean positive, float[] rgb, int light, int overlay) {
        float[] p1, p2, p3, p4;
        if (fixedIsA) {
            p1 = v(dir, t0, fixed, c1);
            p2 = v(dir, t0, fixed, c2);
            p3 = v(dir, t1, fixed, c2);
            p4 = v(dir, t1, fixed, c1);
        } else {
            p1 = v(dir, t0, c1, fixed);
            p2 = v(dir, t1, c1, fixed);
            p3 = v(dir, t1, c2, fixed);
            p4 = v(dir, t0, c2, fixed);
        }
        quadTex(pose.last(), buf, sprite, p1, p2, p3, p4, axisNormal(dir, positive), rgb, light, overlay);
    }

    /** 截面轴对应的法线：a 轴或 b 轴，正负由所在侧决定 */
    private static float[] axisNormal(Direction dir, boolean positive) {
        // v() 映射里各方向的截面轴：EAST/WEST → (y,z)，SOUTH/NORTH → (x,y)，UP/DOWN → (x,z)
        return switch (dir) {
            case EAST, WEST -> new float[]{0, positive ? 1 : -1, 0};
            case SOUTH, NORTH -> new float[]{positive ? 1 : -1, 0, 0};
            case UP, DOWN -> new float[]{0, 0, positive ? 1 : -1};
        };
    }

    private static float[] normalOf(Direction dir) {
        return switch (dir) {
            case EAST -> new float[]{1, 0, 0};
            case WEST -> new float[]{-1, 0, 0};
            case SOUTH -> new float[]{0, 0, 1};
            case NORTH -> new float[]{0, 0, -1};
            case UP -> new float[]{0, 1, 0};
            case DOWN -> new float[]{0, -1, 0};
        };
    }

    /** 方向轴坐标映射：t 沿连接方向向外，a、b 是截面上的两个坐标 */
    private static float[] v(Direction dir, float t, float a, float b) {
        return switch (dir) {
            case EAST -> new float[]{t, a, b};
            case WEST -> new float[]{1 - t, a, b};
            case SOUTH -> new float[]{a, b, t};
            case NORTH -> new float[]{a, b, 1 - t};
            case UP -> new float[]{a, t, b};
            case DOWN -> new float[]{a, 1 - t, b};
        };
    }

    /** 带贴图的四边形：UV 按法线轴选两个方块坐标（与方块模型 0..1 贴图对齐）；绕序按几何法线自动校正避免被背面剔除 */
    private static void quadTex(PoseStack.Pose p, VertexConsumer buf, TextureAtlasSprite sprite,
                                float[] p1, float[] p2, float[] p3, float[] p4,
                                float[] n, float[] rgb, int light, int overlay) {
        // 几何法线与目标法线反向时反转绕序
        float[] e1 = sub(p2, p1), e2 = sub(p3, p2);
        float[] c = cross(e1, e2);
        boolean flipped = c[0] * n[0] + c[1] * n[1] + c[2] * n[2] < 0;
        float[] a = p1, b = p2, c2 = p3, d = p4;
        if (flipped) {
            b = p4;
            c2 = p3;
            d = p2;
        }
        boolean nx = Math.abs(n[0]) > 0.5F, ny = Math.abs(n[1]) > 0.5F;
        vertexTex(p, buf, sprite, a, nx, ny, n, rgb, light, overlay);
        vertexTex(p, buf, sprite, b, nx, ny, n, rgb, light, overlay);
        vertexTex(p, buf, sprite, c2, nx, ny, n, rgb, light, overlay);
        vertexTex(p, buf, sprite, d, nx, ny, n, rgb, light, overlay);
    }

    private static float[] sub(float[] a, float[] b) {
        return new float[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static float[] cross(float[] a, float[] b) {
        return new float[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static void vertexTex(PoseStack.Pose p, VertexConsumer buf, TextureAtlasSprite sprite,
                                  float[] v, boolean nx, boolean ny, float[] n, float[] rgb, int light, int overlay) {
        // 法线沿 X：u=z, v=y；沿 Y：u=x, v=z；沿 Z：u=x, v=y
        float u, vv;
        if (nx) {
            u = v[2];
            vv = v[1];
        } else if (ny) {
            u = v[0];
            vv = v[2];
        } else {
            u = v[0];
            vv = v[1];
        }
        // getU/getV 接收 0..16 像素坐标（内部除以 16），方块坐标 0..1 需先乘 16
        buf.vertex(p.pose(), v[0], v[1], v[2])
                .color(rgb[0], rgb[1], rgb[2], 1.0F)
                .uv(sprite.getU(u * 16.0), sprite.getV(vv * 16.0))
                .overlayCoords(overlay)
                .uv2(light)
                .normal(p.normal(), n[0], n[1], n[2])
                .endVertex();
    }
}
