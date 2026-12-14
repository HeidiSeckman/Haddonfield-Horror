package com.haddonfield;
import java.util.*;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.block.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.*;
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

public class HaddonfieldExtras {
    private static final Map<BlockPos, Long> DOORBELL_CD = new HashMap<>();
    private static final Map<UUID, Long> PARENT_CD = new HashMap<>();

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient || hand != Hand.MAIN_HAND) return ActionResult.PASS;
            BlockPos pos = hitResult.getBlockPos();
            if (!world.getBlockState(pos).isOf(Blocks.JACK_O_LANTERN)) return ActionResult.PASS;

            long now = world.getTime();
            if (120 > now - DOORBELL_CD.getOrDefault(pos, -200L)) return ActionResult.SUCCESS;
            DOORBELL_CD.put(pos, now);

            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 1.0f, 1.2f);
            if (world instanceof ServerWorld sw) {
                if (sw.random.nextInt(4) == 0) {
                    sw.playSound(null, pos, SoundEvents.ENTITY_WITCH_CELEBRATE, SoundCategory.HOSTILE, 1.0f, 0.6f);
                    player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 60, 0));
                    player.sendMessage(Text.literal("TRICK! You disturbed the spirits!").formatted(Formatting.DARK_RED, Formatting.BOLD), true);
                } else {
                    sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.05);
                    Block.dropStack(sw, pos.up(), createRandomTreat(sw.random.nextInt(3)));
                    player.sendMessage(Text.literal("Trick or Treat! You received Halloween Candy!").formatted(Formatting.GOLD), true);
                }
            }
            return ActionResult.SUCCESS;
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient || hand != Hand.MAIN_HAND) return ActionResult.PASS;
            if (entity instanceof VillagerEntity v && v.hasCustomName() && v.getCustomName().getString().contains("Parent")) {
                long now = world.getTime();
                if (100 > now - PARENT_CD.getOrDefault(v.getUuid(), -200L)) return ActionResult.SUCCESS;
                PARENT_CD.put(v.getUuid(), now);
                if (world instanceof ServerWorld sw) {
                    sw.playSound(null, v.getBlockPos(), SoundEvents.ENTITY_VILLAGER_YES, SoundCategory.NEUTRAL, 1.0f, 1.1f);
                    sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + 1.5, v.getZ(), 8, 0.3, 0.3, 0.3, 0.05);
                    v.dropStack(createRandomTreat(sw.random.nextInt(3)));
                    player.sendMessage(Text.literal("Happy Halloween! Here is some candy!").formatted(Formatting.AQUA, Formatting.BOLD), true);
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
    }

    public static void spawnSuburbanNPCs(ServerWorld w, int bx, int gy, int bz) {
        for (int[] pc : new int[][]{{bx + 9, bz + 23}, {bx + 42, bz + 40}}) {
            VillagerEntity parent = new VillagerEntity(EntityType.VILLAGER, w);
            parent.refreshPositionAndAngles(pc[0] + 0.5, gy, pc[1] + 0.5, 0, 0);
            parent.setCustomName(Text.literal("Neighborhood Parent").formatted(Formatting.AQUA));
            parent.setCustomNameVisible(true);
            parent.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.PLAYER_HEAD));
            ItemStack sweater = new ItemStack(Items.LEATHER_CHESTPLATE);
            sweater.set(DataComponentTypes.DYED_COLOR, new DyedColorComponent(0xF9801D, false));
            parent.equipStack(EquipmentSlot.CHEST, sweater);
            parent.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.PUMPKIN_PIE));
            parent.setPersistent();
            w.spawnEntity(parent);
        }

        Item[] masks = {Items.CARVED_PUMPKIN, Items.SKELETON_SKULL, Items.ZOMBIE_HEAD, Items.CREEPER_HEAD};
        String[] names = {"Pumpkin Kid", "Skeleton Trick-or-Treater", "Zombie Kid", "Creeper Trick-or-Treater"};
        int[][] kids = {{bx + 10, bz + 28}, {bx + 22, bz + 28}, {bx + 42, bz + 36}, {bx + 54, bz + 36}};
        for (int i = 0; 4 > i; i++) {
            VillagerEntity kid = new VillagerEntity(EntityType.VILLAGER, w);
            kid.refreshPositionAndAngles(kids[i][0] + 0.5, gy, kids[i][1] + 0.5, 0, 0);
            kid.setBaby(true);
            kid.setCustomName(Text.literal(names[i]).formatted(Formatting.GOLD));
            kid.setCustomNameVisible(true);
            kid.equipStack(EquipmentSlot.HEAD, new ItemStack(masks[i]));
            kid.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.LANTERN));
            kid.setPersistent();
            w.spawnEntity(kid);
        }

        for (int[] cc : new int[][]{{bx + 14, bz + 25}, {bx + 46, bz + 25}, {bx + 20, bz + 39}}) {
            CatEntity cat = new CatEntity(EntityType.CAT, w);
            cat.refreshPositionAndAngles(cc[0] + 0.5, gy, cc[1] + 0.5, 0, 0);
            Registries.CAT_VARIANT.getEntry(CatVariant.ALL_BLACK).ifPresent(cat::setVariant);
            cat.setPersistent();
            w.spawnEntity(cat);
        }
    }

    private static ItemStack createRandomTreat(int type) {
        ItemStack stack = new ItemStack(type == 0 ? Items.HONEY_BOTTLE : (type == 1 ? Items.APPLE : Items.PUMPKIN_PIE));
        String name = type == 0 ? "Candy Corn" : (type == 1 ? "Caramel Apple" : "Pumpkin Spice Treat");
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(name).formatted(Formatting.GOLD, Formatting.BOLD));
        return stack;
    }

    public static void tick(ServerWorld w, ServerPlayerEntity p) {
        if (w.getTime() % 10 == 0) {
            double fx = p.getX() + (w.random.nextDouble() - 0.5) * 28.0;
            double fz = p.getZ() + (w.random.nextDouble() - 0.5) * 28.0;
            w.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, fx, 64.2, fz, 1, 1.5, 0.1, 1.5, 0.002);
            w.spawnParticles(ParticleTypes.ASH, p.getX(), p.getY() + 2.0, p.getZ(), 4, 10.0, 3.0, 10.0, 0.01);
        }
        if (w.getTime() % 200 == 0 && w.random.nextInt(2) == 0) {
            int pick = w.random.nextInt(3);
            if (pick == 0) w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 0.45f, 0.75f);
            else if (pick == 1) w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_WOLF_HOWL, SoundCategory.AMBIENT, 0.5f, 0.7f);
            else w.playSound(null, p.getBlockPos(), SoundEvents.AMBIENT_CAVE.value(), SoundCategory.AMBIENT, 0.65f, 0.85f);
        }
    }
}
