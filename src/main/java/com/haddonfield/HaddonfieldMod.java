package com.haddonfield;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public class HaddonfieldMod implements ModInitializer {
    public static final EntityType<MichaelMyersEntity> MICHAEL_MYERS = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of("haddonfield_horror", "michael_myers"),
        EntityType.Builder.create(MichaelMyersEntity::new, SpawnGroup.MONSTER).dimensions(0.6f, 1.95f).build()
    );

    private static final Map<UUID, UUID> SHAPES = new HashMap<>();
    private static final Map<UUID, Integer> CHASE_TICKS = new HashMap<>();
    private static final Map<UUID, Integer> GRACE_TICKS = new HashMap<>();
    private static final float[] PIANO_NOTES = {1.498f, 1.0f, 1.0f, 1.498f, 1.0f, 1.0f, 1.498f, 1.0f, 1.587f, 1.0f};

    @Override public void onInitialize() {
        FabricDefaultAttributeRegistry.register(MICHAEL_MYERS, MichaelMyersEntity.createAttributes());
        HaddonfieldExtras.register();

        ServerTickEvents.END_WORLD_TICK.register(w -> {
            w.getGameRules().get(GameRules.DO_DAYLIGHT_CYCLE).set(false, w.getServer());
            w.setTimeOfDay(18000L);
            for (ServerPlayerEntity p : w.getPlayers()) {
                HaddonfieldTown.build(w, p.getBlockPos());
                HaddonfieldExtras.tick(w, p);
                tickMyers(w, p);
            }
        });
    }

    private void tickMyers(ServerWorld w, ServerPlayerEntity p) {
        UUID id = p.getUuid();
        // Give player 45 seconds (900 ticks) of peace when joining so you never get spawn-killed
        int grace = GRACE_TICKS.computeIfAbsent(id, k -> 900);
        if (grace > 0) {
            GRACE_TICKS.put(id, grace - 1);
            return;
        }

        MichaelMyersEntity s = (SHAPES.containsKey(id) && w.getEntity(SHAPES.get(id)) instanceof MichaelMyersEntity m && m.isAlive()) ? m : null;
        if (s == null) SHAPES.remove(id);

        // Spawn 28 blocks down the street every ~45 seconds (900 ticks)
        if (s == null && w.getTime() % 900 == 0) {
            Vec3d lk = p.getRotationVec(1.0f);
            BlockPos pos = w.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                BlockPos.ofFloored(p.getX() + lk.x * 28 + 4, p.getY(), p.getZ() + lk.z * 28 + 4));
            s = new MichaelMyersEntity(MICHAEL_MYERS, w);
            s.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
            s.setCustomName(Text.literal("Michael Myers").formatted(Formatting.DARK_RED, Formatting.BOLD));
            s.setCustomNameVisible(true);
            s.setPersistent();
            w.spawnEntity(s);
            SHAPES.put(id, s.getUuid());
        }

        if (s != null) {
            if (s.distanceTo(p) < 28.0 && p.canSee(s)) CHASE_TICKS.put(id, 140);
            int chase = CHASE_TICKS.getOrDefault(id, 0);
            if (chase > 0) {
                CHASE_TICKS.put(id, chase - 1);
                if (w.getTime() % 4 == 0) {
                    int step = (int) ((w.getTime() / 4) % 10);
                    float pitch = PIANO_NOTES[step];
                    w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_NOTE_BLOCK_HARP.value(), SoundCategory.MASTER, 1.0f, pitch);
                    w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.MASTER, 0.8f, pitch);
                    if (step == 0 || step == 3 || step == 6) {
                        w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.MASTER, 1.0f, 0.55f);
                    }
                }
                if (w.getTime() % 20 == 0) {
                    w.spawnParticles(ParticleTypes.LARGE_SMOKE, s.getX(), s.getY() + 1.0, s.getZ(), 5, 0.25, 0.5, 0.25, 0.01);
                }
            }
        }
    }
}
