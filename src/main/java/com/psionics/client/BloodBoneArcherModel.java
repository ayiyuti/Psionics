package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.BloodBoneArcherEntity;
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
 * 血骨射手模型：原版骷髅比例的瘦高骨架——8x8 头、细躯干、2x12 细长四肢，
 * 躯干前挂三根肋骨、背后一根脊椎。64x64 贴图。
 */
public class BloodBoneArcherModel extends HierarchicalModel<BloodBoneArcherEntity> {
    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    new ResourceLocation(GoldWorks.MODID, "blood_bone_archer"), "main");
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public BloodBoneArcherModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.leftLeg = root.getChild("left_leg");
        this.rightLeg = root.getChild("right_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        // 头：8x8x8（原版比例）
        part.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // 细躯干：8x12x4
        part.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                        // 三根肋骨：6x1x1，从胸前突出
                        .texOffs(0, 60).addBox(-3.0F, 2.0F, -3.0F, 6.0F, 1.0F, 1.0F)
                        .texOffs(0, 62).addBox(-3.0F, 4.0F, -3.0F, 6.0F, 1.0F, 1.0F)
                        .texOffs(14, 60).addBox(-3.0F, 6.0F, -3.0F, 6.0F, 1.0F, 1.0F)
                        // 脊椎：2x11x1，背后突出
                        .texOffs(16, 44).addBox(-1.0F, 1.0F, 2.0F, 2.0F, 11.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // 双臂：2x12x2
        part.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(48, 16).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        part.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(56, 16).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        // 双腿：2x12x2
        part.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F),
                PartPose.offset(2.0F, 12.0F, 0.0F));
        part.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(8, 40).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F),
                PartPose.offset(-2.0F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(BloodBoneArcherEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        this.head.xRot = headPitch * ((float) Math.PI / 180F);
        // 走路摆腿
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.0F * limbSwingAmount;
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.0F * limbSwingAmount;
        // 拉弓姿势：攻击时双臂前平举
        float attack = entity.getAttackAnim(0.0F);
        if (attack > 0.0F) {
            this.rightArm.yRot = -0.4F;
            this.rightArm.xRot = -1.4F;
            this.leftArm.xRot = -1.4F;
            this.leftArm.yRot = 0.4F;
        } else {
            this.leftArm.xRot = Mth.cos(limbSwing * 0.6662F) * 1.0F * limbSwingAmount * 0.6F;
            this.rightArm.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.0F * limbSwingAmount * 0.6F;
            this.leftArm.yRot = 0.0F;
            this.rightArm.yRot = 0.0F;
        }
    }
}
