package com.example.yetihunt.client;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.entity.DroneEntity;
import com.example.yetihunt.item.DroneControllerItem;
import com.example.yetihunt.network.DroneActionPacket;
import com.example.yetihunt.network.DroneInputPacket;
import com.example.yetihunt.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/** Управление дроном на клиенте: ввод, камера, скрытие обычного интерфейса. */
@Mod.EventBusSubscriber(modid = YetiHunt.MODID, value = Dist.CLIENT)
public class DroneClientEvents {
    private static final Set<String> HIDDEN = Set.of("hotbar", "crosshair", "player_health", "armor_level",
            "food_level", "air_level", "mount_health", "jump_bar", "experience_bar", "item_name");

    /** Тело игрока стоит на месте, а нажатия уходят дрону. */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!ClientDroneState.active) return;
        Input in = event.getInput();
        ClientDroneState.inForward = (in.up ? 1.0F : 0.0F) - (in.down ? 1.0F : 0.0F);
        ClientDroneState.inStrafe = (in.left ? 1.0F : 0.0F) - (in.right ? 1.0F : 0.0F);
        ClientDroneState.inVertical = (in.jumping ? 1.0F : 0.0F) - (in.shiftKeyDown ? 1.0F : 0.0F);
        in.up = false;
        in.down = false;
        in.left = false;
        in.right = false;
        in.forwardImpulse = 0.0F;
        in.leftImpulse = 0.0F;
        in.jumping = false;
        in.shiftKeyDown = false;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!ClientDroneState.active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            ClientDroneState.active = false;
            return;
        }
        Entity e = mc.level.getEntity(ClientDroneState.droneId);
        if (!(e instanceof DroneEntity drone) || drone.isRemoved()) {
            ClientDroneState.reset();
            return;
        }
        if (mc.getCameraEntity() != drone) mc.setCameraEntity(drone);

        // камера дрона смотрит туда же, куда игрок (мышь)
        drone.setYRot(mc.player.getYRot());
        drone.setXRot(mc.player.getXRot());
        drone.yRotO = mc.player.yRotO;
        drone.xRotO = mc.player.xRotO;

        if (!mc.options.keyUse.isDown()) ClientDroneState.useLatch = false;
        ClientDroneState.tickInterference(mc, drone);
        ModNetwork.CHANNEL.sendToServer(new DroneInputPacket(drone.getId(), ClientDroneState.inForward,
                ClientDroneState.inStrafe, ClientDroneState.inVertical, mc.options.keySprint.isDown()));
    }

    /** Во время полёта клавиши мыши не бьют и не ставят блоки; ПКМ пультом — выход. */
    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!ClientDroneState.active) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.isUseItem() && !ClientDroneState.useLatch) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && DroneControllerItem.holdsController(mc.player)) {
                ClientDroneState.useLatch = true;
                ModNetwork.CHANNEL.sendToServer(new DroneActionPacket());
            }
        }
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (ClientDroneState.active) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (ClientDroneState.active) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onOverlayPre(RenderGuiOverlayEvent.Pre event) {
        if (!ClientDroneState.active) return;
        ResourceLocation id = event.getOverlay().id();
        if ("minecraft".equals(id.getNamespace()) && HIDDEN.contains(id.getPath())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientDroneState.active = false;
        ClientDroneState.droneId = -1;
        ClientDroneState.interference = 0.0F;
    }
}
