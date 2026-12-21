package com.example.yetihunt.client;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.entity.YetiEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class YetiRenderer extends MobRenderer<YetiEntity, YetiModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(YetiHunt.MODID, "textures/entity/yeti.png");

    public YetiRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new YetiModel(ctx.bakeLayer(YetiModel.LAYER)), 1.0F);
        this.addLayer(new YetiEyesLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(YetiEntity yeti) {
        return TEXTURE;
    }
}
