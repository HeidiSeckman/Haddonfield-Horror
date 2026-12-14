package com.haddonfield;
import net.minecraft.block.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;

public class HaddonfieldLandmarks {
    public static void buildRuralFeatures(ServerWorld w, int bx, int gy, int bz) {
        // Cornfield & Scarecrow outside the fences
        for (int dx = 4; dx < 24; dx++) for (int dz = 4; dz < 24; dz++) {
            if (dx % 4 == 0 && dz % 4 == 0) w.setBlockState(new BlockPos(bx + dx, gy, bz + dz), Blocks.HAY_BLOCK.getDefaultState());
            else if ((dx + dz) % 2 == 0) {
                w.setBlockState(new BlockPos(bx + dx, gy - 1, bz + dz), Blocks.FARMLAND.getDefaultState());
                w.setBlockState(new BlockPos(bx + dx, gy, bz + dz), Blocks.WHEAT.getDefaultState().with(CropBlock.AGE, 7));
            }
        }
        w.setBlockState(new BlockPos(bx + 14, gy, bz + 14), Blocks.OAK_FENCE.getDefaultState());
        w.setBlockState(new BlockPos(bx + 14, gy + 1, bz + 14), Blocks.HAY_BLOCK.getDefaultState());
        w.setBlockState(new BlockPos(bx + 14, gy + 2, bz + 14), Blocks.JACK_O_LANTERN.getDefaultState());

        // Cursed Graveyard in Southwest Field (monsters roam outside fences here)
        for (int gx = 6; gx <= 22; gx += 4) for (int gz = 42; gz <= 58; gz += 5) {
            w.setBlockState(new BlockPos(bx + gx, gy - 1, bz + gz), Blocks.COARSE_DIRT.getDefaultState());
            w.setBlockState(new BlockPos(bx + gx, gy, bz + gz), Blocks.MOSSY_COBBLESTONE_WALL.getDefaultState());
            if ((gx + gz) % 3 == 0) w.setBlockState(new BlockPos(bx + gx, gy + 1, bz + gz), Blocks.SOUL_LANTERN.getDefaultState());
        }

        // Creepy Swing Set & Sandpit in Southeast Field
        for (int dx = 42; dx <= 54; dx++) for (int dz = 44; dz <= 54; dz++)
            w.setBlockState(new BlockPos(bx + dx, gy - 1, bz + dz), Blocks.SAND.getDefaultState());
        for (int dy = 0; dy < 4; dy++) {
            w.setBlockState(new BlockPos(bx + 45, gy + dy, bz + 48), Blocks.DARK_OAK_FENCE.getDefaultState());
            w.setBlockState(new BlockPos(bx + 51, gy + dy, bz + 48), Blocks.DARK_OAK_FENCE.getDefaultState());
        }
        for (int dx = 45; dx <= 51; dx++) w.setBlockState(new BlockPos(bx + dx, gy + 4, bz + 48), Blocks.DARK_OAK_FENCE.getDefaultState());
        w.setBlockState(new BlockPos(bx + 47, gy + 3, bz + 48), Blocks.CHAIN.getDefaultState());
        w.setBlockState(new BlockPos(bx + 49, gy + 3, bz + 48), Blocks.CHAIN.getDefaultState());
        w.setBlockState(new BlockPos(bx + 47, gy + 2, bz + 48), Blocks.CHAIN.getDefaultState());
    }
}
