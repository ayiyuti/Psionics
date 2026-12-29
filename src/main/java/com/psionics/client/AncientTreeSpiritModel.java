package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.AncientTreeSpiritEntity;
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
 * 古树之灵模型（重制）：粗壮树干带苔藓环与树皮棱、树冠头
 * 顶双叶丛、正面发光双眼、枝状长臂带枝指、三条盘根腿。
 */
public class AncientTreeSpiritModel extends HierarchicalModel<AncientTreeSpiritEntity> {
    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    new ResourceLocation(GoldWorks.MODID, "ancient_tree_spirit"), "main");
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart rootA;
    private final ModelPart rootB;
    private final ModelPart rootC;

    public AncientTreeSpiritModel(ModelPart root) {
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
        // 树干躯干 + 苔藓环 + 正面树皮棱
        part.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.0F, -20.0F, -5.0F, 14.0F, 20.0F, 10.0F)
                        .texOffs(0, 30).addBox(-7.5F, -4.0F, -5.5F, 15.0F, 3.0F, 11.0F)
                        .texOffs(52, 30).addBox(-1.0F, -16.0F, -5.5F, 2.0F, 12.0F, 1.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));
        // 树冠头 + 顶部双叶丛 + 发光双眼
        part.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 44).addBox(-7.0F, -8.0F, -7.0F, 14.0F, 8.0F, 14.0F)
                        .texOffs(56, 44).addBox(-7.0F, -11.0F, -7.0F, 6.0F, 4.0F, 6.0F)
                        .texOffs(56, 54).addBox(1.0F, -11.0F, 1.0F, 6.0F, 4.0F, 6.0F)
                        .texOffs(80, 44).addBox(-5.0F, -5.0F, -7.5F, 3.0F, 2.0F, 1.0F)
                        .texOffs(88, 44).addBox(2.0F, -5.0F, -7.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        // 枝状长臂 + 枝指
        part.addOrReplaceChild("left_arm", CubeListBuilder.create()
                        .texOffs(0, 66).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 14.0F, 4.0F)
                        .texOffs(32, 66).addBox(-2.0F, 10.0F, -2.0F, 1.0F, 4.0F, 1.0F)
                        .texOffs(36, 66).addBox(1.0F, 10.0F, -2.0F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(9.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.25F));
        part.addOrReplaceChild("right_arm", CubeListBuilder.create()
                        .texOffs(16, 66).addBox(-2.0F, -4.0F, -2.0F, 4.0F, 14.0F, 4.0F)
                        .texOffs(40, 66).addBox(-2.0F, 10.0F, -2.0F, 1.0F, 4.0F, 1.0F)
                        .texOffs(44, 66).addBox(1.0F, 10.0F, -2.0F, 1.0F, 4.0F, 1.0F),
                PartPose.offsetAndRotation(-9.0F, 10.0F, 0.0F, 0.0F, 0.0F, -0.25F));
        // 三条盘根腿
        part.addOrReplaceChild("root_a", CubeListBuilder.create()
                        .texOffs(48, 66).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 6.0F, 5.0F),
                PartPose.offset(5.0F, 24.0F, 3.0F));
        part.addOrReplaceChild("root_b", CubeListBuilder.create()
                        .texOffs(68, 66).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 6.0F, 5.0F),
                PartPose.offset(-5.0F, 24.0F, 3.0F));
        part.addOrReplaceChild("root_c", CubeListBuilder.create()
                        .texOffs(48, 77).addBox(-2.5F, -6.0F, -2.5F, 5.0F, 6.0F, 5.0F),
                PartPose.offset(0.0F, 24.0F, -4.0F));
        return LayerDefinition.create(mesh, 96, 96);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(AncientTreeSpiritEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        // 手臂缓慢摆动，攻击时挥臂
        float bob = Mth.sin(ageInTicks * 0.1F);
        this.leftArm.xRot = bob * 0.2F;
        this.rightArm.xRot = -bob * 0.2F;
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
