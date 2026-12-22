package com.example.yetihunt.registry;

import com.example.yetihunt.YetiHunt;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, YetiHunt.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.yetihunt"))
                    .icon(() -> new ItemStack(ModItems.RIFLE.get()))
                    .displayItems((params, out) -> {
                        out.accept(ModItems.RIFLE.get());
                        out.accept(ModItems.BULLET.get());
                        out.accept(ModItems.BEAR_TRAP.get());
                        out.accept(ModItems.MEDKIT.get());
                        out.accept(ModItems.DRONE.get());
                        out.accept(ModItems.DRONE_CONTROLLER.get());
                        out.accept(ModItems.BATTERY.get());
                        out.accept(ModItems.IDOL.get());
                    })
                    .build());
}
