package com.example.yetihunt;

import com.example.yetihunt.registry.ModBlocks;
import com.example.yetihunt.registry.ModEntities;
import com.example.yetihunt.registry.ModItems;
import com.example.yetihunt.registry.ModTabs;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(YetiHunt.MODID)
public class YetiHunt {
    public static final String MODID = "yetihunt";

    public YetiHunt() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(bus);
        ModItems.ITEMS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModTabs.TABS.register(bus);
    }
}
