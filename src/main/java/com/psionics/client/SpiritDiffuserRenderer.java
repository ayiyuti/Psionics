package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.blockentity.SpiritDiffuserBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

/**
 * 灵能扩散核心动态渲染：外面那圈石砖环整体绕中心旋转，
 * 中间悬一颗实心蓝色正方体核心反向慢转。
 * 塞了灵能粉工作时核心呼吸式缩放，灵能粉物品悬在核心上方展示。
 * 注意：方块渲染形状是 INVISIBLE（静态模型不画），所以这里直接调
 * ModelBlockRenderer 画模型，不能用 renderSingleBlock（它查渲染形状会跳过）。
 * 核心立方体也走标准方块模型路径（自绘顶点的贴图路径在部分安卓设备上会红蓝颠倒）。
 */
public class SpiritDiffuserRenderer implements BlockEntityRenderer<SpiritDiffuserBlockEntity> {

    private static final ResourceLocation ORB_MODEL =
            new ResourceLocation(GoldWorks.MODID, "block/spirit_diffuser_orb");

    public SpiritDiffuserRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(SpiritDiffuserBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int light, int overlay) {
        Level level = be.getLevel();
        float time = (level == null ? 0 : level.getGameTime()) + partialTick;
        boolean active = be.getDust() > 0;

        float bob = (float) Math.sin(time * 0.06) * 0.04F;
        float ringAngle = time * 1.2F;      // 石砖环：约 3 秒一圈
        float coreAngle = -time * 2.0F;     // 核心反向转

        // 石砖环：把方块模型整体绕中心 Y 轴旋转画出（绕过渲染形状检查）
        BlockState state = be.getBlockState();
        pose.pushPose();
        pose.translate(0.5, 0.0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(ringAngle));
        pose.translate(-0.5, 0.0, -0.5);
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        BakedModel model = dispatcher.getBlockModelShaper().getBlockModel(state);
        ModelBlockRenderer mbr = dispatcher.getModelRenderer();
        mbr.tesselateBlock(level, model, state, be.getBlockPos(), pose,
                buffer.getBuffer(RenderType.solid()), false, RandomSource.create(),
                state.getSeed(be.getBlockPos()), light, ModelData.EMPTY, RenderType.solid());
        pose.popPose();

        // 蓝色正方体核心：中心悬着，反向旋转 + 上下浮动，工作时呼吸式缩放
        pose.pushPose();
        pose.translate(0.5, 0.5 + bob, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(coreAngle));
        if (active) {
            float breathe = 1.0F + 0.08F * (float) Math.sin(time * 0.15);
            pose.scale(breathe, breathe, breathe);
        }
        pose.translate(-0.5, -0.5, -0.5);
        BakedModel orb = Minecraft.getInstance().getModelManager().getModel(ORB_MODEL);
        mbr.tesselateBlock(level, orb, state, be.getBlockPos(), pose,
                buffer.getBuffer(RenderType.solid()), false, RandomSource.create(),
                state.getSeed(be.getBlockPos()), light, ModelData.EMPTY, RenderType.solid());
        pose.popPose();

        // 塞了灵能粉时，把灵能粉物品显示在核心上方，缓缓旋转浮动
        if (active) {
            ItemStack dustStack = new ItemStack(GoldWorks.SPIRIT_DUST.get());
            pose.pushPose();
            pose.translate(0.5, 0.5 + bob + 0.30, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(-time * 0.8F));
            pose.scale(0.6F, 0.6F, 0.6F);
            Minecraft.getInstance().getItemRenderer().renderStatic(
                    dustStack, ItemDisplayContext.GROUND, light, overlay, pose, buffer, level, 0);
            pose.popPose();
        }
    }
}
