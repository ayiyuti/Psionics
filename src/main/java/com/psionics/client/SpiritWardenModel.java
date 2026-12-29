package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.SpiritWardenEntity;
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
 * 灵卫模型（重制）：石质守卫——头顶石冠、肩甲、石拳、
 * 束腰石带，胸口嵌呼吸发光的灵能核。
 */
public class SpiritWardenModel extends HierarchicalModel<SpiritWardenEntity> {
    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    new ResourceLocation(GoldWorks.MODID, "spirit_warden"), "main");
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftLeg;
    private final ModelPart rightLeg;

    public SpiritWardenModel(ModelPart root) {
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
        // 头 + 一圈石冠
        part.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                        .texOffs(0, 16).addBox(-5.0F, -9.5F, -5.0F, 10.0F, 2.0F, 10.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // 躯干 + 灵能核 + 束腰石带
        part.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 28).addBox(-4.0F, 0.0F, -2.5F, 8.0F, 12.0F, 5.0F)
                        .texOffs(26, 28).addBox(-1.5F, 3.5F, -3.5F, 3.0F, 3.0F, 1.0F)
                        .texOffs(34, 28).addBox(-4.5F, 9.0F, -3.0F, 9.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        // 臂：肩甲 + 臂 + 石拳
        part.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 46).addBox(-1.5F, -2.0F, -2.5F, 3.0F, 3.0F, 5.0F)
                        .texOffs(32, 40).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 10.0F, 3.0F)
                        .texOffs(0, 55).addBox(-2.0F, 11.0F, -2.0F, 4.0F, 3.0F, 4.0F),
                PartPose.offset(6.0F, 13.0F, 0.0F));
        part.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(16, 46).addBox(-1.5F, -2.0F, -2.5F, 3.0F, 3.0F, 5.0F)
                        .texOffs(44, 40).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 10.0F, 3.0F)
                        .texOffs(16, 55).addBox(-2.0F, 11.0F, -2.0F, 4.0F, 3.0F, 4.0F),
                PartPose.offset(-6.0F, 13.0F, 0.0F));
        // 腿
        part.addOrReplaceChild("left_leg", CubeListBuilder.create()
                        .texOffs(48, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(2.5F, 24.0F, 0.0F));
        part.addOrReplaceChild("right_leg", CubeListBuilder.create()
                        .texOffs(48, 32).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-2.5F, 24.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(SpiritWardenEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        // 四肢行走摆动
        float stride = limbSwingAmount * 0.9F;
        this.leftLeg.xRot = Mth.cos(limbSwing * 0.6662F) * stride;
        this.rightLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * stride;
        this.leftArm.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * stride * 0.7F;
        this.rightArm.xRot = Mth.cos(limbSwing * 0.6662F) * stride * 0.7F;
        // 攻击挥臂
        float attack = entity.getAttackAnim(0.0F);
        if (attack > 0.0F) {
            this.rightArm.xRot = -attack * 1.8F;
        }
        // 头部朝向
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        this.head.xRot = headPitch * ((float) Math.PI / 180F);
        // 灵能核呼吸：胸口缓慢起伏
        this.body.zRot = Mth.sin(ageInTicks * 0.08F) * 0.02F;
        this.body.x = Mth.sin(ageInTicks * 0.08F) * 0.2F;
    }
}
