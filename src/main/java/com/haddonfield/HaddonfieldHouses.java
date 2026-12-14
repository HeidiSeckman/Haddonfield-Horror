package com.haddonfield;
import net.minecraft.block.*;
import net.minecraft.block.enums.SlabType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;

public class HaddonfieldHouses {
    public static void buildHouse(ServerWorld w, int x, int y, int z, Direction f, Block wall, boolean picketYard, boolean abandoned) {
        for (int dx = 0; 9 > dx; dx++) for (int dz = 0; 7 > dz; dz++) {
            Block floor = abandoned ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE;
            w.setBlockState(new BlockPos(x + dx, y - 1, z + dz), floor.getDefaultState());
            for (int dy = 0; 6 > dy; dy++) {
                BlockPos p = new BlockPos(x + dx, y + dy, z + dz);
                if (dx == 0 || dx == 8 || dz == 0 || dz == 6) {
                    boolean win = (dy == 1 || dy == 4) && (dx == 2 || dx == 6);
                    if (win) w.setBlockState(p, abandoned ? Blocks.SPRUCE_PLANKS.getDefaultState() : Blocks.GLASS_PANE.getDefaultState());
                    else w.setBlockState(p, ((abandoned && (dx + dy + dz) % 5 == 0) ? Blocks.MOSSY_COBBLESTONE : wall).getDefaultState());
                } else {
                    w.setBlockState(p, dy == 3 ? Blocks.SPRUCE_PLANKS.getDefaultState() : Blocks.AIR.getDefaultState());
                }
            }
        }

        for (int l = 0; 3 >= l; l++) for (int dx = -1 + l; 10 - l > dx; dx++) for (int dz = -1; 7 >= dz; dz++) {
            if (abandoned && l == 3 && (dx + dz) % 3 == 0) continue;
            w.setBlockState(new BlockPos(x + dx, y + 6 + l, z + dz), Blocks.DARK_OAK_PLANKS.getDefaultState());
        }

        furnishInterior(w, x, y, z, abandoned);

        int doorX = x + 4, doorZ = (f == Direction.SOUTH) ? z + 6 : z;
        w.setBlockState(new BlockPos(doorX, y, doorZ), Blocks.AIR.getDefaultState());
        w.setBlockState(new BlockPos(doorX, y + 1, doorZ), Blocks.AIR.getDefaultState());

        BlockPos porch = new BlockPos(doorX, y - 1, doorZ).offset(f, 1);
        for (int px = -1; 1 >= px; px++) w.setBlockState(porch.add(px, 0, 0), Blocks.SPRUCE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP));
        w.setBlockState(porch.up().west(), Blocks.JACK_O_LANTERN.getDefaultState().with(CarvedPumpkinBlock.FACING, f));
        if (!abandoned) w.setBlockState(porch.up().east(), Blocks.JACK_O_LANTERN.getDefaultState().with(CarvedPumpkinBlock.FACING, f));

        if (picketYard) {
            int startZ = (f == Direction.SOUTH) ? z + 6 : z - 4;
            int endZ = (f == Direction.SOUTH) ? z + 10 : z;
            Block fenceBlock = abandoned ? Blocks.OAK_FENCE : Blocks.BIRCH_FENCE;
            for (int fx = x - 1; x + 9 >= fx; fx++) for (int fz = startZ; endZ >= fz; fz++) {
                if (fx >= x && x + 8 >= fx && fz >= z && z + 6 >= fz) continue;
                boolean border = (fx == x - 1 || fx == x + 9 || fz == startZ || fz == endZ);
                if (border && fx != doorX) {
                    if (abandoned && (fx + fz) % 6 == 0) continue;
                    w.setBlockState(new BlockPos(fx, y, fz), fenceBlock.getDefaultState());
                }
            }
            for (int step = 2; 4 >= step; step++) {
                w.setBlockState(new BlockPos(doorX, y - 1, doorZ).offset(f, step), Blocks.GRAVEL.getDefaultState());
            }
        }

        BlockPos curb = new BlockPos(x + 1, y, doorZ).offset(f, 5);
        w.setBlockState(curb, Blocks.DARK_OAK_FENCE.getDefaultState());
        w.setBlockState(curb.up(), Blocks.IRON_BLOCK.getDefaultState());
        w.setBlockState(curb.up(2), Blocks.RED_CARPET.getDefaultState());
    }

    private static void furnishInterior(ServerWorld w, int x, int y, int z, boolean abandoned) {
        w.setBlockState(new BlockPos(x + 1, y, z + 1), Blocks.BOOKSHELF.getDefaultState());
        w.setBlockState(new BlockPos(x + 1, y + 1, z + 1), Blocks.BOOKSHELF.getDefaultState());
        w.setBlockState(new BlockPos(x + 7, y, z + 3), Blocks.OAK_FENCE.getDefaultState());
        w.setBlockState(new BlockPos(x + 7, y + 1, z + 3), Blocks.OAK_PRESSURE_PLATE.getDefaultState());
        for (int dy = 0; 3 >= dy; dy++)
            w.setBlockState(new BlockPos(x + 7, y + dy, z + 1), Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.SOUTH));
        w.setBlockState(new BlockPos(x + 2, y + 4, z + 2), Blocks.RED_BED.getDefaultState());
        w.setBlockState(new BlockPos(x + 6, y + 4, z + 4), Blocks.CHEST.getDefaultState());

        if (abandoned) {
            w.setBlockState(new BlockPos(x + 2, y + 2, z + 2), Blocks.COBWEB.getDefaultState());
            w.setBlockState(new BlockPos(x + 6, y + 5, z + 4), Blocks.COBWEB.getDefaultState());
            w.setBlockState(new BlockPos(x + 4, y, z + 3), Blocks.REDSTONE_WIRE.getDefaultState());
            w.setBlockState(new BlockPos(x + 3, y + 4, z + 3), Blocks.SKELETON_SKULL.getDefaultState());
        } else {
            w.setBlockState(new BlockPos(x + 4, y + 2, z + 3), Blocks.LANTERN.getDefaultState());
            w.setBlockState(new BlockPos(x + 4, y + 5, z + 3), Blocks.LANTERN.getDefaultState());
            w.setBlockState(new BlockPos(x + 4, y, z + 3), Blocks.RED_CARPET.getDefaultState());
        }
    }

    public static void buildTree(ServerWorld w, int x, int y, int z, boolean spruce) {
        Block log = spruce ? Blocks.SPRUCE_LOG : Blocks.OAK_LOG;
        Block leaves = spruce ? Blocks.SPRUCE_LEAVES : Blocks.OAK_LEAVES;
        int height = spruce ? 6 : 5;
        for (int dy = 0; height > dy; dy++) w.setBlockState(new BlockPos(x, y + dy, z), log.getDefaultState());
        for (int dy = height - 2; height + 1 >= dy; dy++) {
            int r = (dy == height + 1) ? 1 : 2;
            for (int dx = -r; r >= dx; dx++) for (int dz = -r; r >= dz; dz++) {
                if (Math.abs(dx) == r && Math.abs(dz) == r && dy >= height) continue;
                BlockPos lp = new BlockPos(x + dx, y + dy, z + dz);
                if (w.getBlockState(lp).isAir()) w.setBlockState(lp, leaves.getDefaultState().with(LeavesBlock.PERSISTENT, true));
            }
        }
    }
}
