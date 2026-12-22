package com.example.yetihunt.entity;

import com.example.yetihunt.network.DroneCameraPacket;
import com.example.yetihunt.network.ModNetwork;
import com.example.yetihunt.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.UUID;

/**
 * Дрон. Висит в воздухе, летает по командам пилота (как в креативе),
 * тратит заряд батарей. Заряд одной батареи: 1:30.
 */
public class DroneEntity extends Entity {
    public static final int CHARGE_MAX = 90 * 20;
    public static final double MAX_RANGE = 80.0D;

    private static final EntityDataAccessor<Integer> DATA_CHARGE =
            SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PILOTED =
            SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID ownerId;
    private UUID pilotId;
    private int charge = CHARGE_MAX;
    private float inForward;
    private float inStrafe;
    private float inVertical;
    private boolean inSprint;
    private int inputAge = 100;
    private Vec3 velocity = Vec3.ZERO;

    public DroneEntity(EntityType<? extends DroneEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_CHARGE, CHARGE_MAX);
        this.entityData.define(DATA_PILOTED, Boolean.FALSE);
    }

    // ------------------------------------------------------------ доступ

    public int getSyncedCharge() {
        return this.entityData.get(DATA_CHARGE);
    }

    public boolean isPiloted() {
        return this.entityData.get(DATA_PILOTED);
    }

    public void setOwner(UUID id) {
        this.ownerId = id;
    }

    public boolean isOwnedBy(Player player) {
        return ownerId != null && ownerId.equals(player.getUUID());
    }

    public boolean isPilot(Player player) {
        return pilotId != null && pilotId.equals(player.getUUID());
    }

    public void setCharge(int value) {
        this.charge = value;
        this.entityData.set(DATA_CHARGE, value);
    }

    public void setInput(float forward, float strafe, float vertical, boolean sprint) {
        this.inForward = Mth.clamp(forward, -1.0F, 1.0F);
        this.inStrafe = Mth.clamp(strafe, -1.0F, 1.0F);
        this.inVertical = Mth.clamp(vertical, -1.0F, 1.0F);
        this.inSprint = sprint;
        this.inputAge = 0;
    }

    public static DroneEntity findOwned(ServerLevel level, Player owner) {
        List<? extends DroneEntity> list = level.getEntities(EntityTypeTest.forClass(DroneEntity.class),
                d -> d.isOwnedBy(owner));
        return list.isEmpty() ? null : list.get(0);
    }

    public static void stopPilotingFor(ServerPlayer player) {
        List<? extends DroneEntity> list = player.serverLevel().getEntities(
                EntityTypeTest.forClass(DroneEntity.class), d -> d.isPilot(player));
        for (DroneEntity d : list) d.stopPiloting();
    }

    // ------------------------------------------------------------ управление

    public void startPiloting(ServerPlayer player) {
        this.pilotId = player.getUUID();
        this.entityData.set(DATA_PILOTED, Boolean.TRUE);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DroneCameraPacket(true, getId()));
    }

    public void stopPiloting() {
        if (pilotId == null) return;
        UUID id = pilotId;
        pilotId = null;
        this.entityData.set(DATA_PILOTED, Boolean.FALSE);
        if (level() instanceof ServerLevel sl) {
            ServerPlayer player = sl.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new DroneCameraPacket(false, getId()));
            }
        }
    }

    /** Игрок забирает дрон пустой рукой. */
    public void pickUp(Player player) {
        stopPiloting();
        ItemStack stack = new ItemStack(ModItems.DRONE.get());
        stack.getOrCreateTag().putInt("Charge", Math.max(0, charge));
        if (!player.getInventory().add(stack)) player.drop(stack, false);
        level().playSound(null, blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        discard();
    }

    // ------------------------------------------------------------ тик

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !(level() instanceof ServerLevel sl)) return;

        ServerPlayer pilot = pilotId == null ? null : sl.getServer().getPlayerList().getPlayer(pilotId);
        if (pilotId != null && (pilot == null || !pilot.isAlive() || pilot.level() != level())) {
            stopPiloting();
            pilot = null;
        }
        if (pilot != null) {
            setYRot(pilot.getYRot());
            setXRot(pilot.getXRot());
        }

        Vec3 target = Vec3.ZERO;
        if (pilot != null && inputAge < 4) {
            float yaw = getYRot() * ((float) Math.PI / 180.0F);
            double sin = Mth.sin(yaw);
            double cos = Mth.cos(yaw);
            double speed = inSprint ? 0.9D : 0.45D;
            double fwd = inForward;
            double str = inStrafe;
            double len = Math.sqrt(fwd * fwd + str * str);
            if (len > 1.0D) {
                fwd /= len;
                str /= len;
            }
            target = new Vec3((str * cos - fwd * sin) * speed, inVertical * speed * 0.8D,
                    (fwd * cos + str * sin) * speed);
        }
        inputAge++;

        velocity = velocity.add(target.subtract(velocity).scale(0.25D));
        if (velocity.lengthSqr() < 1.0E-5D) velocity = Vec3.ZERO;
        setDeltaMovement(velocity);
        if (velocity != Vec3.ZERO) {
            move(MoverType.SELF, velocity);
            velocity = getDeltaMovement();
        }

        if (pilot != null) { // предел дальности сигнала
            Vec3 off = position().subtract(pilot.position());
            if (off.length() > MAX_RANGE) {
                Vec3 p = pilot.position().add(off.normalize().scale(MAX_RANGE));
                setPos(p.x, p.y, p.z);
                velocity = Vec3.ZERO;
            }
        }

        charge--;
        if ((tickCount & 3) == 0) this.entityData.set(DATA_CHARGE, Math.max(charge, 0));
        if (charge <= 0) onBatteryEmpty(sl);
    }

    private void onBatteryEmpty(ServerLevel sl) {
        ServerPlayer owner = ownerId == null ? null : sl.getServer().getPlayerList().getPlayer(ownerId);
        if (owner != null && consumeBattery(owner)) {
            setCharge(CHARGE_MAX);
            sl.playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.NEUTRAL, 0.8F, 1.4F);
            owner.displayClientMessage(Component.translatable("message.yetihunt.battery_swapped"), true);
            return;
        }
        // батарей нет — дрон падает предметом на месте
        ItemStack stack = new ItemStack(ModItems.DRONE.get());
        stack.getOrCreateTag().putInt("Charge", 0);
        spawnAtLocation(stack);
        if (owner != null) owner.displayClientMessage(Component.translatable("message.yetihunt.drone_crashed"), true);
        stopPiloting();
        discard();
    }

    private static boolean consumeBattery(ServerPlayer player) {
        int size = player.getInventory().getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModItems.BATTERY.get())) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------ свойства сущности

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public float getPickRadius() {
        return 0.25F;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected float getEyeHeight(Pose pose, EntityDimensions dims) {
        return 0.12F;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerId = tag.getUUID("Owner");
        charge = tag.contains("Charge") ? tag.getInt("Charge") : CHARGE_MAX;
        this.entityData.set(DATA_CHARGE, charge);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putInt("Charge", charge);
    }
}
