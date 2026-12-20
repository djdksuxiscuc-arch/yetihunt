package com.example.yetihunt.registry;

import com.example.yetihunt.YetiHunt;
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
}
