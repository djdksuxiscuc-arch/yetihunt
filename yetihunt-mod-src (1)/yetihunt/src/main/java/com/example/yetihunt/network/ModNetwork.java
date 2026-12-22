package com.example.yetihunt.network;

import com.example.yetihunt.YetiHunt;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(YetiHunt.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, DroneInputPacket.class,
                DroneInputPacket::encode, DroneInputPacket::decode, DroneInputPacket::handle);
        CHANNEL.registerMessage(id++, DroneActionPacket.class,
                DroneActionPacket::encode, DroneActionPacket::decode, DroneActionPacket::handle);
        CHANNEL.registerMessage(id++, DroneCameraPacket.class,
                DroneCameraPacket::encode, DroneCameraPacket::decode, DroneCameraPacket::handle);
    }
}
