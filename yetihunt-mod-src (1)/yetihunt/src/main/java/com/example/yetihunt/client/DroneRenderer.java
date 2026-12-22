package com.example.yetihunt.client;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.entity.DroneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class DroneRenderer extends EntityRenderer<DroneEntity> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(YetiHunt.MODID, "textures/entity/drone.png");
    private final DroneModel model;

    public DroneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new DroneModel(ctx.bakeLayer(DroneModel.LAYER));
        this.shadowRadius = 0.3F;
    }

    @Override
    public void render(DroneEntity drone, float entityYaw, float partialTick, PoseStack stack,
                       MultiBufferSource buffer, int light) {
        stack.pushPose();
        float yaw = Mth.rotLerp(partialTick, drone.yRotO, drone.getYRot());
        stack.translate(0.0D, Math.sin((drone.tickCount + partialTick) * 0.2D) * 0.012D, 0.0D);
        stack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        stack.scale(-1.0F, -1.0F, 1.0F);
        stack.translate(0.0D, -1.501D, 0.0D);
        model.setupAnim(drone, 0.0F, 0.0F, drone.tickCount + partialTick, 0.0F, 0.0F);
        VertexConsumer vc = buffer.getBuffer(model.renderType(TEXTURE));
        model.renderToBuffer(stack, vc, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        stack.popPose();
        super.render(drone, entityYaw, partialTick, stack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(DroneEntity drone) {
        return TEXTURE;
    }
}
