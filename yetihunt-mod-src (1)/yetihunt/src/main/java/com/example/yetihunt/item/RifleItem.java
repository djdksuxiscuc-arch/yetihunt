package com.example.yetihunt.item;

import com.example.yetihunt.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Ружьё: мгновенный выстрел по лучу, тратит 1 пулю. */
public class RifleItem extends Item {
    private static final float DAMAGE = 14.0F;
    private static final double RANGE = 120.0D;
    private static final int COOLDOWN = 25;

    public RifleItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gun = player.getItemInHand(hand);
        boolean creative = player.getAbilities().instabuild;
        int slot = creative ? -2 : findBullet(player);
        if (slot == -1) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.yetihunt.no_ammo"), true);
                level.playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0F, 1.2F);
            }
            return InteractionResultHolder.fail(gun);
        }
        if (!level.isClientSide) {
            if (!creative) player.getInventory().getItem(slot).shrink(1);
            shoot((ServerLevel) level, player);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        return InteractionResultHolder.sidedSuccess(gun, level.isClientSide);
    }

    private static int findBullet(Player player) {
        int size = player.getInventory().getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModItems.BULLET.get()) && !s.isEmpty()) return i;
        }
        return -1;
    }

    private static void shoot(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        Vec3 stop = block.getType() == HitResult.Type.MISS ? end : block.getLocation();

        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, stop,
                new AABB(eye, stop).inflate(1.0D), e -> !e.isSpectator() && e.isPickable());
        if (hit != null) {
            stop = hit.getLocation();
            if (hit.getEntity() instanceof LivingEntity target) {
                target.hurt(level.damageSources().playerAttack(player), DAMAGE);
            }
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, 1.8F);
        Vec3 dir = stop.subtract(eye);
        double len = dir.length();
        if (len > 1.0E-3) {
            Vec3 step = dir.normalize().scale(2.0D);
            Vec3 p = eye.add(player.getLookAngle().scale(1.0D));
            for (double d = 1.0D; d < len; d += 2.0D) {
                level.sendParticles(ParticleTypes.SMOKE, p.x, p.y - 0.1D, p.z, 1, 0, 0, 0, 0);
                p = p.add(step);
            }
        }
    }
}
