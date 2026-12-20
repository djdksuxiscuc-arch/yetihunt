package com.example.yetihunt.events;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.entity.YetiEntity;
import com.example.yetihunt.registry.ModEntities;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = YetiHunt.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModBusEvents {
    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.YETI.get(), YetiEntity.createAttributes().build());
    }
}
