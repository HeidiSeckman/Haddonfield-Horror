package com.haddonfield;
import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.*;
import net.minecraft.entity.mob.HostileEntity;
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
                clearMonstersInTown(w, p);
                tickMyers(w, p);
            }
        });
    }

    private void clearMonstersInTown(ServerWorld w, ServerPlayerEntity p) {
        if (w.getTime() % 20 != 0) return;
        Box area = p.getBoundingBox().expand(64);
        for (HostileEntity mob : w.getEntitiesByClass(HostileEntity.class, area, m -> !(m instanceof MichaelMyersEntity))) {
            int sx = Math.floorDiv(mob.getBlockX(), 64), sz = Math.floorDiv(mob.getBlockZ(), 64);
            int lx = Math.floorMod(mob.getBlockX(), 64), lz = Math.floorMod(mob.getBlockZ(), 64);
            int type = Math.floorMod(sx * 3 + sz * 5, 4);
            boolean onRoad = (lx >= 27 && lx <= 37) || (lz >= 27 && lz <= 37);
            boolean inSafeTown = (type != 0 && type != 1);
            if (onRoad || inSafeTown) mob.discard();
        }
    }

    private void tickMyers(ServerWorld w, ServerPlayerEntity p) {
        UUID id = p.getUuid();
        int grace = GRACE_TICKS.computeIfAbsent(id, k -> 600);
        if (grace > 0) { GRACE_TICKS.put(id, grace - 1); return; }

        MichaelMyersEntity s = (SHAPES.containsKey(id) && w.getEntity(SHAPES.get(id)) instanceof MichaelMyersEntity m && m.isAlive()) ? m : null;
        if (s == null) SHAPES.remove(id);

        if (s == null && w.getTime() % 800 == 0) {
            Vec3d lk = p.getRotationVec(1.0f);
            BlockPos pos = BlockPos.ofFloored(p.getX() + lk.x * 26 + 3, 64, p.getZ() + lk.z * 26 + 3);
            s = new MichaelMyersEntity(MICHAEL_MYERS, w);
            s.refreshPositionAndAngles(pos.getX() + 0.5, 64, pos.getZ() + 0.5, 0, 0);
            s.setCustomName(Text.literal("Michael Myers").formatted(Formatting.DARK_RED, Formatting.BOLD));
            s.setCustomNameVisible(true);
            s.setPersistent();
            w.spawnEntity(s);
            SHAPES.put(id, s.getUuid());
        }

        if (s != null) {
            double dist = s.distanceTo(p);
            if (dist < 30.0 && p.canSee(s)) CHASE_TICKS.put(id, 160);
            if (dist < 16.0 && w.getTime() % 30 == 0) {
                w.playSound(null, p.getBlockPos(), SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 0.9f, 0.8f);
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 50, 0, false, false));
            }
            int chase = CHASE_TICKS.getOrDefault(id, 0);
            if (chase > 0) {
                CHASE_TICKS.put(id, chase - 1);
                if (w.getTime() % 4 == 0) {
                    int step = (int) ((w.getTime() / 4) % 10);
                    float pitch = PIANO_NOTES[step];
                    w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_NOTE_BLOCK_HARP.value(), SoundCategory.MASTER, 1.0f, pitch);
                    if (step == 0 || step == 3 || step == 6) {
                        w.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.MASTER, 1.0f, 0.55f);
                    }
                }
                if (w.getTime() % 15 == 0) {
                    w.spawnParticles(ParticleTypes.LARGE_SMOKE, s.getX(), s.getY() + 1.0, s.getZ(), 6, 0.25, 0.5, 0.25, 0.01);
                }
            }
        }
    }
}
