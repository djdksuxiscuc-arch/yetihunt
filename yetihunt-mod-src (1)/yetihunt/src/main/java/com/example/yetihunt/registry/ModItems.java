package com.example.yetihunt.registry;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.item.DroneControllerItem;
import com.example.yetihunt.item.DroneItem;
import com.example.yetihunt.item.MedkitItem;
import com.example.yetihunt.item.RifleItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, YetiHunt.MODID);

    public static final RegistryObject<Item> RIFLE = ITEMS.register("rifle",
            () -> new RifleItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BULLET = ITEMS.register("rifle_bullet",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BEAR_TRAP = ITEMS.register("bear_trap",
            () -> new BlockItem(ModBlocks.BEAR_TRAP.get(), new Item.Properties()));
    public static final RegistryObject<Item> MEDKIT = ITEMS.register("medkit",
            () -> new MedkitItem(new Item.Properties().stacksTo(4)));
    public static final RegistryObject<Item> DRONE = ITEMS.register("drone",
            () -> new DroneItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> DRONE_CONTROLLER = ITEMS.register("drone_controller",
            () -> new DroneControllerItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BATTERY = ITEMS.register("battery",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> IDOL = ITEMS.register("ancient_idol",
            () -> new BlockItem(ModBlocks.IDOL.get(), new Item.Properties()));
}
