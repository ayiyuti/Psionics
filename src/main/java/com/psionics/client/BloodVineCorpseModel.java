package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.BloodVineCorpseEntity;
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
 * 血藤尸模型：佝偻的藤蔓尸躯——低伏躯干、带下颚的头、两条前伸的爪臂、
 * 后腿、背部藤蔓。64x64 贴图。
 */
public class BloodVineCorpseModel extends HierarchicalModel<BloodVineCorpseEntity> {
    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    new ResourceLocation(GoldWorks.MODID, "blood_vine_corpse"), "main");
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart hindLeft;
    private final ModelPart hindRight;
    private final ModelPart vines;
    private final ModelPart body;

    public BloodVineCorpseModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.jaw = root.getChild("jaw");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
        this.hindLeft = root.getChild("hind_left");
        this.hindRight = root.getChild("hind_right");
        this.vines = root.getChild("vines");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        // 佝偻躯干：10x8x6
        part.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -8.0F, -3.0F, 10.0F, 8.0F, 6.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        // 头：7x7x7，埋在躯干前上
        part.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-3.5F, -7.0F, -3.5F, 7.0F, 7.0F, 7.0F),
                PartPose.offset(0.0F, 17.0F, -3.0F));
        // 下颚：7x3x6，挂在头前下方，可张合
        part.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(36, 22).addBox(-3.5F, 0.0F, -6.5F, 7.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 14.0F, 0.5F));
        // 爪臂：3x10x3 + 爪 3x2x3，前伸
        part.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F)
                        .texOffs(12, 20).addBox(-1.5F, 9.0F, -3.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(6.5F, 17.0F, -1.0F, -0.5F, 0.0F, 0.1F));
        part.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(24, 20).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 10.0F, 3.0F)
                        .texOffs(36, 20).addBox(-1.5F, 9.0F, -3.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(-6.5F, 17.0F, -1.0F, -0.5F, 0.0F, -0.1F));
        // 后腿：3x6x5
        part.addOrReplaceChild("hind_left", CubeListBuilder.create()
                        .texOffs(0, 36).addBox(-1.5F, -6.0F, -2.5F, 3.0F, 6.0F, 5.0F),
                PartPose.offset(3.5F, 24.0F, 2.0F));
        part.addOrReplaceChild("hind_right", CubeListBuilder.create()
                        .texOffs(16, 36).addBox(-1.5F, -6.0F, -2.5F, 3.0F, 6.0F, 5.0F),
                PartPose.offset(-3.5F, 24.0F, 2.0F));
        // 背部藤蔓：三根 1x5x1 / 1x6x1
        part.addOrReplaceChild("vines", CubeListBuilder.create()
                        .texOffs(36, 36).addBox(-3.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                        .texOffs(40, 36).addBox(-0.5F, -6.0F, -0.5F, 1.0F, 6.0F, 1.0F)
                        .texOffs(44, 36).addBox(2.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offset(0.0F, 16.0F, 1.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(BloodVineCorpseEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        boolean ambush = entity.isAggressive();
        // 趴伏时整体下沉、头埋低；暴起后抬头
        float sink = ambush ? 0.0F : 4.0F;
        this.body.y = 24.0F + sink;
        this.head.y = 17.0F + sink + (ambush ? 0.0F : 1.0F);
        this.jaw.y = 14.0F + sink;
        this.leftArm.y = 17.0F + sink;
        this.rightArm.y = 17.0F + sink;
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        this.head.xRot = headPitch * ((float) Math.PI / 180F) + (ambush ? 0.0F : 0.5F);
        // 下颚张合：潜伏微张，暴起大张
        this.jaw.xRot = ambush ? 0.5F : 0.15F;
        // 攻击挥爪
        float attack = entity.getAttackAnim(0.0F);
        float swing = ambush ? Mth.sin(ageInTicks * 0.2F) * 0.1F : 0.0F;
        this.leftArm.xRot = -0.5F - attack * 1.8F + swing;
        this.rightArm.xRot = -0.5F - attack * 1.8F - swing;
        // 走路时后腿摆动
        this.hindLeft.xRot = Mth.cos(limbSwing * 0.6662F) * 1.0F * limbSwingAmount;
        this.hindRight.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.0F * limbSwingAmount;
        // 背部藤蔓轻微摇摆
        this.vines.zRot = Mth.sin(ageInTicks * 0.1F) * 0.06F;
    }
}
