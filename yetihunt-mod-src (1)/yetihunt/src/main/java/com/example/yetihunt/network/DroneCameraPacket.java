package com.example.yetihunt.network;

import com.example.yetihunt.client.ClientDroneState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Сервер -> клиент: включить/выключить камеру дрона. */
public class DroneCameraPacket {
    private final boolean on;
    private final int droneId;

    public DroneCameraPacket(boolean on, int droneId) {
        this.on = on;
        this.droneId = droneId;
    }

    public static void encode(DroneCameraPacket m, FriendlyByteBuf buf) {
        buf.writeBoolean(m.on);
        buf.writeInt(m.droneId);
    }

    public static DroneCameraPacket decode(FriendlyByteBuf buf) {
        return new DroneCameraPacket(buf.readBoolean(), buf.readInt());
    }

    public static void handle(DroneCameraPacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientDroneState.setCamera(m.on, m.droneId)));
        ctx.get().setPacketHandled(true);
    }
}
