package com.example.yetihunt.client;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.entity.YetiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Временная модель: увеличенный гуманоид с белой шерстью. Потом можно заменить на свою. */
public class YetiRenderer extends HumanoidMobRenderer<YetiEntity, HumanoidModel<YetiEntity>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(YetiHunt.MODID, "textures/entity/yeti.png");

    public YetiRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<YetiEntity>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 0.8F);
    }

    @Override
    protected void scale(YetiEntity yeti, PoseStack stack, float partialTick) {
        stack.scale(1.55F, 1.55F, 1.55F);
    }

    @Override
    public ResourceLocation getTextureLocation(YetiEntity yeti) {
        return TEXTURE;
    }
}
