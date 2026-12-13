package com.haddonfield;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.block.enums.SlabType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.*;
import net.minecraft.world.Heightmap;

public class HaddonfieldTown {
    private static final Set<Long> BUILT = new HashSet<>();

    public static void build(ServerWorld w, BlockPos p) {
        int gx = Math.floorDiv(p.getX(), 64), gz = Math.floorDiv(p.getZ(), 64);
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                int sx = gx + ox, sz = gz + oz;
                if (!BUILT.add((((long) sx) << 32) ^ (sz & 0xffffffffL))) continue;
                boolean isRural = Math.abs(sx + sz) % 3 == 2;
                if (isRural) buildRuralBlock(w, sx * 64, sz * 64);
                else buildNeighborhoodBlock(w, sx * 64, sz * 64);
            }
        }
    }

    private static void clearGround(ServerWorld w, int bx, int bz, int gy) {
        for (int dx = 0; dx < 64; dx++) {
            for (int dz = 0; dz < 64; dz++) {
                int wx = bx + dx, wz = bz + dz;
                int top = w.getTopY(Heightmap.Type.WORLD_SURFACE, wx, wz);
                for (int y = gy; y <= Math.max(top + 10, gy + 12); y++)
                    w.setBlockState(new BlockPos(wx, y, wz), Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
                for (int y = gy - 4; y < gy - 1; y++)
                    w.setBlockState(new BlockPos(wx, y, wz), Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
                w.setBlockState(new BlockPos(wx, gy - 1, wz), ((wx + wz) % 6 == 0) ? Blocks.PODZOL.getDefaultState() : Blocks.GRASS_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
        // Main east-west road connecting suburban blocks to rural country roads
        for (int i = 0; i < 64; i++) {
            for (int lane = -3; lane <= 3; lane++) {
                BlockPos ew = new BlockPos(bx + i, gy - 1, bz + 32 + lane);
                w.setBlockState(ew, (lane == 0 && i % 4 < 2) ? Blocks.WHITE_CONCRETE.getDefaultState() : Blocks.BLACK_CONCRETE.getDefaultState(), Block.NOTIFY_LISTENERS);
            }
        }
    }

    private static void buildNeighborhoodBlock(ServerWorld w, int bx, int bz) {
        int gy = Math.max(63, w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, bx + 32, bz + 32));
        clearGround(w, bx, bz, gy);

        // Cross street & Haddonfield street sign
        for (int i = 0; i < 64; i++) for (int lane = -3; lane <= 3; lane++) {
            BlockPos ns = new BlockPos(bx + 32 + lane, gy - 1, bz + i);
            w.setBlockState(ns, (lane == 0 && i % 4 < 2) ? Blocks.WHITE_CONCRETE.getDefaultState() : Blocks.BLACK_CONCRETE.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        BlockPos post = new BlockPos(bx + 28, gy, bz + 28);
        for (int i = 0; i < 4; i++) w.setBlockState(post.up(i), Blocks.DARK_OAK_FENCE.getDefaultState());
        w.setBlockState(post.up(4), Blocks.LANTERN.getDefaultState());
        BlockPos sp = post.up(3).south();
        w.setBlockState(sp, Blocks.DARK_OAK_WALL_SIGN.getDefaultState().with(WallSignBlock.FACING, Direction.SOUTH));
        if (w.getBlockEntity(sp) instanceof SignBlockEntity se) {
            se.setText(new SignText().withMessage(0, Text.literal("HADDONFIELD")).withMessage(1, Text.literal("LAMPKIN LANE")).withMessage(2, Text.literal("OCT 31")).withMessage(3, Text.literal("63-78")), true);
            se.markDirty();
        }

        // Houses with white picket-fenced yards & curbside mailboxes
        house(w, bx + 5, gy, bz + 16, Direction.SOUTH, Blocks.WHITE_TERRACOTTA, true);
        house(w, bx + 18, gy, bz + 18, Direction.SOUTH, Blocks.LIGHT_GRAY_CONCRETE, false);
        house(w, bx + 38, gy, bz + 16, Direction.SOUTH, Blocks.BRICKS, true);
        house(w, bx + 51, gy, bz + 18, Direction.SOUTH, Blocks.WHITE_TERRACOTTA, false);

        house(w, bx + 5, gy, bz + 41, Direction.NORTH, Blocks.LIGHT_GRAY_CONCRETE, true);
        house(w, bx + 18, gy, bz + 39, Direction.NORTH, Blocks.WHITE_TERRACOTTA, false);
        house(w, bx + 38, gy, bz + 41, Direction.NORTH, Blocks.WHITE_TERRACOTTA, true);
        house(w, bx + 51, gy, bz + 39, Direction.NORTH, Blocks.BRICKS, false);
    }

    private static void buildRuralBlock(ServerWorld w, int bx, int bz) {
        int gy = Math.max(63, w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, bx + 32, bz + 32));
        clearGround(w, bx, bz, gy);

        // Wooden country split-rail fences along the rural road
        for (int dx = 1; dx < 63; dx++) {
            if (dx < 26 || dx > 34) w.setBlockState(new BlockPos(bx + dx, gy, bz + 28), Blocks.OAK_FENCE.getDefaultState());
            w.setBlockState(new BlockPos(bx + dx, gy, bz + 36), Blocks.OAK_FENCE.getDefaultState());
        }

        // Cornfields (tall wheat/hay bales) & rural farmhouse with large fenced yard and mailbox
        for (int dx = 4; dx < 24; dx++) for (int dz = 4; dz < 25; dz++) {
            if (dx % 3 == 0 && dz % 4 == 0) w.setBlockState(new BlockPos(bx + dx, gy, bz + dz), Blocks.HAY_BLOCK.getDefaultState());
            else if ((dx + dz) % 2 == 0) {
                w.setBlockState(new BlockPos(bx + dx, gy - 1, bz + dz), Blocks.FARMLAND.getDefaultState());
                w.setBlockState(new BlockPos(bx + dx, gy, bz + dz), Blocks.WHEAT.getDefaultState().with(CropBlock.AGE, 7));
            }
        }
        // Scarecrow & pumpkins in the rural field
        w.setBlockState(new BlockPos(bx + 14, gy, bz + 14), Blocks.OAK_FENCE.getDefaultState());
        w.setBlockState(new BlockPos(bx + 14, gy + 1, bz + 14), Blocks.HAY_BLOCK.getDefaultState());
        w.setBlockState(new BlockPos(bx + 14, gy + 2, bz + 14), Blocks.JACK_O_LANTERN.getDefaultState());
        w.setBlockState(new BlockPos(bx + 12, gy, bz + 15), Blocks.PUMPKIN.getDefaultState());
        w.setBlockState(new BlockPos(bx + 16, gy, bz + 13), Blocks.JACK_O_LANTERN.getDefaultState());

        // Rural Farmhouse with picket yard & mailbox
        house(w, bx + 36, gy, bz + 15, Direction.SOUTH, Blocks.SPRUCE_PLANKS, true);
    }

    private static void house(ServerWorld w, int x, int y, int z, Direction f, Block wallBlock, boolean hasPicketYard) {
        for (int dx = 0; dx < 9; dx++) for (int dz = 0; dz < 7; dz++) {
            w.setBlockState(new BlockPos(x + dx, y - 1, z + dz), Blocks.COBBLESTONE.getDefaultState());
            for (int dy = 0; dy < 6; dy++) {
                BlockPos p = new BlockPos(x + dx, y + dy, z + dz);
                if (dx == 0 || dx == 8 || dz == 0 || dz == 6) {
                    boolean win = (dy == 1 || dy == 4) && (dx == 2 || dx == 6);
                    w.setBlockState(p, win ? Blocks.GLASS_PANE.getDefaultState() : wallBlock.getDefaultState());
                } else {
                    w.setBlockState(p, dy == 3 ? Blocks.SPRUCE_PLANKS.getDefaultState() : Blocks.AIR.getDefaultState());
                }
            }
        }
        for (int l = 0; l <= 3; l++) for (int dx = -1 + l; dx < 10 - l; dx++) for (int dz = -1; dz <= 7; dz++)
            w.setBlockState(new BlockPos(x + dx, y + 6 + l, z + dz), Blocks.DARK_OAK_PLANKS.getDefaultState());
        w.setBlockState(new BlockPos(x + 4, y + 2, z + 3), Blocks.LANTERN.getDefaultState());
        w.setBlockState(new BlockPos(x + 4, y + 5, z + 3), Blocks.LANTERN.getDefaultState());

        int doorX = x + 4, doorZ = (f == Direction.SOUTH) ? z + 6 : z;
        w.setBlockState(new BlockPos(doorX, y, doorZ), Blocks.AIR.getDefaultState());
        w.setBlockState(new BlockPos(doorX, y + 1, doorZ), Blocks.AIR.getDefaultState());

        BlockPos porch = new BlockPos(doorX, y - 1, doorZ).offset(f, 1);
        for (int px = -1; px <= 1; px++) w.setBlockState(porch.add(px, 0, 0), Blocks.SPRUCE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP));
        w.setBlockState(porch.up().west(), Blocks.JACK_O_LANTERN.getDefaultState().with(CarvedPumpkinBlock.FACING, f));
        w.setBlockState(porch.up().east(), Blocks.JACK_O_LANTERN.getDefaultState().with(CarvedPumpkinBlock.FACING, f));

        // White picket fence enclosing the front yard + walkway to road
        if (hasPicketYard) {
            int yardStartZ = (f == Direction.SOUTH) ? z + 7 : z - 4;
            int yardEndZ = (f == Direction.SOUTH) ? z + 11 : z - 1;
            for (int fx = x - 1; fx <= x + 9; fx++) {
                for (int fz = yardStartZ; fz <= yardEndZ; fz++) {
                    boolean border = (fx == x - 1 || fx == x + 9 || fz == yardStartZ || fz == yardEndZ);
                    if (border && fx != doorX) {
                        w.setBlockState(new BlockPos(fx, y, fz), Blocks.BIRCH_FENCE.getDefaultState());
                    }
                }
            }
            // Gravel walkway through the yard
            for (int step = 2; step <= 5; step++) {
                BlockPos walk = new BlockPos(doorX, y - 1, doorZ).offset(f, step);
                w.setBlockState(walk, Blocks.GRAVEL.getDefaultState());
            }
        }

        // Curbside Mailbox (dark oak post + iron trapdoor/chiseled bookshelf box)
        BlockPos curb = new BlockPos(x + 1, y, doorZ).offset(f, hasPicketYard ? 6 : 4);
        w.setBlockState(curb, Blocks.DARK_OAK_FENCE.getDefaultState());
        w.setBlockState(curb.up(), Blocks.IRON_BLOCK.getDefaultState());
        w.setBlockState(curb.up(2), Blocks.RED_CARPET.getDefaultState());
    }
}
