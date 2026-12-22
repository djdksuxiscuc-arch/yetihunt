package com.example.yetihunt.network;

import com.example.yetihunt.entity.DroneEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Клиент -> сервер: нажатые клавиши управления дроном (каждый тик). */
public class DroneInputPacket {
    private final int droneId;
    private final float forward;
    private final float strafe;
    private final float vertical;
    private final boolean sprint;

    public DroneInputPacket(int droneId, float forward, float strafe, float vertical, boolean sprint) {
        this.droneId = droneId;
        this.forward = forward;
        this.strafe = strafe;
        this.vertical = vertical;
        this.sprint = sprint;
    }

    public static void encode(DroneInputPacket m, FriendlyByteBuf buf) {
        buf.writeInt(m.droneId);
        buf.writeFloat(m.forward);
        buf.writeFloat(m.strafe);
        buf.writeFloat(m.vertical);
        buf.writeBoolean(m.sprint);
    }

    public static DroneInputPacket decode(FriendlyByteBuf buf) {
        return new DroneInputPacket(buf.readInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readBoolean());
    }

    public static void handle(DroneInputPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.level().getEntity(m.droneId) instanceof DroneEntity drone
                    && drone.isPilot(player)) {
                drone.setInput(m.forward, m.strafe, m.vertical, m.sprint);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
