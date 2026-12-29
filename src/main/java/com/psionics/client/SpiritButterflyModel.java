package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.SpiritButterflyEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 灵蝶模型（重制）：分节躯体 + 小头带触角，上下两对翅膀
 * （上翼大、下翼小），扇动带相位差。
 */
public class SpiritButterflyModel extends HierarchicalModel<SpiritButterflyEntity> {
    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    new ResourceLocation(GoldWorks.MODID, "spirit_butterfly"), "main");
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart wingUL;
    private final ModelPart wingUR;
    private final ModelPart wingLL;
    private final ModelPart wingLR;

    public SpiritButterflyModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.wingUL = body.getChild("wing_ul");
        this.wingUR = body.getChild("wing_ur");
        this.wingLL = body.getChild("wing_ll");
        this.wingLR = body.getChild("wing_lr");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        // 躯体：分节 2x2x6
        part.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        // 头 + 一对触角
        part.getChild("body").addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(20, 0).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(28, 0).addBox(-1.0F, -3.0F, -2.0F, 1.0F, 2.0F, 1.0F)
                        .texOffs(32, 0).addBox(0.0F, -3.0F, -2.0F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -1.0F, -3.0F));
        // 上翼（大）与下翼（小），左右各一对
        part.getChild("body").addOrReplaceChild("wing_ul", CubeListBuilder.create()
                        .texOffs(0, 8).addBox(0.0F, -0.5F, -6.0F, 6.0F, 1.0F, 7.0F),
                PartPose.offset(1.0F, -0.5F, -1.0F));
        part.getChild("body").addOrReplaceChild("wing_ur", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-6.0F, -0.5F, -6.0F, 6.0F, 1.0F, 7.0F),
                PartPose.offset(-1.0F, -0.5F, -1.0F));
        part.getChild("body").addOrReplaceChild("wing_ll", CubeListBuilder.create()
                        .texOffs(0, 24).addBox(0.0F, -0.5F, -1.0F, 4.0F, 1.0F, 5.0F),
                PartPose.offset(1.0F, 0.5F, 2.0F));
        part.getChild("body").addOrReplaceChild("wing_lr", CubeListBuilder.create()
                        .texOffs(18, 24).addBox(-4.0F, -0.5F, -1.0F, 4.0F, 1.0F, 5.0F),
                PartPose.offset(-1.0F, 0.5F, 2.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(SpiritButterflyEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        // 上下翼扇动带相位差，飞行更灵动
        float flapU = Mth.sin(ageInTicks * 0.9F) * 0.75F;
        float flapL = Mth.sin(ageInTicks * 0.9F - 0.6F) * 0.6F;
        this.wingUL.zRot = 0.25F + flapU;
        this.wingUR.zRot = -0.25F - flapU;
        this.wingLL.zRot = 0.15F + flapL;
        this.wingLR.zRot = -0.15F - flapL;
        // 躯体悬浮起伏与轻微摆动
        this.body.y = 8.0F + Mth.sin(ageInTicks * 0.12F) * 0.4F;
        this.body.xRot = Mth.sin(ageInTicks * 0.09F) * 0.08F;
        // 触角轻颤
        this.head.yRot = Mth.sin(ageInTicks * 0.2F) * 0.15F;
    }
}
