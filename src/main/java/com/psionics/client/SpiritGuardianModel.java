package com.psionics.client;

import com.psionics.entity.SpiritGuardianEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 灵纹守卫模型：石像风格——躯干、头、两条外张的悬浮手臂、底部石座。
 */
public class SpiritGuardianModel extends HierarchicalModel<SpiritGuardianEntity> {
    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    new net.minecraft.resources.ResourceLocation(com.psionics.GoldWorks.MODID, "spirit_guardian"),
                    "main");
    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;

    public SpiritGuardianModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.leftArm = root.getChild("left_arm");
        this.rightArm = root.getChild("right_arm");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();

        // 躯干：10x12x6，占世界坐标 y0..y12
        part.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -24.0F, -3.0F, 10.0F, 12.0F, 6.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        // 头：8x8x8，坐在躯干顶上
        part.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        // 左臂：4x10x4，向外张开一点
        part.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(32, 20).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F),
                PartPose.offsetAndRotation(6.5F, 13.0F, 0.0F, 0.0F, 0.0F, 0.15F));
        // 右臂
        part.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(48, 20).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F),
                PartPose.offsetAndRotation(-6.5F, 13.0F, 0.0F, 0.0F, 0.0F, -0.15F));
        // 底部石座：12x4x8
        part.addOrReplaceChild("base", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-6.0F, -4.0F, -4.0F, 12.0F, 4.0F, 8.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(SpiritGuardianEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        // 头跟随视线
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        this.head.xRot = headPitch * ((float) Math.PI / 180F);
        // 手臂缓慢悬浮摆动
        float bob = ageInTicks * 0.03F;
        this.leftArm.x = 6.5F;
        this.rightArm.x = -6.5F;
        this.leftArm.y = 13.0F + Mth.sin(bob) * 0.6F;
        this.rightArm.y = 13.0F + Mth.sin(bob + (float) Math.PI) * 0.6F;
        // 攻击时手臂前挥
        float attack = entity.getAttackAnim(0.0F);
        if (attack > 0.0F) {
            this.leftArm.xRot = -attack * 1.6F;
            this.rightArm.xRot = -attack * 1.6F;
        } else {
            this.leftArm.xRot = 0.0F;
            this.rightArm.xRot = 0.0F;
        }
    }
}
