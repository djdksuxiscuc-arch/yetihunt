package com.example.yetihunt.events;

import com.example.yetihunt.YetiHunt;
import com.example.yetihunt.entity.DroneEntity;
import com.example.yetihunt.entity.YetiEntity;
import com.example.yetihunt.registry.ModBlocks;
import com.example.yetihunt.world.GameSetup;
import com.example.yetihunt.world.ModWorldData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

@Mod.EventBusSubscriber(modid = YetiHunt.MODID)
public class ForgeEvents {
    /** Единственные мобы, которым разрешено появляться (кроме йети). */
    private static final Set<EntityType<?>> ALLOWED =
            Set.of(EntityType.COW, EntityType.CHICKEN, EntityType.SHEEP, EntityType.PIG);

    // ---------------------------------------------------- старт мира

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel overworld = player.server.overworld();
        ModWorldData data = ModWorldData.get(overworld);
        if (!data.initialized) GameSetup.initialize(overworld, data, player);
    }

    // ---------------------------------------------------- мобы

    @SubscribeEvent
    public static void onJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        Entity e = event.getEntity();
        if (e instanceof Mob && !(e instanceof YetiEntity) && !ALLOWED.contains(e.getType())) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------- запрет ломать блоки (кроме идола)

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (event.getState().is(ModBlocks.IDOL.get())) {
            if (player instanceof ServerPlayer sp) GameSetup.winGame(sp);
            return;
        }
        if (!player.isCreative()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity().isCreative()) return;
        if (event.getLevel().getBlockState(event.getPos()).is(ModBlocks.IDOL.get())) return;
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getEntity().isCreative()) return;
        if (event.getState().is(ModBlocks.IDOL.get())) return;
        event.setCanceled(true);
    }

    // ---------------------------------------------------- кровати и схроны

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);

        // кровать — только сохранение, без сна
        if (state.getBlock() instanceof BedBlock) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
            if (!level.isClientSide && event.getEntity() instanceof ServerPlayer sp) GameSetup.saveAtBed(sp, pos);
            return;
        }

        // первое открытие схрона — рождает следующий схрон и карту к нему
        if (!level.isClientSide && state.is(Blocks.CHEST) && level instanceof ServerLevel sl) {
            ModWorldData data = ModWorldData.get(sl);
            if (data.unopened.remove(pos.asLong())) {
                data.setDirty();
                GameSetup.onCacheOpened(sl, data, pos);
            }
        }
    }

    // ---------------------------------------------------- дрон

    /** Пустой рукой на близком расстоянии ЛКМ по дрону — забрать его. */
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (!(event.getTarget() instanceof DroneEntity drone)) return;
        event.setCanceled(true);
        Player player = event.getEntity();
        if (!player.level().isClientSide && player.getMainHandItem().isEmpty() && player.distanceTo(drone) <= 4.5F) {
            drone.pickUp(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) DroneEntity.stopPilotingFor(sp);
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) DroneEntity.stopPilotingFor(sp);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) DroneEntity.stopPilotingFor(sp);
    }
}
