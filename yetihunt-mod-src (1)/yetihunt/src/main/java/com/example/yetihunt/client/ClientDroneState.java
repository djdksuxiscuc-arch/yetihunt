package com.example.yetihunt.client;

import com.example.yetihunt.entity.DroneEntity;
import com.example.yetihunt.entity.YetiEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.List;

/** Клиентское состояние режима камеры дрона. */
public class ClientDroneState {
    public static boolean active;
    public static int droneId = -1;
    /** 0..1 — сила помех (йети рядом с дроном). */
    public static float interference;

    // управление, считанное из клавиш
    public static float inForward;
    public static float inStrafe;
    public static float inVertical;
    public static boolean useLatch;

    public static void setCamera(boolean on, int id) {
        Minecraft mc = Minecraft.getInstance();
        if (on) {
            active = true;
            droneId = id;
            interference = 0.0F;
            useLatch = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            if (mc.level != null) {
                Entity e = mc.level.getEntity(id);
                if (e != null) mc.setCameraEntity(e);
            }
        } else {
            reset();
        }
    }

    public static void reset() {
        active = false;
        droneId = -1;
        interference = 0.0F;
        inForward = 0.0F;
        inStrafe = 0.0F;
        inVertical = 0.0F;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.setCameraEntity(mc.player);
    }

    /** Помехи растут, когда дрон «видит» йети ближе 40 блоков. */
    public static void tickInterference(Minecraft mc, DroneEntity drone) {
        float target = 0.0F;
        List<YetiEntity> yetis = mc.level.getEntitiesOfClass(YetiEntity.class, drone.getBoundingBox().inflate(40.0D));
        for (YetiEntity yeti : yetis) {
            double d = drone.distanceTo(yeti);
            if (d <= 40.0D && drone.hasLineOfSight(yeti)) {
                target = Math.max(target, 0.2F + 0.8F * (1.0F - (float) (d / 40.0D)));
            }
        }
        interference += (target - interference) * 0.08F;
    }
}
