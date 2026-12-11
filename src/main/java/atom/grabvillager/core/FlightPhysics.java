package atom.grabvillager.core;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;

public class FlightPhysics {

    private static final int INITIAL_THROWN_TICKS = 100;
    private static final int MAX_FLIGHT_TICKS = 300;
    private static final int SOUND_INTERVAL_TICKS = 8;

    // Handles airborne effects, cliff-fall protection, and soft landing; returns updated thrownTicks
    public static int tickFlight(ServerLevel level, LivingEntity entity, int thrownTicks, int totalTicks) {
        entity.resetFallDistance();
        boolean isBaby = entity.isBaby();

        if (isAirborne(entity)) {
            spawnFlightParticles(level, entity, isBaby);

            if (thrownTicks % SOUND_INTERVAL_TICKS == 0) {
                playFlightSound(level, entity, thrownTicks, isBaby);
            }

            // Extend fall protection while still falling (e.g. off a cliff), capped at 15s
            if (thrownTicks == 0 && entity.getY() > level.getMinY() && totalTicks < MAX_FLIGHT_TICKS) {
                return 1;
            }
            return thrownTicks;
        }

        handleLanding(level, entity, isBaby);
        return 0;
    }

    private static boolean isAirborne(LivingEntity entity) {
        return !entity.onGround()
                && !entity.isInWater()
                && !entity.isInLava()
                && entity.getVehicle() == null;
    }

    private static void spawnFlightParticles(ServerLevel level, LivingEntity entity, boolean isBaby) {
        RandomSource random = entity.getRandom();
        double x = entity.getX();
        double y = entity.getY();
        double z = entity.getZ();

        level.sendParticles(ParticleTypes.CLOUD, x, y + 0.4, z, 2, 0.08, 0.08, 0.08, 0.01);
        level.sendParticles(ParticleTypes.CRIT, x, y + 0.5, z, 1, 0.08, 0.08, 0.08, 0.04);

        if (isBaby) {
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
            // Apply Doppler pitch shift over flight duration
            float progress = Math.min(1.0f, (INITIAL_THROWN_TICKS - thrownTicks) / 75.0f);
            pitch = Math.max(0.55f, 1.4f - (progress * 0.8f));
        }

        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                GrabManager.getFlightSound(entity), entity.getSoundSource(), 0.9f, pitch);
    }

    private static void handleLanding(ServerLevel level, LivingEntity entity, boolean isBaby) {
        entity.resetFallDistance();
        double x = entity.getX();
        double y = entity.getY();
        double z = entity.getZ();

        level.sendParticles(ParticleTypes.POOF, x, y + 0.2, z, 6, 0.2, 0.05, 0.2, 0.03);
        if (isBaby) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y + 0.3, z, 6, 0.15, 0.15, 0.15, 0.02);
        }

        float pitch = isBaby ? 1.6f : 1.1f;
        level.playSound(null, x, y, z,
                GrabManager.getLandingSound(entity), entity.getSoundSource(), 1.0f, pitch);
    }
}