package com.example.yetihunt.client;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.entity.YetiEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** Светящиеся глаза (видны в темноте). */
public class YetiEyesLayer extends EyesLayer<YetiEntity, YetiModel> {
    private static final RenderType EYES =
            RenderType.eyes(new ResourceLocation(YetiHunt.MODID, "textures/entity/yeti_eyes.png"));

    public YetiEyesLayer(RenderLayerParent<YetiEntity, YetiModel> parent) {
        super(parent);
    }

    @Override
    public RenderType renderType() {
        return EYES;
    }
}
