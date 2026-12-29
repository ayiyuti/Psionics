package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.SpiritDeerEntity;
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
 * 灵鹿模型（重制）：前胸后臀两段躯干、前倾脖颈、分叉发光鹿角、
 * 耳朵与短尾，四条细腿带深色蹄。
 */
public class SpiritDeerModel extends HierarchicalModel<SpiritDeerEntity> {
    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    new ResourceLocation(GoldWorks.MODID, "spirit_deer"), "main");
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart legFL;
    private final ModelPart legFR;
    private final ModelPart legBL;
    private final ModelPart legBR;
    private final ModelPart tail;

    public SpiritDeerModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.legFL = root.getChild("leg_fl");
        this.legFR = root.getChild("leg_fr");
        this.legBL = root.getChild("leg_bl");
        this.legBR = root.getChild("leg_br");
        this.tail = body.getChild("tail");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        // 躯干：前胸 7x7x9 + 后臀 6x6x8
        part.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -7.0F, -4.0F, 7.0F, 7.0F, 9.0F)
                        .texOffs(0, 18).addBox(-3.0F, -6.0F, -11.0F, 6.0F, 6.0F, 8.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        // 短尾：挂在后臀末端，可独立摆动
        part.getChild("body").addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(32, 40).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, -3.0F, -11.0F));
        // 前倾脖颈
        part.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(30, 18).addBox(-1.5F, -6.0F, -1.5F, 3.0F, 6.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 11.0F, -3.0F, -0.7F, 0.0F, 0.0F));
        // 头 + 吻部 + 耳朵
        part.getChild("neck").addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(42, 18).addBox(-2.5F, -2.5F, -5.0F, 5.0F, 5.0F, 5.0F)
                        .texOffs(0, 33).addBox(-1.5F, 0.5F, -7.0F, 3.0F, 2.0F, 2.0F)
                        .texOffs(10, 33).addBox(-3.5F, -2.5F, -1.5F, 1.0F, 2.0F, 1.0F)
                        .texOffs(14, 33).addBox(2.5F, -2.5F, -1.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -6.0F, -1.5F));
        // 分叉鹿角：主枝 + 前伸小枝
        part.getChild("neck").getChild("head").addOrReplaceChild("antler_l", CubeListBuilder.create()
                        .texOffs(18, 33).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                        .texOffs(22, 33).addBox(-0.5F, -3.5F, -3.0F, 1.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(-1.5F, -2.5F, -1.0F, 0.0F, 0.0F, 0.45F));
        part.getChild("neck").getChild("head").addOrReplaceChild("antler_r", CubeListBuilder.create()
                        .texOffs(30, 33).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F)
                        .texOffs(34, 33).addBox(-0.5F, -3.5F, -3.0F, 1.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(1.5F, -2.5F, -1.0F, 0.0F, 0.0F, -0.45F));
        // 四条细腿
        part.addOrReplaceChild("leg_fl", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F),
                PartPose.offset(2.5F, 15.0F, 3.0F));
        part.addOrReplaceChild("leg_fr", CubeListBuilder.create()
                        .texOffs(8, 40).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F),
                PartPose.offset(-2.5F, 15.0F, 3.0F));
        part.addOrReplaceChild("leg_bl", CubeListBuilder.create()
                        .texOffs(16, 40).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F),
                PartPose.offset(2.5F, 15.0F, -6.0F));
        part.addOrReplaceChild("leg_br", CubeListBuilder.create()
                        .texOffs(24, 40).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F),
                PartPose.offset(-2.5F, 15.0F, -6.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(SpiritDeerEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        // 四腿对侧交替行走
        float stride = limbSwingAmount * 0.8F;
        this.legFL.xRot = Mth.cos(limbSwing * 0.6662F) * stride;
        this.legBR.xRot = Mth.cos(limbSwing * 0.6662F) * stride;
        this.legFR.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * stride;
        this.legBL.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * stride;
        // 脖颈转向 + 头部俯仰
        this.neck.yRot = netHeadYaw * ((float) Math.PI / 180F) * 0.7F;
        this.head.xRot = headPitch * ((float) Math.PI / 180F);
        // 走路时躯干轻微起伏
        this.body.y = 14.0F + Mth.abs(Mth.cos(limbSwing * 0.6662F)) * 0.6F * limbSwingAmount
                + Mth.sin(ageInTicks * 0.1F) * 0.15F;
        // 短尾轻摆
        this.tail.yRot = Mth.sin(ageInTicks * 0.15F) * 0.3F;
        // 鹿角呼吸微光（轻微外张）
        float glow = Mth.sin(ageInTicks * 0.08F) * 0.05F;
        this.head.getChild("antler_l").zRot = 0.45F + glow;
        this.head.getChild("antler_r").zRot = -0.45F - glow;
    }
}
