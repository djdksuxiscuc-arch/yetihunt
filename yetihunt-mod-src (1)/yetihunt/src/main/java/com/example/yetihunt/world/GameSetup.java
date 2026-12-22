package com.example.yetihunt.world;

import com.example.yetihunt.entity.YetiEntity;
import com.example.yetihunt.registry.ModEntities;
import com.example.yetihunt.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** Логика старта игры, схронов, сохранения и победы. */
public final class GameSetup {
    private GameSetup() {}

    // ------------------------------------------------------------ старт мира

    public static void initialize(ServerLevel level, ModWorldData data, ServerPlayer player) {
        RandomSource r = level.random;
        BlockPos tent = findTentSite(level, level.getSharedSpawnPos());
        data.tent = tent;
        WorldBuilder.buildTent(level, tent);

        // первый схрон и карта к нему
        BlockPos cache1 = createCache(level, data, tent);
        BlockPos chestPos = WorldBuilder.tentChest(tent);
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(ModItems.RIFLE.get()));
            chest.setItem(1, new ItemStack(ModItems.BULLET.get(), 10));
            chest.setItem(2, new ItemStack(ModItems.BEAR_TRAP.get(), 5));
            chest.setItem(3, new ItemStack(ModItems.MEDKIT.get(), 3));
            chest.setItem(4, makeMap(level, cache1));
            chest.setItem(5, new ItemStack(ModItems.DRONE.get()));
            chest.setItem(6, new ItemStack(ModItems.DRONE_CONTROLLER.get()));
            chest.setItem(7, new ItemStack(ModItems.BATTERY.get(), 4));
        }

        // пещера йети: не слишком близко и не слишком далеко от старта
        BlockPos cave = WorldBuilder.findSite(level, r, tent, 130, 200, true, true, p -> true);
        if (cave == null) cave = WorldBuilder.findSite(level, r, tent, 130, 200, false, false, p -> true);
        if (cave == null) cave = new BlockPos(tent.getX() + 150, level.getSeaLevel() + 1, tent.getZ());
        WorldBuilder.buildCave(level, cave, r);
        data.cave = cave;
        level.setChunkForced(cave.getX() >> 4, cave.getZ() >> 4, true);
        spawnYeti(level, cave);

        BlockPos spawnPoint = tent.offset(4, 0, 0);
        level.setDefaultSpawnPos(spawnPoint, -90.0F);
        data.initialized = true;
        data.setDirty();

        player.connection.teleport(spawnPoint.getX() + 0.5D, spawnPoint.getY(), spawnPoint.getZ() + 0.5D, -90.0F, 0.0F);
        player.setRespawnPosition(level.dimension(), spawnPoint, -90.0F, true, false);
    }

    private static BlockPos findTentSite(ServerLevel level, BlockPos spawn) {
        for (int ring = 0; ring <= 96; ring += 8) {
            int n = ring == 0 ? 1 : 8;
            for (int i = 0; i < n; i++) {
                double a = i * Math.PI / 4.0D;
                int x = spawn.getX() + (int) Math.round(Math.cos(a) * ring);
                int z = spawn.getZ() + (int) Math.round(Math.sin(a) * ring);
                int y = WorldBuilder.findGround(level, x, z);
                if (y != WorldBuilder.NONE) return new BlockPos(x, y, z);
            }
        }
        return new BlockPos(spawn.getX(), level.getSeaLevel() + 1, spawn.getZ());
    }

    private static void spawnYeti(ServerLevel level, BlockPos cave) {
        YetiEntity yeti = ModEntities.YETI.get().create(level);
        if (yeti == null) return;
        yeti.moveTo(cave.getX() + 3.5D, cave.getY(), cave.getZ() + 0.5D, 90.0F, 0.0F);
        yeti.setPersistenceRequired();
        level.addFreshEntity(yeti);
    }

    // ------------------------------------------------------------ схроны и карты

    /** Строит новый схрон далеко от «from», регистрирует его и возвращает позицию сундука. */
    public static BlockPos createCache(ServerLevel level, ModWorldData data, BlockPos from) {
        RandomSource r = level.random;
        BlockPos home = data.tent != null ? data.tent : level.getSharedSpawnPos();
        double fromDist = Math.sqrt(from.distSqr(home));

        BlockPos site = WorldBuilder.findSite(level, r, from, 220, 400, false, true,
                p -> farFromKnown(p, data, home, 150.0D) && Math.sqrt(p.distSqr(home)) > fromDist + 40.0D);
        if (site == null) {
            site = WorldBuilder.findSite(level, r, from, 200, 450, false, true, p -> farFromKnown(p, data, home, 100.0D));
        }
        if (site == null) site = WorldBuilder.findSite(level, r, from, 150, 500, false, false, p -> true);
        if (site == null) site = new BlockPos(from.getX() + 250, level.getSeaLevel() + 1, from.getZ());

        BlockPos chest = WorldBuilder.buildCache(level, site, r);
        WorldBuilder.fillCache(level, chest, r);
        data.caches.add(chest);
        data.unopened.add(chest.asLong());
        data.setDirty();
        return chest;
    }

    private static boolean farFromKnown(BlockPos p, ModWorldData data, BlockPos home, double min) {
        if (horiz(p, home) < min) return false;
        if (data.cave != null && horiz(p, data.cave) < min) return false;
        for (BlockPos c : data.caches) if (horiz(p, c) < min) return false;
        return true;
    }

    private static double horiz(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    public static ItemStack makeMap(ServerLevel level, BlockPos target) {
        ItemStack map = MapItem.create(level, target.getX(), target.getZ(), (byte) 3, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, target, "+", MapDecoration.Type.RED_X);
        map.setHoverName(Component.translatable("item.yetihunt.cache_map"));
        return map;
    }

    /** Первое открытие схрона: создаём следующий схрон и кладём карту к нему. */
    public static void onCacheOpened(ServerLevel level, ModWorldData data, BlockPos chestPos) {
        BlockPos next = createCache(level, data, chestPos);
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            WorldBuilder.addToChest(chest, makeMap(level, next));
        }
    }

    // ------------------------------------------------------------ кровать и победа

    public static void saveAtBed(ServerPlayer player, BlockPos bedPos) {
        player.setRespawnPosition(player.level().dimension(), bedPos, player.getYRot(), false, true);
        player.displayClientMessage(Component.translatable("message.yetihunt.saved"), true);
        player.server.saveEverything(true, false, true);
    }

    public static void winGame(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        ModWorldData data = ModWorldData.get(level);
        data.completed = true;
        data.setDirty();
        player.sendSystemMessage(Component.translatable("message.yetihunt.victory"));
        player.wonGame = true; // после титров игрок возрождается
        player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.WIN_GAME, 1.0F));
    }
}
