package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.SpiritArcherEntity;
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
 * 灵射手模型（重制）：尖顶兜帽 + 帽檐、暗面发光双眼、
 * 长袍下摆外扩、袖口金边，施法时双臂前伸。
 */
public class SpiritArcherModel extends HierarchicalModel<SpiritArcherEntity> {
    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    new ResourceLocation(GoldWorks.MODID, "spirit_archer"), "main");
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public SpiritArcherModel(ModelPart root) {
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
        // 头 + 尖顶兜帽 + 帽檐
        part.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                        .texOffs(32, 0).addBox(-2.0F, -11.0F, -2.0F, 4.0F, 3.0F, 4.0F)
                        .texOffs(0, 16).addBox(-5.0F, -6.5F, -5.0F, 10.0F, 1.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // 长袍躯干 + 外扩下摆
        part.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(40, 0).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                        .texOffs(0, 28).addBox(-5.0F, 10.0F, -3.0F, 10.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        // 臂 + 金边袖口
        part.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(32, 8).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 12.0F, 3.0F)
                        .texOffs(0, 38).addBox(-2.0F, 8.0F, -2.0F, 4.0F, 2.0F, 4.0F),
                PartPose.offset(5.5F, 14.0F, 0.0F));
        part.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(44, 8).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 12.0F, 3.0F)
                        .texOffs(12, 38).addBox(-2.0F, 8.0F, -2.0F, 4.0F, 2.0F, 4.0F),
                PartPose.offset(-5.5F, 14.0F, 0.0F));
        // 腿
        part.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(24, 38).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F),
                PartPose.offset(2.0F, 24.0F, 0.0F));
        part.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(36, 38).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F),
                PartPose.offset(-2.0F, 24.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(SpiritArcherEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        // 腿部行走摆动
        float stride = limbSwingAmount * 0.8F;
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F) * stride;
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * stride;
        // 攻击时双臂前伸施法，平时自然摆动
        float attack = entity.getAttackAnim(0.0F);
        if (attack > 0.0F) {
            this.leftArm.xRot = -attack * 1.6F;
            this.rightArm.xRot = -attack * 1.6F;
        } else {
            this.leftArm.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * stride * 0.6F;
            this.rightArm.xRot = Mth.cos(limbSwing * 0.6662F) * stride * 0.6F;
        }
        // 头部朝向
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        this.head.xRot = headPitch * ((float) Math.PI / 180F);
        // 长袍下摆随步伐轻摆
        this.body.zRot = Mth.cos(limbSwing * 0.6662F) * 0.04F * limbSwingAmount;
    }
}
