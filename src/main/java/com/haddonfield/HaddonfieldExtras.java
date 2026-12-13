package com.haddonfield;
import java.util.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.*;
import net.minecraft.item.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.Heightmap;

public class HaddonfieldExtras {
    private static final Set<Long> EXTRA_SECTORS = new HashSet<>();
    private static final Map<BlockPos, Long> DOORBELL_CD = new HashMap<>();

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient || hand != Hand.MAIN_HAND) return ActionResult.PASS;
            BlockPos pos = hitResult.getBlockPos();
            if (world.getBlockState(pos).isOf(Blocks.JACK_O_LANTERN)) {
                long now = world.getTime();
                if (now - DOORBELL_CD.getOrDefault(pos, -200L) < 120) return ActionResult.SUCCESS;
                DOORBELL_CD.put(pos, now);

                world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 1.0f, 1.2f);
                world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 1.0f, 0.95f);

                if (world instanceof ServerWorld sw) {
                    sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.05);
                    ItemStack treat = createRandomTreat(sw.random.nextInt(3));
                    Block.dropStack(sw, pos.up(), treat);
                }
                player.sendMessage(Text.literal("Trick or Treat! You received Halloween Candy!").formatted(Formatting.GOLD), true);
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
    }

    private static ItemStack createRandomTreat(int type) {
        if (type == 0) {
            ItemStack candy = new ItemStack(Items.HONEY_BOTTLE);
            candy.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Candy Corn").formatted(Formatting.GOLD, Formatting.BOLD));
            return candy;
        } else if (type == 1) {
            ItemStack apple = new ItemStack(Items.APPLE);
            apple.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Caramel Apple").formatted(Formatting.RED, Formatting.BOLD));
            return apple;
        } else {
            ItemStack pie = new ItemStack(Items.PUMPKIN_PIE);
            pie.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Pumpkin Spice Treat").formatted(Formatting.YELLOW, Formatting.BOLD));
            return pie;
        }
    }

    public static void tick(ServerWorld w, ServerPlayerEntity p) {
        if (w.getTime() % 220 == 0 && w.random.nextInt(2) == 0) {
            int pick = w.random.nextInt(3);
            if (pick == 0) w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 0.35f, 0.8f);
            else if (pick == 1) w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_WOLF_HOWL, SoundCategory.AMBIENT, 0.45f, 0.75f);
            else w.playSound(null, p.getBlockPos(), SoundEvents.AMBIENT_CAVE.value(), SoundCategory.AMBIENT, 0.5f, 0.9f);
        }

        int sx = Math.floorDiv(p.getBlockX(), 128), sz = Math.floorDiv(p.getBlockZ(), 128);
        long key = (((long) sx) << 32) ^ (sz & 0xffffffffL);
        if (!EXTRA_SECTORS.add(key)) return;

        int bx = sx * 128 + 12, bz = sz * 128 + 12;
        int gy = Math.max(63, w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, bx, bz));

        for (int dx = 0; dx < 10; dx++) {
            for (int dz = 0; dz < 10; dz++) {
                boolean border = dx == 0 || dx == 9 || dz == 0 || dz == 9;
                BlockPos pos = new BlockPos(bx + dx, gy, bz + dz);
                if (border && !(dx == 4 || dx == 5)) {
                    w.setBlockState(pos, Blocks.IRON_BARS.getDefaultState());
                } else if (!border && dx % 3 == 1 && dz % 3 == 1) {
                    w.setBlockState(pos, Blocks.MOSSY_COBBLESTONE_WALL.getDefaultState());
                    w.setBlockState(pos.up(), Blocks.SOUL_LANTERN.getDefaultState());
                }
            }
        }

        for (int i = 0; i < 2; i++) {
            CatEntity cat = new CatEntity(EntityType.CAT, w);
            cat.refreshPositionAndAngles(bx + 14 + i * 8, gy, bz + 14, 0, 0);
            Registries.CAT_VARIANT.getEntry(CatVariant.ALL_BLACK).ifPresent(cat::setVariant);
            cat.setPersistent();
            w.spawnEntity(cat);
        }

        Item[] masks = { Items.CARVED_PUMPKIN, Items.SKELETON_SKULL, Items.ZOMBIE_HEAD };
        String[] costumes = { "Pumpkin Kid", "Skeleton Trick-or-Treater", "Monster Trick-or-Treater" };
        for (int i = 0; i < 3; i++) {
            VillagerEntity kid = new VillagerEntity(EntityType.VILLAGER, w);
            kid.refreshPositionAndAngles(bx + 16 + i * 10, gy, bz + 32, 0, 0);
            kid.setBaby(true);
            kid.setCustomName(Text.literal(costumes[i]).formatted(Formatting.GOLD));
            kid.setCustomNameVisible(true);
            kid.equipStack(EquipmentSlot.HEAD, new ItemStack(masks[i]));
            kid.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.LANTERN));
            kid.setPersistent();
            w.spawnEntity(kid);
        }
    }
}
