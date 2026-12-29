package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.BloodForestMatriarchEntity;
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
 * 血林之母模型：树人——粗壮树干躯干、树冠头（正面发光眼）、两条带枝指的
 * 粗枝手臂、三条盘根腿。96x96 贴图。
 */
public class BloodForestMatriarchModel extends HierarchicalModel<BloodForestMatriarchEntity> {
    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    new ResourceLocation(GoldWorks.MODID, "blood_forest_matriarch"), "main");
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart rootA;
    private final ModelPart rootB;
    private final ModelPart rootC;

    public BloodForestMatriarchModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.rootA = root.getChild("root_a");
        this.rootB = root.getChild("root_b");
        this.rootC = root.getChild("root_c");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        // 树干躯干：14x20x10
        part.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.0F, -20.0F, -5.0F, 14.0F, 20.0F, 10.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        // 树冠头：14x8x14，坐在躯干顶
        part.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-7.0F, -8.0F, -7.0F, 14.0F, 8.0F, 14.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        // 粗枝手臂：4x14x4 + 两根枝指 1x4x1
        part.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 14.0F, 4.0F)
                        .texOffs(76, 0).addBox(-2.0F, 10.0F, -2.0F, 1.0F, 4.0F, 1.0F)
                        .texOffs(80, 0).addBox(1.0F, 10.0F, -2.0F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(9.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.25F));
        part.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(56, 20).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 14.0F, 4.0F)
                        .texOffs(84, 0).addBox(-2.0F, 10.0F, -2.0F, 1.0F, 4.0F, 1.0F)
                        .texOffs(88, 0).addBox(1.0F, 10.0F, -2.0F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(-9.0F, 10.0F, 0.0F, 0.0F, 0.0F, -0.25F));
        // 三条盘根腿：5x6x5
        part.addOrReplaceChild("root_a", CubeListBuilder.create()
                        .texOffs(0, 56).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 6.0F, 5.0F),
                PartPose.offset(5.0F, 24.0F, 3.0F));
        part.addOrReplaceChild("root_b", CubeListBuilder.create()
                        .texOffs(24, 56).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 6.0F, 5.0F),
                PartPose.offset(-5.0F, 24.0F, 3.0F));
        part.addOrReplaceChild("root_c", CubeListBuilder.create()
                        .texOffs(48, 56).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 6.0F, 5.0F),
                PartPose.offset(0.0F, 24.0F, -4.0F));
        return LayerDefinition.create(mesh, 96, 96);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(BloodForestMatriarchEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        // 手臂缓慢摆动，狂暴时摆得更快更猛
        float speed = entity.isAggressive() ? 0.35F : 0.1F;
        float bob = Mth.sin(ageInTicks * speed);
        this.leftArm.xRot = bob * (entity.isAggressive() ? 0.6F : 0.2F);
        this.rightArm.xRot = -bob * (entity.isAggressive() ? 0.6F : 0.2F);
        // 攻击挥臂
        float attack = entity.getAttackAnim(0.0F);
        if (attack > 0.0F) {
            this.leftArm.xRot = -attack * 1.8F;
            this.rightArm.xRot = -attack * 1.8F;
        }
        // 走路时躯干轻微摇晃
        this.body.zRot = Mth.cos(limbSwing * 0.5F) * 0.05F * limbSwingAmount;
        // 树冠轻微上下浮动
        this.head.y = 6.0F + Mth.sin(ageInTicks * 0.08F) * 0.4F;
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        this.head.xRot = headPitch * ((float) Math.PI / 180F);
        // 根腿走路交替摆动
        float stride = limbSwingAmount * 0.5F;
        this.rootA.xRot = Mth.cos(limbSwing * 0.6662F) * stride;
        this.rootB.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * stride;
        this.rootC.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI * 0.5F) * stride;
    }
}
