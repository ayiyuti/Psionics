package com.psionics.client;

import com.psionics.GoldWorks;
import com.psionics.entity.BloodWispEntity;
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
 * 血雾妖模型：血色核心 + 四条下垂触须，整体悬浮轻晃。
 */
public class BloodWispModel extends HierarchicalModel<BloodWispEntity> {
    public static final net.minecraft.client.model.geom.ModelLayerLocation LAYER =
            new net.minecraft.client.model.geom.ModelLayerLocation(
                    new ResourceLocation(GoldWorks.MODID, "blood_wisp"), "main");
    private final ModelPart root;
    private final ModelPart core;
    private final ModelPart tendrilA;
    private final ModelPart tendrilB;
    private final ModelPart tendrilC;
    private final ModelPart tendrilD;

    public BloodWispModel(ModelPart root) {
        this.root = root;
        this.core = root.getChild("core");
        this.tendrilA = root.getChild("tendril_a");
        this.tendrilB = root.getChild("tendril_b");
        this.tendrilC = root.getChild("tendril_c");
        this.tendrilD = root.getChild("tendril_d");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        // 核心：6x6x6
        part.addOrReplaceChild("core", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F),
                PartPose.offset(0.0F, 8.0F, 0.0F));
        // 四条触须：1x4x1，挂在核心四角下方
        part.addOrReplaceChild("tendril_a", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offset(2.0F, 11.0F, 2.0F));
        part.addOrReplaceChild("tendril_b", CubeListBuilder.create()
                        .texOffs(4, 14).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offset(-2.0F, 11.0F, 2.0F));
        part.addOrReplaceChild("tendril_c", CubeListBuilder.create()
                        .texOffs(8, 14).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offset(2.0F, 11.0F, -2.0F));
        part.addOrReplaceChild("tendril_d", CubeListBuilder.create()
                        .texOffs(12, 14).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 4.0F, 1.0F),
                PartPose.offset(-2.0F, 11.0F, -2.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(BloodWispEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        // 核心悬浮轻晃，触须波浪摆动
        float bob = Mth.sin(ageInTicks * 0.15F) * 0.6F;
        this.core.y = 8.0F + bob;
        this.tendrilA.y = 11.0F + bob + Mth.sin(ageInTicks * 0.2F) * 0.4F;
        this.tendrilB.y = 11.0F + bob + Mth.sin(ageInTicks * 0.2F + 1.5F) * 0.4F;
        this.tendrilC.y = 11.0F + bob + Mth.sin(ageInTicks * 0.2F + 3.0F) * 0.4F;
        this.tendrilD.y = 11.0F + bob + Mth.sin(ageInTicks * 0.2F + 4.5F) * 0.4F;
        // 自爆引信阶段：核心发抖
        if (entity.isAggressive()) {
            this.core.x = (ageInTicks % 2.0F < 1.0F) ? 0.15F : -0.15F;
        } else {
            this.core.x = 0.0F;
        }
    }
}
