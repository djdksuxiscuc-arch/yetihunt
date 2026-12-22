package com.example.yetihunt.network;

import com.example.yetihunt.item.DroneControllerItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Клиент -> сервер: ПКМ пультом во время полёта (выйти из режима камеры). */
public class DroneActionPacket {
    public DroneActionPacket() {}

    public static void encode(DroneActionPacket m, FriendlyByteBuf buf) {}

    public static DroneActionPacket decode(FriendlyByteBuf buf) {
        return new DroneActionPacket();
    }

    public static void handle(DroneActionPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && DroneControllerItem.holdsController(player)) {
                DroneControllerItem.activate(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
