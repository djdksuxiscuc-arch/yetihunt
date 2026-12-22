package com.example.yetihunt.item;

import com.example.yetihunt.entity.DroneEntity;
import com.example.yetihunt.registry.ModEntities;
import com.example.yetihunt.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Пульт. ПКМ: запустить дрон из инвентаря -> войти в камеру -> выйти из камеры.
 */
public class DroneControllerItem extends Item {
    public DroneControllerItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) activate(sp);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static boolean holdsController(Player player) {
        return player.getMainHandItem().is(ModItems.DRONE_CONTROLLER.get())
                || player.getOffhandItem().is(ModItems.DRONE_CONTROLLER.get());
    }

    public static void activate(ServerPlayer player) {
        Item controller = ModItems.DRONE_CONTROLLER.get();
        if (player.getCooldowns().isOnCooldown(controller)) return;
        player.getCooldowns().addCooldown(controller, 8);

        ServerLevel level = player.serverLevel();
        DroneEntity drone = DroneEntity.findOwned(level, player);

        if (drone != null) {
            if (drone.isPilot(player)) {
                drone.stopPiloting();
                player.displayClientMessage(Component.translatable("message.yetihunt.drone_disconnected"), true);
            } else if (drone.distanceTo(player) <= DroneEntity.MAX_RANGE) {
                drone.startPiloting(player);
                player.displayClientMessage(Component.translatable("message.yetihunt.drone_connected"), true);
            } else {
                player.displayClientMessage(Component.translatable("message.yetihunt.drone_far"), true);
            }
            return;
        }
        deploy(level, player);
    }

    private static void deploy(ServerLevel level, ServerPlayer player) {
        int size = player.getInventory().getContainerSize();
        ItemStack found = ItemStack.EMPTY;
        for (int i = 0; i < size; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModItems.DRONE.get())) {
                found = s;
                break;
            }
        }
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.yetihunt.drone_no_item"), true);
            return;
        }
        int charge = found.hasTag() && found.getTag().contains("Charge")
                ? found.getTag().getInt("Charge") : DroneEntity.CHARGE_MAX;
        if (!player.getAbilities().instabuild) found.shrink(1);

        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
        Vec3 pos = player.getEyePosition().add(flat.scale(1.5D)).add(0.0D, -0.2D, 0.0D);
        AABB box = new AABB(pos.x - 0.45D, pos.y - 0.15D, pos.z - 0.45D, pos.x + 0.45D, pos.y + 0.15D, pos.z + 0.45D);
        if (!level.noCollision(box)) pos = player.getEyePosition().add(0.0D, 0.7D, 0.0D);

        DroneEntity drone = ModEntities.DRONE.get().create(level);
        if (drone == null) return;
        drone.moveTo(pos.x, pos.y, pos.z, player.getYRot(), 0.0F);
        drone.setOwner(player.getUUID());
        drone.setCharge(charge);
        level.addFreshEntity(drone);
        level.playSound(null, drone.blockPosition(), SoundEvents.BEEHIVE_EXIT, SoundSource.PLAYERS, 1.0F, 0.6F);
        player.displayClientMessage(Component.translatable("message.yetihunt.drone_deployed"), true);
    }
}
