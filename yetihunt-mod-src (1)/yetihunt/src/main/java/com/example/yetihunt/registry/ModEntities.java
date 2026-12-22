package com.example.yetihunt.registry;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.entity.DroneEntity;
import com.example.yetihunt.entity.YetiEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, YetiHunt.MODID);

    public static final RegistryObject<EntityType<YetiEntity>> YETI = ENTITIES.register("yeti",
            () -> EntityType.Builder.of(YetiEntity::new, MobCategory.MISC)
                    .sized(1.2F, 2.8F)
                    .clientTrackingRange(12)
                    .build(YetiHunt.MODID + ":yeti"));

    public static final RegistryObject<EntityType<DroneEntity>> DRONE = ENTITIES.register("drone",
            () -> EntityType.Builder.<DroneEntity>of(DroneEntity::new, MobCategory.MISC)
                    .sized(0.9F, 0.3F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(YetiHunt.MODID + ":drone"));
}
