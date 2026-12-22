package com.example.yetihunt.world;

import com.example.yetihunt.registry.ModBlocks;
import com.example.yetihunt.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/** Поиск мест и постройка структур (палатка, схрон, пещера йети). */
public final class WorldBuilder {
    public static final int NONE = Integer.MIN_VALUE;

    private WorldBuilder() {}

    // ------------------------------------------------------------ поиск места

    /** Возвращает Y первого свободного блока над землёй или NONE (вода/океан). */
    public static int findGround(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4); // гарантированно загружает/генерирует чанк
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        while (y > level.getMinBuildHeight() + 1) {
            BlockState s = level.getBlockState(p.set(x, y - 1, z));
            if (s.isAir() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)
                    || (s.canBeReplaced() && s.getFluidState().isEmpty())) {
                y--;
            } else {
                break;
            }
        }
        BlockState below = level.getBlockState(p.set(x, y - 1, z));
        if (!below.getFluidState().isEmpty() || y < level.getSeaLevel()) return NONE;
        return y;
    }

    public static boolean goodBiome(ServerLevel level, int x, int z) {
        Holder<Biome> b = level.getBiome(new BlockPos(x, level.getSeaLevel(), z));
        return !(b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER) || b.is(BiomeTags.IS_BEACH));
    }

    public static BlockPos findSite(ServerLevel level, RandomSource r, BlockPos origin, int minR, int maxR,
                                    boolean flat, boolean biomeFilter, Predicate<BlockPos> accept) {
        for (int i = 0; i < 30; i++) {
            double ang = r.nextDouble() * Math.PI * 2.0D;
            double dist = minR + r.nextDouble() * (maxR - minR);
            int x = origin.getX() + (int) (Math.cos(ang) * dist);
            int z = origin.getZ() + (int) (Math.sin(ang) * dist);
            if (biomeFilter && !goodBiome(level, x, z)) continue;
            int y = findGround(level, x, z);
            if (y == NONE) continue;
            if (flat) {
                boolean ok = true;
                for (int[] o : new int[][]{{9, 0}, {-9, 0}, {0, 9}, {0, -9}}) {
                    int y2 = findGround(level, x + o[0], z + o[1]);
                    if (y2 == NONE || Math.abs(y2 - y) > 3) {
                        ok = false;
                        break;
                    }
                }
                if (!ok) continue;
            }
            BlockPos pos = new BlockPos(x, y, z);
            if (accept.test(pos)) return pos;
        }
        return null;
    }

    // ------------------------------------------------------------ утилиты

    private static boolean soft(BlockState s) {
        return s.isAir() || s.canBeReplaced() || s.is(BlockTags.LEAVES) || !s.getFluidState().isEmpty();
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }

    private static void clear(ServerLevel level, BlockPos a, BlockPos b) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(a, b)) {
            if (!level.getBlockState(p).isAir()) set(level, p.immutable(), air);
        }
    }

    private static void fillDown(ServerLevel level, int x, int y, int z, BlockState block, int depth) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < depth; i++) {
            p.set(x, y - i, z);
            if (!soft(level.getBlockState(p))) break;
            set(level, p.immutable(), block);
        }
    }

    // ------------------------------------------------------------ палатка

    /** o — точка на земле у западного (закрытого) торца палатки; вход смотрит на +X. */
    public static void buildTent(ServerLevel level, BlockPos o) {
        BlockState wall = Blocks.ORANGE_WOOL.defaultBlockState();
        BlockState ridge = Blocks.RED_WOOL.defaultBlockState();
        BlockState floor = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();

        clear(level, o.offset(0, 0, -2), o.offset(9, 4, 3));
        for (int x = 0; x <= 5; x++) {
            for (int z = -2; z <= 2; z++) {
                fillDown(level, o.getX() + x, o.getY() - 1, o.getZ() + z, dirt, 6);
            }
        }
        for (int x = 0; x <= 5; x++) {
            for (int z = -1; z <= 1; z++) set(level, o.offset(x, -1, z), floor);
            set(level, o.offset(x, 0, -2), wall);
            set(level, o.offset(x, 0, 2), wall);
            set(level, o.offset(x, 1, -1), wall);
            set(level, o.offset(x, 1, 1), wall);
            set(level, o.offset(x, 2, 0), ridge);
        }
        for (int z = -1; z <= 1; z++) set(level, o.offset(0, 0, z), wall);
        set(level, o.offset(0, 1, 0), wall);

        set(level, o.offset(1, 0, 0), Blocks.RED_BED.defaultBlockState()
                .setValue(BedBlock.FACING, Direction.EAST).setValue(BedBlock.PART, BedPart.FOOT));
        set(level, o.offset(2, 0, 0), Blocks.RED_BED.defaultBlockState()
                .setValue(BedBlock.FACING, Direction.EAST).setValue(BedBlock.PART, BedPart.HEAD));

        // сундук рядом с входом
        BlockPos chest = o.offset(7, 0, 1);
        fillDown(level, chest.getX(), chest.getY() - 1, chest.getZ(), dirt, 6);
        set(level, chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST));
    }

    public static BlockPos tentChest(BlockPos o) {
        return o.offset(7, 0, 1);
    }

    // ------------------------------------------------------------ схрон

    /** Строит схрон и возвращает позицию сундука. */
    public static BlockPos buildCache(ServerLevel level, BlockPos o, RandomSource r) {
        clear(level, o.offset(-2, 0, -2), o.offset(2, 6, 2));
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState mossy = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                fillDown(level, o.getX() + dx, o.getY() - 1, o.getZ() + dz, cobble, 6);
                set(level, o.offset(dx, -1, dz), cobble);
                boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                if (edge && !(dz == 2 && dx == 0)) {
                    for (int y = 0; y <= 1; y++) set(level, o.offset(dx, y, dz), r.nextInt(3) == 0 ? mossy : cobble);
                }
            }
        }
        // красный столб-ориентир
        for (int y = 2; y <= 6; y++) set(level, o.offset(-2, y, -2), Blocks.RED_WOOL.defaultBlockState());
        BlockPos chest = o.offset(0, 0, -1);
        set(level, chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
        return chest;
    }

    /** Содержимое схрона (без карты — она добавляется при первом открытии). */
    public static void fillCache(ServerLevel level, BlockPos chestPos, RandomSource r) {
        if (!(level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest)) return;
        List<ItemStack> items = new ArrayList<>();
        items.add(new ItemStack(ModItems.RIFLE.get()));
        items.add(new ItemStack(ModItems.BULLET.get(), 2 + r.nextInt(19)));   // 2..20
        items.add(new ItemStack(ModItems.MEDKIT.get(), 1 + r.nextInt(3)));    // 1..3
        items.add(new ItemStack(ModItems.BEAR_TRAP.get(), 2 + r.nextInt(4))); // 2..5
        items.add(new ItemStack(ModItems.BATTERY.get(), 1 + r.nextInt(3)));   // 1..3
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < chest.getContainerSize(); i++) slots.add(i);
        Collections.shuffle(slots, new java.util.Random(r.nextLong()));
        for (int i = 0; i < items.size(); i++) chest.setItem(slots.get(i), items.get(i));
    }

    public static void addToChest(ChestBlockEntity chest, ItemStack stack) {
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (chest.getItem(i).isEmpty()) {
                chest.setItem(i, stack);
                return;
            }
        }
    }

    // ------------------------------------------------------------ пещера

    /** c — точка на земле в центре. Идол стоит в центре, вход с востока (+X). */
    public static void buildCave(ServerLevel level, BlockPos c, RandomSource r) {
        final int R = 9;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState air = Blocks.AIR.defaultBlockState();

        for (int dx = -R; dx <= R; dx++) {
            for (int dz = -R; dz <= R; dz++) {
                double h = Math.sqrt(dx * dx + dz * dz);
                if (h > R) continue;
                int x = c.getX() + dx, z = c.getZ() + dz;

                if (h < R - 1) {
                    set(level, p.set(x, c.getY() - 1, z).immutable(), floorBlock(r));
                } else {
                    for (int dy = -1; dy >= -6; dy--) {
                        p.set(x, c.getY() + dy, z);
                        if (!soft(level.getBlockState(p))) break;
                        set(level, p.immutable(), shellBlock(r));
                    }
                }
                for (int dy = 0; dy <= R; dy++) {
                    double d = Math.sqrt(h * h + dy * dy);
                    p.set(x, c.getY() + dy, z);
                    if (d < R - 1) {
                        if (!level.getBlockState(p).isAir()) set(level, p.immutable(), air);
                    } else if (d <= R) {
                        set(level, p.immutable(), shellBlock(r));
                    }
                }
            }
        }
        // вход 3x3 и дорожка
        for (int dx = R - 3; dx <= R + 3; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 2; dy++) {
                    p.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                    if (!level.getBlockState(p).isAir()) set(level, p.immutable(), air);
                }
                p.set(c.getX() + dx, c.getY() - 1, c.getZ() + dz);
                if (soft(level.getBlockState(p))) set(level, p.immutable(), Blocks.COBBLESTONE.defaultBlockState());
            }
        }
        // логово: шерсть и кости
        BlockState wool = Blocks.WHITE_WOOL.defaultBlockState();
        for (int[] o : new int[][]{{-5, -1}, {-5, 0}, {-5, 1}, {-4, 0}, {-6, 0}}) {
            set(level, c.offset(o[0], 0, o[1]), wool);
        }
        for (int[] o : new int[][]{{-3, 3}, {-6, -3}, {2, -4}, {3, 4}}) {
            set(level, c.offset(o[0], 0, o[1]), Blocks.BONE_BLOCK.defaultBlockState());
        }
        // идол на постаменте
        set(level, c.below(), Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
        set(level, c, ModBlocks.IDOL.get().defaultBlockState());
    }

    private static BlockState shellBlock(RandomSource r) {
        int n = r.nextInt(6);
        if (n == 0) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        if (n <= 2) return Blocks.COBBLESTONE.defaultBlockState();
        return Blocks.STONE.defaultBlockState();
    }

    private static BlockState floorBlock(RandomSource r) {
        return r.nextInt(4) == 0 ? Blocks.GRAVEL.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
    }
}
