package com.example.yetihunt.client;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.registry.ModEntities;
import com.example.yetihunt.registry.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = YetiHunt.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        // анимация выстрела: сразу после выстрела — вспышка (1.0), затем отдача (0.5)
        event.enqueueWork(() -> ItemProperties.register(ModItems.RIFLE.get(),
                new ResourceLocation(YetiHunt.MODID, "recoil"),
                (stack, level, entity, seed) -> {
                    if (entity instanceof Player player) {
                        float c = player.getCooldowns().getCooldownPercent(stack.getItem(), 0.0F);
                        if (c > 0.92F) return 1.0F;
                        if (c > 0.80F) return 0.5F;
                    }
                    return 0.0F;
                }));
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(YetiModel.LAYER, YetiModel::createBodyLayer);
        event.registerLayerDefinition(DroneModel.LAYER, DroneModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.YETI.get(), YetiRenderer::new);
        event.registerEntityRenderer(ModEntities.DRONE.get(), DroneRenderer::new);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("drone_view", new DroneOverlay());
    }
}
