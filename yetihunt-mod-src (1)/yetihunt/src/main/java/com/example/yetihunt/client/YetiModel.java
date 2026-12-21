package com.example.yetihunt.client;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.entity.YetiEntity;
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
import net.minecraft.util.Mth;

/** Своя модель йети: сутулое тело, длинные руки, рога, клыки. Текстура 128x128. */
public class YetiModel extends EntityModel<YetiEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(YetiHunt.MODID, "yeti"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public YetiModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-11.0F, 0.0F, -6.0F, 22.0F, 17.0F, 12.0F),
                PartPose.offset(0.0F, -7.0F, 0.0F));

        root.addOrReplaceChild("hump",
                CubeListBuilder.create().texOffs(72, 29)
                        .addBox(-8.0F, 0.0F, 2.0F, 16.0F, 11.0F, 6.0F),
                PartPose.offset(0.0F, -8.0F, 0.0F));

        root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 29).addBox(-6.0F, -9.0F, -5.0F, 12.0F, 9.0F, 10.0F)
                        .texOffs(40, 62).addBox(-5.0F, -7.0F, -6.0F, 10.0F, 6.0F, 1.0F)
                        .texOffs(106, 62).addBox(-3.0F, -4.0F, -8.0F, 6.0F, 3.0F, 2.0F)
                        .texOffs(62, 62).addBox(-3.0F, -1.0F, -8.0F, 6.0F, 2.0F, 4.0F)
                        .texOffs(44, 74).addBox(-2.5F, -1.0F, -8.3F, 1.0F, 2.0F, 1.0F)
                        .texOffs(44, 74).addBox(1.5F, -1.0F, -8.3F, 1.0F, 2.0F, 1.0F)
                        .texOffs(0, 62).addBox(-6.0F, 0.0F, -5.0F, 12.0F, 4.0F, 8.0F)
                        .texOffs(82, 62).addBox(-5.0F, 4.0F, -4.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(82, 62).addBox(-1.5F, 4.0F, -4.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(82, 62).addBox(2.0F, 4.0F, -4.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(26, 74).addBox(-8.0F, -7.0F, -1.0F, 2.0F, 3.0F, 1.0F)
                        .texOffs(26, 74).addBox(6.0F, -7.0F, -1.0F, 2.0F, 3.0F, 1.0F)
                        .texOffs(0, 74).addBox(-10.0F, -8.0F, -3.0F, 4.0F, 2.0F, 3.0F)
                        .texOffs(14, 74).addBox(-12.0F, -10.0F, -3.0F, 3.0F, 2.0F, 3.0F)
                        .texOffs(94, 62).addBox(-13.0F, -13.0F, -3.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(32, 74).addBox(-13.0F, -15.0F, -2.5F, 2.0F, 2.0F, 2.0F)
                        .texOffs(0, 74).addBox(6.0F, -8.0F, -3.0F, 4.0F, 2.0F, 3.0F)
                        .texOffs(14, 74).addBox(9.0F, -10.0F, -3.0F, 3.0F, 2.0F, 3.0F)
                        .texOffs(94, 62).addBox(10.0F, -13.0F, -3.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(32, 74).addBox(11.0F, -15.0F, -2.5F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, -8.5F, -2.0F));

        root.addOrReplaceChild("right_arm", arm(), PartPose.offset(-13.5F, -5.0F, 0.0F));
        root.addOrReplaceChild("left_arm", arm(), PartPose.offset(13.5F, -5.0F, 0.0F));
        root.addOrReplaceChild("right_leg", leg(), PartPose.offset(-4.5F, 9.0F, 0.0F));
        root.addOrReplaceChild("left_leg", leg(), PartPose.offset(4.5F, 9.0F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    private static CubeListBuilder arm() {
        return CubeListBuilder.create()
                .texOffs(68, 0).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 17.0F, 7.0F)
                .texOffs(0, 48).addBox(-4.5F, -1.5F, -4.5F, 9.0F, 5.0F, 9.0F)
                .texOffs(76, 48).addBox(-4.0F, 17.0F, -4.0F, 8.0F, 5.0F, 8.0F)
                .texOffs(40, 74).addBox(-3.5F, 22.0F, -4.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(40, 74).addBox(-0.5F, 22.0F, -4.0F, 1.0F, 3.0F, 1.0F)
                .texOffs(40, 74).addBox(2.5F, 22.0F, -4.0F, 1.0F, 3.0F, 1.0F);
    }

    private static CubeListBuilder leg() {
        return CubeListBuilder.create()
                .texOffs(44, 29).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 12.0F, 7.0F)
                .texOffs(36, 48).addBox(-4.5F, 12.0F, -7.0F, 9.0F, 3.0F, 11.0F)
                .texOffs(48, 74).addBox(-4.0F, 12.5F, -8.0F, 2.0F, 2.0F, 1.0F)
                .texOffs(48, 74).addBox(-1.0F, 12.5F, -8.0F, 2.0F, 2.0F, 1.0F)
                .texOffs(48, 74).addBox(2.0F, 12.5F, -8.0F, 2.0F, 2.0F, 1.0F);
    }

    @Override
    public void setupAnim(YetiEntity yeti, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float rad = (float) Math.PI / 180.0F;
        head.yRot = Mth.clamp(netHeadYaw, -50.0F, 50.0F) * rad;
        head.xRot = Mth.clamp(headPitch, -30.0F, 30.0F) * rad;

        float swing = limbSwing * 0.6F;
        rightLeg.xRot = Mth.cos(swing) * 1.1F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(swing + (float) Math.PI) * 1.1F * limbSwingAmount;
        rightArm.xRot = Mth.cos(swing + (float) Math.PI) * 0.7F * limbSwingAmount;
        leftArm.xRot = Mth.cos(swing) * 0.7F * limbSwingAmount;

        float sway = Mth.cos(ageInTicks * 0.08F) * 0.04F;
        rightArm.zRot = 0.05F + sway;
        leftArm.zRot = -0.05F - sway;

        if (this.attackTime > 0.0F) {
            float s = Mth.sin(this.attackTime * (float) Math.PI);
            rightArm.xRot = -2.0F * s;
            leftArm.xRot = -2.0F * s;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
