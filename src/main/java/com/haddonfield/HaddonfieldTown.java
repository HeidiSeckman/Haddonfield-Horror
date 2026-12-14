package com.haddonfield;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.*;
import net.minecraft.world.Heightmap;

public class HaddonfieldTown {
    private static final Set<Long> BUILT = new HashSet<>();
    public static final int TOWN_Y = 64;

    public static void build(ServerWorld w, BlockPos p) {
        int gx = Math.floorDiv(p.getX(), 64), gz = Math.floorDiv(p.getZ(), 64);
        for (int ox = -1; 1 >= ox; ox++) for (int oz = -1; 1 >= oz; oz++) {
            int sx = gx + ox, sz = gz + oz;
            if (!w.isChunkLoaded(sx * 4, sz * 4)) continue;
            if (!BUILT.add((((long) sx) << 32) ^ (sz & 0xffffffffL))) continue;

            int type = Math.floorMod(sx * 3 + sz * 5, 4);
            if (type == 0) buildRuralBlock(w, sx * 64, sz * 64);
            else if (type == 1) AbandonedNeighborhood.build(w, sx * 64, sz * 64);
            else buildSuburbanBlock(w, sx * 64, sz * 64);
        }
    }

    public static void clearAndBuildRoads(ServerWorld w, int bx, int bz, boolean abandoned) {
        int gy = TOWN_Y;
        for (int dx = 0; 64 > dx; dx++) for (int dz = 0; 64 > dz; dz++) {
            int wx = bx + dx, wz = bz + dz;
            int top = w.getTopY(Heightmap.Type.WORLD_SURFACE, wx, wz);
            int maxY = Math.max(top + 8, gy + 14);
            for (int y = gy; maxY >= y; y++)
                w.setBlockState(new BlockPos(wx, y, wz), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
            for (int y = gy - 4; gy - 1 > y; y++)
                w.setBlockState(new BlockPos(wx, y, wz), Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
            w.setBlockState(new BlockPos(wx, gy - 1, wz), (((wx + wz) % 11 == 0) ? Blocks.PODZOL : Blocks.GRASS_BLOCK).getDefaultState(), Block.NOTIFY_LISTENERS);
        }

        for (int i = 0; 64 > i; i++) for (int lane = -4; 4 >= lane; lane++) {
            placeTile(w, bx + i, gy - 1, bz + 32 + lane, lane, i, abandoned, false);
            placeTile(w, bx + 32 + lane, gy - 1, bz + i, lane, i, abandoned, 3 >= Math.abs(i - 32));
        }
        if (!abandoned) {
            placeStreetLight(w, bx + 27, gy, bz + 27, true);
            placeStreetLight(w, bx + 37, gy, bz + 37, false);
        }
    }

    private static void placeTile(ServerWorld w, int x, int y, int z, int lane, int i, boolean abandoned, boolean cross) {
        BlockPos pos = new BlockPos(x, y, z);
        if (Math.abs(lane) == 4 && !cross) {
            w.setBlockState(pos, ((abandoned && (x + z) % 6 == 0) ? Blocks.CRACKED_STONE_BRICKS : Blocks.SMOOTH_STONE).getDefaultState(), Block.NOTIFY_LISTENERS);
        } else if (!cross && lane == 0 && 2 > i % 4) {
            w.setBlockState(pos, Blocks.YELLOW_CONCRETE.getDefaultState(), Block.NOTIFY_LISTENERS);
        } else {
            w.setBlockState(pos, ((abandoned && (x * 7 + z) % 9 == 0) ? Blocks.GRAY_CONCRETE : Blocks.BLACK_CONCRETE).getDefaultState(), Block.NOTIFY_LISTENERS);
        }
    }

    public static void placeStreetLight(ServerWorld w, int x, int y, int z, boolean hasSign) {
        BlockPos post = new BlockPos(x, y, z);
        for (int i = 0; 4 > i; i++) w.setBlockState(post.up(i), Blocks.DARK_OAK_FENCE.getDefaultState());
        w.setBlockState(post.up(4), Blocks.LANTERN.getDefaultState());
        if (hasSign) {
            BlockPos sp = post.up(3).south();
            w.setBlockState(sp, Blocks.DARK_OAK_WALL_SIGN.getDefaultState().with(WallSignBlock.FACING, Direction.SOUTH));
            if (w.getBlockEntity(sp) instanceof SignBlockEntity se) {
                se.setText(new SignText().withMessage(0, Text.literal("HADDONFIELD")).withMessage(1, Text.literal("LAMPKIN LANE")).withMessage(2, Text.literal("OCT 31, 1978")).withMessage(3, Text.literal("")), true);
                se.markDirty();
            }
        }
    }

    private static void placeParkBench(ServerWorld w, int x, int y, int z, Direction facing) {
        for (int dx = 0; 3 > dx; dx++)
            w.setBlockState(new BlockPos(x + dx, y, z), Blocks.DARK_OAK_STAIRS.getDefaultState().with(StairsBlock.FACING, facing));
    }

    private static void buildSuburbanBlock(ServerWorld w, int bx, int bz) {
        clearAndBuildRoads(w, bx, bz, false);
        int gy = TOWN_Y;

        for (int lx : new int[]{3, 15, 27, 37, 48, 60}) {
            placeStreetLight(w, bx + lx, gy, bz + 27, false);
            placeStreetLight(w, bx + lx, gy, bz + 37, false);
        }
        placeParkBench(w, bx + 11, gy, bz + 27, Direction.NORTH);
        placeParkBench(w, bx + 44, gy, bz + 27, Direction.NORTH);
        placeParkBench(w, bx + 11, gy, bz + 37, Direction.SOUTH);
        placeParkBench(w, bx + 44, gy, bz + 37, Direction.SOUTH);

        for (int i = 0; 64 > i; i++) if (27 > i || i > 37) {
            w.setBlockState(new BlockPos(bx + i, gy, bz), Blocks.BIRCH_FENCE.getDefaultState());
            w.setBlockState(new BlockPos(bx + i, gy, bz + 63), Blocks.BIRCH_FENCE.getDefaultState());
            w.setBlockState(new BlockPos(bx, gy, bz + i), Blocks.BIRCH_FENCE.getDefaultState());
            w.setBlockState(new BlockPos(bx + 63, gy, bz + i), Blocks.BIRCH_FENCE.getDefaultState());
        }

        HaddonfieldHouses.buildHouse(w, bx + 5, gy, bz + 16, Direction.SOUTH, Blocks.WHITE_TERRACOTTA, true, false);
        HaddonfieldHouses.buildHouse(w, bx + 18, gy, bz + 16, Direction.SOUTH, Blocks.LIGHT_GRAY_CONCRETE, true, false);
        HaddonfieldHouses.buildHouse(w, bx + 38, gy, bz + 16, Direction.SOUTH, Blocks.BRICKS, true, false);
        HaddonfieldHouses.buildHouse(w, bx + 51, gy, bz + 16, Direction.SOUTH, Blocks.WHITE_TERRACOTTA, true, false);
        HaddonfieldHouses.buildHouse(w, bx + 5, gy, bz + 41, Direction.NORTH, Blocks.LIGHT_GRAY_CONCRETE, true, false);
        HaddonfieldHouses.buildHouse(w, bx + 18, gy, bz + 41, Direction.NORTH, Blocks.WHITE_TERRACOTTA, true, false);
        HaddonfieldHouses.buildHouse(w, bx + 38, gy, bz + 41, Direction.NORTH, Blocks.WHITE_TERRACOTTA, true, false);
        HaddonfieldHouses.buildHouse(w, bx + 51, gy, bz + 41, Direction.NORTH, Blocks.BRICKS, true, false);

        for (int tx : new int[]{2, 15, 25, 36, 48, 61}) {
            HaddonfieldHouses.buildTree(w, bx + tx, gy, bz + 5, tx % 2 == 0);
            HaddonfieldHouses.buildTree(w, bx + tx, gy, bz + 58, tx % 2 != 0);
        }
        HaddonfieldExtras.spawnSuburbanNPCs(w, bx, gy, bz);
    }

    private static void buildRuralBlock(ServerWorld w, int bx, int bz) {
        clearAndBuildRoads(w, bx, bz, false);
        int gy = TOWN_Y;
        for (int i = 0; 64 > i; i++) if (27 > i || i > 37) {
            if (39 > i || i > 41) w.setBlockState(new BlockPos(bx + i, gy, bz + 27), Blocks.OAK_FENCE.getDefaultState());
            w.setBlockState(new BlockPos(bx + i, gy, bz + 37), Blocks.OAK_FENCE.getDefaultState());
            w.setBlockState(new BlockPos(bx + 27, gy, bz + i), Blocks.OAK_FENCE.getDefaultState());
            w.setBlockState(new BlockPos(bx + 37, gy, bz + i), Blocks.OAK_FENCE.getDefaultState());
        }
        HaddonfieldLandmarks.buildRuralFeatures(w, bx, gy, bz);
        HaddonfieldHouses.buildHouse(w, bx + 36, gy, bz + 15, Direction.SOUTH, Blocks.SPRUCE_PLANKS, true, false);
    }
}
