package com.example.yetihunt.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Данные мира: палатка, пещера йети, схроны. Хранится в оверворлде. */
public class ModWorldData extends SavedData {
    public boolean initialized;
    public boolean completed;
    public BlockPos tent;
    public BlockPos cave;
    public final Set<Long> unopened = new HashSet<>();
    public final List<BlockPos> caches = new ArrayList<>();

    public static ModWorldData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(ModWorldData::load, ModWorldData::new, "yetihunt_world");
    }

    public static ModWorldData load(CompoundTag tag) {
        ModWorldData d = new ModWorldData();
        d.initialized = tag.getBoolean("Initialized");
        d.completed = tag.getBoolean("Completed");
        if (tag.contains("Tent")) d.tent = BlockPos.of(tag.getLong("Tent"));
        if (tag.contains("Cave")) d.cave = BlockPos.of(tag.getLong("Cave"));
        for (long l : tag.getLongArray("Unopened")) d.unopened.add(l);
        for (long l : tag.getLongArray("Caches")) d.caches.add(BlockPos.of(l));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Initialized", initialized);
        tag.putBoolean("Completed", completed);
        if (tent != null) tag.putLong("Tent", tent.asLong());
        if (cave != null) tag.putLong("Cave", cave.asLong());
        tag.putLongArray("Unopened", unopened.stream().mapToLong(Long::longValue).toArray());
        tag.putLongArray("Caches", caches.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }
}
