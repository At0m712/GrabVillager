package atom.grabvillager.core;

import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.duck.IThrownVillager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public class FlightPhysics {

    private static final int INITIAL_THROWN_TICKS = 100;
    private static final int MAX_FLIGHT_TICKS = 300;
    private static final int SOUND_INTERVAL_TICKS = 8;

    // Handles airborne effects, mid-air catch, soft block bounce, cliff-fall protection, and landing
    public static int tickFlight(ServerLevel level, LivingEntity entity, IThrownVillager state,
                                 int thrownTicks, int totalTicks) {
        entity.resetFallDistance();

        // If entity mounted a vehicle or entered lava, end flight cleanly
        if (entity.getVehicle() != null || entity.isInLava()) {
            endFlight(state);
            return 0;
        }

        boolean isBaby = entity.isBaby();
        boolean hasBounced = state.grabvillager$hasBounced();
        int graceTicks = state.grabvillager$getBounceGraceTicks();
        boolean inBounceGrace = graceTicks > 0;
        if (inBounceGrace) {
            state.grabvillager$setBounceGraceTicks(graceTicks - 1);
        }

        boolean inWaterNow = entity.isInWater() || level.getFluidState(entity.blockPosition()).is(FluidTags.WATER);

        if (inBounceGrace || (!entity.onGround() && !inWaterNow)) {
            // Co-op Catch Mechanic: empty-handed friend catches the thrown villager mid-air
            if (GrabVillagerConfig.allowCatchMechanic && !hasBounced && totalTicks >= 3) {
                if (tryMidAirCatch(level, entity, state.grabvillager$getThrower(), isBaby)) {
                    endFlight(state);
                    return 0;
                }
            }

            spawnFlightParticles(level, entity, isBaby);

            if (!hasBounced && thrownTicks % SOUND_INTERVAL_TICKS == 0) {
                playFlightSound(level, entity, thrownTicks, isBaby);
            }

            // Extend fall protection while still falling (e.g. off a cliff), capped at 15s
            if (thrownTicks == 0 && entity.getY() > level.getMinY() && totalTicks < MAX_FLIGHT_TICKS) {
                return 1;
            }
            return thrownTicks;
        }

        // Soft block cushion & playful bounce on Hay Bale, Bed, Water, Mud, Slime, Honey, Wool
        if (GrabVillagerConfig.allowSoftBounce && !hasBounced && trySoftBounce(level, entity, state, inWaterNow, isBaby)) {
            return Math.max(thrownTicks, 15);
        }

        handleLanding(level, entity, isBaby);
        endFlight(state);
        return 0;
    }

    private static void endFlight(IThrownVillager state) {
        state.grabvillager$setHasBounced(false);
        state.grabvillager$setBounceGraceTicks(0);
        state.grabvillager$setThrower(null);
    }

    private static boolean tryMidAirCatch(ServerLevel level, LivingEntity entity, UUID thrower, boolean isBaby) {
        AABB catchBox = entity.getBoundingBox().inflate(0.75, 0.5, 0.75);
        List<ServerPlayer> nearbyCatchers = level.getEntitiesOfClass(ServerPlayer.class, catchBox, p -> {
            if (!p.isAlive() || p.isSpectator()) return false;
            if (p.isSleeping() || p.isFallFlying() || p.getVehicle() != null) return false;
            if (thrower != null && p.getUUID().equals(thrower)) return false;
            if (!p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty()) return false;
            if (!p.getPassengers().isEmpty()) return false;
            if (!p.hasLineOfSight(entity)) return false;
            return level.mayInteract(p, p.blockPosition());
        });

        if (nearbyCatchers.isEmpty()) {
            return false;
        }

        ServerPlayer catcher = nearbyCatchers.get(0);
        entity.setDeltaMovement(Vec3.ZERO);
        boolean caught = entity.startRiding(catcher, true, true);
        if (!caught) {
            return false;
        }

        level.getChunkSource().sendToTrackingPlayersAndSelf(
                catcher, new ClientboundSetPassengersPacket(catcher)
        );

        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, catcher.getX(), catcher.getY() + 1.2, catcher.getZ(), 8, 0.25, 0.25, 0.25, 0.05);
        level.sendParticles(ParticleTypes.HEART, catcher.getX(), catcher.getY() + 1.5, catcher.getZ(), 3, 0.2, 0.2, 0.2, 0.02);

        GrabManager.playModSound(level, catcher.getX(), catcher.getY(), catcher.getZ(),
                SoundEvents.ITEM_PICKUP, catcher.getSoundSource(), 1.0f, 1.2f);
        float catchPitch = isBaby ? 1.6f : 1.3f;
        GrabManager.playMobVoice(level, catcher.getX(), catcher.getY(), catcher.getZ(),
                GrabManager.getLandingSound(entity), entity.getSoundSource(), 1.0f, catchPitch);
        return true;
    }

    private static boolean trySoftBounce(ServerLevel level, LivingEntity entity, IThrownVillager state,
                                         boolean inWater, boolean isBaby) {
        BlockPos feet = entity.blockPosition();
        BlockState stateAt = level.getBlockState(feet);
        BlockState stateBelow = level.getBlockState(feet.below());

        if (!isSoftBlock(stateAt, inWater) && !isSoftBlock(stateBelow, inWater)) {
            return false;
        }

        state.grabvillager$setHasBounced(true);
        state.grabvillager$setBounceGraceTicks(5);
        entity.resetFallDistance();

        double x = entity.getX();
        double y = entity.getY();
        double z = entity.getZ();
        double bounceY;

        if (stateAt.is(BlockTags.BEDS) || stateBelow.is(BlockTags.BEDS)
                || stateAt.is(Blocks.SLIME_BLOCK) || stateBelow.is(Blocks.SLIME_BLOCK)) {
            bounceY = 0.48D;
            GrabManager.playModSound(level, x, y, z, SoundEvents.SLIME_SQUISH, entity.getSoundSource(), 1.0f, 1.2f);
            level.sendParticles(ParticleTypes.ITEM_SLIME, x, y + 0.2, z, 8, 0.2, 0.1, 0.2, 0.05);
        } else if (inWater) {
            bounceY = 0.32D;
            GrabManager.playModSound(level, x, y, z, SoundEvents.GENERIC_SPLASH, entity.getSoundSource(), 0.9f, 1.2f);
            level.sendParticles(ParticleTypes.SPLASH, x, y + 0.3, z, 10, 0.25, 0.1, 0.25, 0.05);
            level.sendParticles(ParticleTypes.BUBBLE, x, y + 0.2, z, 6, 0.2, 0.1, 0.2, 0.02);
        } else if (stateAt.is(Blocks.HAY_BLOCK) || stateBelow.is(Blocks.HAY_BLOCK)) {
            bounceY = 0.36D;
            GrabManager.playModSound(level, x, y, z, SoundEvents.GRASS.fallSound().map(Holder::value).orElse(null), entity.getSoundSource(), 1.0f, 1.0f);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.3, z, 6, 0.2, 0.1, 0.2, 0.02);
            level.sendParticles(ParticleTypes.POOF, x, y + 0.2, z, 4, 0.15, 0.05, 0.15, 0.02);
        } else if (stateAt.is(Blocks.MUD) || stateBelow.is(Blocks.MUD)) {
            bounceY = 0.26D;
            GrabManager.playModSound(level, x, y, z, SoundEvents.MUD.fallSound().map(Holder::value).orElse(null), entity.getSoundSource(), 1.0f, 1.1f);
            level.sendParticles(ParticleTypes.POOF, x, y + 0.2, z, 5, 0.15, 0.05, 0.15, 0.02);
        } else {
            bounceY = 0.34D;
            GrabManager.playModSound(level, x, y, z, SoundEvents.WOOL.fallSound().map(Holder::value).orElse(null), entity.getSoundSource(), 1.0f, 1.1f);
            level.sendParticles(ParticleTypes.POOF, x, y + 0.2, z, 4, 0.15, 0.05, 0.15, 0.02);
        }

        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x * 0.45D, bounceY, motion.z * 0.45D);
        entity.setOnGround(false);
        entity.syncVelocity = true;
        level.getChunkSource().sendToTrackingPlayersAndSelf(
                entity, new ClientboundSetEntityMotionPacket(entity)
        );

        float pitch = isBaby ? 1.65f : 1.15f;
        GrabManager.playMobVoice(level, x, y, z,
                GrabManager.getLandingSound(entity), entity.getSoundSource(), 0.9f, pitch);
        return true;
    }

    private static boolean isSoftBlock(BlockState state, boolean inWater) {
        if (inWater) return true;
        if (state.is(Blocks.HAY_BLOCK)) return true;
        if (state.is(Blocks.MUD)) return true;
        if (state.is(Blocks.SLIME_BLOCK) || state.is(Blocks.HONEY_BLOCK)) return true;
        if (state.is(BlockTags.BEDS)) return true;
        return state.is(BlockTags.WOOL);
    }

    private static void spawnFlightParticles(ServerLevel level, LivingEntity entity, boolean isBaby) {
        RandomSource random = entity.getRandom();
        double x = entity.getX();
        double y = entity.getY();
        double z = entity.getZ();

        level.sendParticles(ParticleTypes.CLOUD, x, y + 0.4, z, 2, 0.08, 0.08, 0.08, 0.01);
        level.sendParticles(ParticleTypes.CRIT, x, y + 0.5, z, 1, 0.08, 0.08, 0.08, 0.04);

        if (isBaby && atom.grabvillager.config.GrabVillagerConfig.babyThrowCelebration) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.4, z, 2, 0.12, 0.12, 0.12, 0.02);
            if (random.nextFloat() < 0.35f) {
                level.sendParticles(ParticleTypes.HEART, x, y + 0.5, z, 1, 0.08, 0.08, 0.08, 0.01);
            }
        } else if (random.nextFloat() < 0.25f) {
            var particle = entity instanceof ZombieVillager ? ParticleTypes.SMOKE : ParticleTypes.HAPPY_VILLAGER;
            level.sendParticles(particle, x, y + 0.6, z, 1, 0.05, 0.05, 0.05, 0.02);
        }
    }

    private static void playFlightSound(ServerLevel level, LivingEntity entity, int thrownTicks, boolean isBaby) {
        float pitch;
        if (isBaby) {
            pitch = 1.5f + (entity.getRandom().nextFloat() * 0.3f);
        } else {
            float progress = Math.min(1.0f, (INITIAL_THROWN_TICKS - thrownTicks) / 75.0f);
            pitch = Math.max(0.55f, 1.4f - (progress * 0.8f));
        }

        GrabManager.playMobVoice(level, entity.getX(), entity.getY(), entity.getZ(),
                GrabManager.getFlightSound(entity), entity.getSoundSource(), 0.9f, pitch);
    }

    private static void handleLanding(ServerLevel level, LivingEntity entity, boolean isBaby) {
        entity.resetFallDistance();
        double x = entity.getX();
        double y = entity.getY();
        double z = entity.getZ();

        level.sendParticles(ParticleTypes.POOF, x, y + 0.2, z, 6, 0.2, 0.05, 0.2, 0.03);
        if (isBaby && atom.grabvillager.config.GrabVillagerConfig.babyThrowCelebration) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.3, z, 6, 0.15, 0.15, 0.15, 0.02);
        }

        float pitch = isBaby ? 1.6f : 1.1f;
        GrabManager.playMobVoice(level, x, y, z,
                GrabManager.getLandingSound(entity), entity.getSoundSource(), 1.0f, pitch);
    }
}
