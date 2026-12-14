package com.haddonfield;
import net.minecraft.block.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;

public class AbandonedNeighborhood {
    public static void build(ServerWorld w, int bx, int bz) {
        HaddonfieldTown.clearAndBuildRoads(w, bx, bz, true);
        int gy = HaddonfieldTown.TOWN_Y;

        for (int lx : new int[]{10, 27, 37, 54}) {
            placeDimPost(w, bx + lx, gy, bz + 27);
            placeDimPost(w, bx + lx, gy, bz + 37);
        }

        HaddonfieldHouses.buildHouse(w, bx + 6, gy, bz + 16, Direction.SOUTH, Blocks.COBBLED_DEEPSLATE, true, true);
        HaddonfieldHouses.buildHouse(w, bx + 18, gy, bz + 16, Direction.SOUTH, Blocks.DARK_OAK_PLANKS, true, true);
        HaddonfieldHouses.buildHouse(w, bx + 42, gy, bz + 16, Direction.SOUTH, Blocks.TUFF, true, true);

        HaddonfieldHouses.buildHouse(w, bx + 6, gy, bz + 41, Direction.NORTH, Blocks.DARK_OAK_PLANKS, true, true);
        HaddonfieldHouses.buildHouse(w, bx + 38, gy, bz + 41, Direction.NORTH, Blocks.COBBLED_DEEPSLATE, true, true);
        HaddonfieldHouses.buildHouse(w, bx + 50, gy, bz + 41, Direction.NORTH, Blocks.TUFF, true, true);

        for (int tx : new int[]{2, 16, 26, 36, 51, 61}) {
            HaddonfieldHouses.buildTree(w, bx + tx, gy, bz + 5, true);
            HaddonfieldHouses.buildTree(w, bx + tx, gy, bz + 58, true);
        }
        buildDeadTree(w, bx + 55, gy, bz + 19);
        buildDeadTree(w, bx + 22, gy, bz + 44);
    }

    private static void placeDimPost(ServerWorld w, int x, int y, int z) {
        BlockPos post = new BlockPos(x, y, z);
        for (int i = 0; 4 > i; i++) w.setBlockState(post.up(i), Blocks.DARK_OAK_FENCE.getDefaultState());
        w.setBlockState(post.up(4), Blocks.SOUL_LANTERN.getDefaultState());
    }

    private static void buildDeadTree(ServerWorld w, int x, int y, int z) {
        for (int dy = 0; 5 > dy; dy++) w.setBlockState(new BlockPos(x, y + dy, z), Blocks.DARK_OAK_LOG.getDefaultState());
        w.setBlockState(new BlockPos(x + 1, y + 3, z), Blocks.DARK_OAK_FENCE.getDefaultState());
        w.setBlockState(new BlockPos(x - 1, y + 4, z), Blocks.DARK_OAK_FENCE.getDefaultState());
        w.setBlockState(new BlockPos(x, y + 4, z + 1), Blocks.DARK_OAK_FENCE.getDefaultState());
        w.setBlockState(new BlockPos(x + 1, y + 2, z), Blocks.COBWEB.getDefaultState());
    }
}
