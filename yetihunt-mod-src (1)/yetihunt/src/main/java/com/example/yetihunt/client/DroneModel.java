package com.example.yetihunt.client;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.entity.DroneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/** Модель дрона: корпус, 4 луча, 4 вращающихся винта, подвес камеры спереди. Текстура 64x64. */
public class DroneModel extends EntityModel<DroneEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(YetiHunt.MODID, "drone"), "main");

    private final ModelPart root;
    private final ModelPart[] blades = new ModelPart[4];

    public DroneModel(ModelPart root) {
        this.root = root;
        for (int i = 0; i < 4; i++) blades[i] = root.getChild("blade_" + i);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("frame",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -4.5F, -5.0F, 6.0F, 3.0F, 10.0F)
                        .texOffs(40, 0).addBox(-1.5F, -2.5F, -6.5F, 3.0F, 2.0F, 2.0F)
                        .texOffs(50, 0).addBox(-1.0F, -2.0F, -7.0F, 2.0F, 2.0F, 1.0F)
                        .texOffs(56, 0).addBox(-3.0F, -1.5F, 3.0F, 1.0F, 2.0F, 1.0F)
                        .texOffs(56, 0).addBox(2.0F, -1.5F, 3.0F, 1.0F, 2.0F, 1.0F)
                        .texOffs(32, 0).addBox(-7.04F, -5.5F, -7.54F, 2.0F, 3.0F, 2.0F)
                        .texOffs(32, 0).addBox(5.04F, -5.5F, -7.54F, 2.0F, 3.0F, 2.0F)
                        .texOffs(32, 0).addBox(-7.04F, -5.5F, 5.54F, 2.0F, 3.0F, 2.0F)
                        .texOffs(32, 0).addBox(5.04F, -5.5F, 5.54F, 2.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, 24.0F, 0.0F));

        root.addOrReplaceChild("arm_fr",
                CubeListBuilder.create().texOffs(0, 13).addBox(-5.0F, -0.5F, -1.0F, 5.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(-2.5F, 21.0F, -3.0F, 0.0F, -0.785F, 0.0F));
        root.addOrReplaceChild("arm_fl",
                CubeListBuilder.create().texOffs(0, 13).addBox(0.0F, -0.5F, -1.0F, 5.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(2.5F, 21.0F, -3.0F, 0.0F, 0.785F, 0.0F));
        root.addOrReplaceChild("arm_rr",
                CubeListBuilder.create().texOffs(0, 13).addBox(-5.0F, -0.5F, -1.0F, 5.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(-2.5F, 21.0F, 3.0F, 0.0F, 0.785F, 0.0F));
        root.addOrReplaceChild("arm_rl",
                CubeListBuilder.create().texOffs(0, 13).addBox(0.0F, -0.5F, -1.0F, 5.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(2.5F, 21.0F, 3.0F, 0.0F, -0.785F, 0.0F));
        root.addOrReplaceChild("blade_0",
                CubeListBuilder.create().texOffs(14, 13).addBox(-3.5F, -0.5F, -1.0F, 7.0F, 1.0F, 2.0F),
                PartPose.offset(-6.04F, 18.5F, -6.54F));
        root.addOrReplaceChild("blade_1",
                CubeListBuilder.create().texOffs(14, 13).addBox(-3.5F, -0.5F, -1.0F, 7.0F, 1.0F, 2.0F),
                PartPose.offset(6.04F, 18.5F, -6.54F));
        root.addOrReplaceChild("blade_2",
                CubeListBuilder.create().texOffs(14, 13).addBox(-3.5F, -0.5F, -1.0F, 7.0F, 1.0F, 2.0F),
                PartPose.offset(-6.04F, 18.5F, 6.54F));
        root.addOrReplaceChild("blade_3",
                CubeListBuilder.create().texOffs(14, 13).addBox(-3.5F, -0.5F, -1.0F, 7.0F, 1.0F, 2.0F),
                PartPose.offset(6.04F, 18.5F, 6.54F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(DroneEntity drone, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        for (int i = 0; i < 4; i++) {
            blades[i].yRot = ageInTicks * 1.6F * (i % 2 == 0 ? 1.0F : -1.0F);
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
