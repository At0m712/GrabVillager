package atom.grabvillager.client;

import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.logic.GrabVillagerLogic;
import atom.grabvillager.network.ChargeSyncPayload;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GrabVillagerClientLogic {

    public static final int MAX_THROW_ANIM_TICKS = 10;

    // Tracks remaining throw animation ticks per player UUID
    private static final Map<UUID, Integer> THROW_ANIM_TICKS = new ConcurrentHashMap<>();
    // Smoothed previous/current tick charge progress for 60/144+ FPS interpolation
    private static final Map<UUID, Float> PREV_RENDER_CHARGE = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> CURR_RENDER_CHARGE = new ConcurrentHashMap<>();

    private static float chargeProgress = 0.0f;
    private static float prevLocalCharge = 0.0f;
    private static float lastSyncedCharge = 0.0f;
    private static int ticksHeld = 0;
    private static boolean wasDown = false;
    private static boolean playedFullChargeDing = false;

    public static float getChargeProgress() {
        return chargeProgress;
    }

    public static int getTicksHeld() {
        return ticksHeld;
    }

    public static float getInterpolatedCharge(UUID playerId, float partialTick) {
        if (playerId == null) return 0.0f;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && playerId.equals(mc.player.getUUID())) {
            return Mth.lerp(partialTick, prevLocalCharge, chargeProgress);
        }
        float prev = PREV_RENDER_CHARGE.getOrDefault(playerId, 0.0f);
        float curr = CURR_RENDER_CHARGE.getOrDefault(playerId, 0.0f);
        return Mth.lerp(partialTick, prev, curr);
    }

    public static float getInterpolatedThrowProgress(UUID playerId, float partialTick) {
        if (playerId == null) return -1.0f;
        int ticks = THROW_ANIM_TICKS.getOrDefault(playerId, 0);
        if (ticks <= 0) return -1.0f;
        float smoothTicks = Math.max(0.0f, ticks - partialTick);
        return Math.clamp(1.0f - (smoothTicks / (float) MAX_THROW_ANIM_TICKS), 0.0f, 1.0f);
    }

    public static void triggerThrowAnim(UUID playerId) {
        if (playerId != null) {
            THROW_ANIM_TICKS.put(playerId, MAX_THROW_ANIM_TICKS);
        }
    }

    public static int getThrowAnimTicks(UUID playerId) {
        if (playerId == null) return 0;
        return THROW_ANIM_TICKS.getOrDefault(playerId, 0);
    }

    public static void clearClientState() {
        THROW_ANIM_TICKS.clear();
        PREV_RENDER_CHARGE.clear();
        CURR_RENDER_CHARGE.clear();
        reset();
        prevLocalCharge = 0.0f;
        lastSyncedCharge = 0.0f;
        wasDown = false;
    }

    public interface DropCallback {
        void execute(boolean isThrow, float charge);
    }

    public static void tick(DropCallback callback) {
        // Advance throw animations for all tracked players
        if (!THROW_ANIM_TICKS.isEmpty()) {
            THROW_ANIM_TICKS.replaceAll((id, ticks) -> ticks - 1);
            THROW_ANIM_TICKS.values().removeIf(ticks -> ticks <= 0);
        }

        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            clearClientState();
            return;
        }

        UUID playerId = client.player.getUUID();
        prevLocalCharge = chargeProgress;

        // Smooth remote player charge interpolation
        if (client.level != null) {
            Set<UUID> seen = new HashSet<>();
            for (var p : client.level.players()) {
                UUID id = p.getUUID();
                if (id.equals(playerId)) continue;
                seen.add(id);
                float target = GrabVillagerLogic.getChargeProgress(id);
                float curr = CURR_RENDER_CHARGE.getOrDefault(id, 0.0f);
                float next = Math.abs(target - curr) < 0.005f ? target : Mth.lerp(0.45f, curr, target);
                PREV_RENDER_CHARGE.put(id, curr);
                if (next <= 0.001f && target <= 0.001f) {
                    CURR_RENDER_CHARGE.remove(id);
                    PREV_RENDER_CHARGE.remove(id);
                } else {
                    CURR_RENDER_CHARGE.put(id, next);
                }
            }
            CURR_RENDER_CHARGE.keySet().retainAll(seen);
            PREV_RENDER_CHARGE.keySet().retainAll(seen);
        }

        // Cancel charge cleanly if a screen/GUI is opened or mouse is ungrabbed
        if (client.gui.screen() != null || !client.mouseHandler.isMouseGrabbed()) {
            reset();
            wasDown = false;
            GrabVillagerLogic.setChargeProgress(playerId, 0.0f);
            syncChargeIfNeeded(playerId);
            return;
        }

        boolean isCarrying = GrabVillagerLogic.isCarryingVillager(client.player);
        boolean isDown = isCarrying && GrabVillagerClient.dropKey.isDown();

        if (!GrabVillagerConfig.enableThrowing) {
            // Immediate gentle drop when throwing is disabled on server/config
            if (isDown && !wasDown) {
                callback.execute(false, 0.0f);
            }
            reset();
            wasDown = isDown;
            GrabVillagerLogic.setChargeProgress(playerId, 0.0f);
            syncChargeIfNeeded(playerId);
            return;
        }

        if (isDown) {
            ticksHeld++;
            chargeProgress = Math.min(1.0f, ticksHeld / (float) Math.max(1, GrabVillagerConfig.chargeTimeTicks));

            // Subtle "ding" when throw charge hits 100%
            if (chargeProgress >= 1.0f && !playedFullChargeDing) {
                playedFullChargeDing = true;
                if (GrabVillagerConfig.enableSounds
                        && GrabVillagerConfig.enableChargeDing
                        && GrabVillagerConfig.soundVolume > 0.001f
                        && client.level != null) {
                    client.level.playLocalSound(
                            client.player,
                            SoundEvents.EXPERIENCE_ORB_PICKUP,
                            SoundSource.PLAYERS,
                            0.28f * GrabVillagerConfig.soundVolume,
                            1.45f
                    );
                }
            }

            // Dotted parabolic trajectory preview every 2 ticks while charging
            if (GrabVillagerConfig.showTrajectoryPreview
                    && ticksHeld >= 3
                    && ticksHeld % 2 == 1
                    && client.level != null) {
                renderTrajectoryPreview(client.player, client.level, chargeProgress);
            }
        } else if (wasDown) {
            boolean isThrow = ticksHeld > 5;
            float finalCharge = isThrow ? chargeProgress : 0.0f;

            if (isThrow) {
                triggerThrowAnim(playerId);
            }

            callback.execute(isThrow, finalCharge);
            reset();
            lastSyncedCharge = 0.0f;
            GrabVillagerLogic.setChargeProgress(playerId, 0.0f);
        } else {
            reset();
        }

        wasDown = isDown;

        GrabVillagerLogic.setChargeProgress(playerId, chargeProgress);
        syncChargeIfNeeded(playerId);
    }

    private static void syncChargeIfNeeded(UUID playerId) {
        if (Math.abs(chargeProgress - lastSyncedCharge) > 0.01f
                || (chargeProgress == 0.0f && lastSyncedCharge != 0.0f)) {
            if (Minecraft.getInstance().getConnection() != null) {
                ClientPacketDistributor.sendToServer(new ChargeSyncPayload(playerId, chargeProgress, false));
            }
            lastSyncedCharge = chargeProgress;
        }
    }

    private static void reset() {
        ticksHeld = 0;
        chargeProgress = 0.0f;
        playedFullChargeDing = false;
    }

    private static void renderTrajectoryPreview(LocalPlayer player, Level level, float charge) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 targetPos = eyePos.add(look.scale(0.8));
        HitResult hit = level.clip(new ClipContext(
                eyePos, targetPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player
        ));
        Vec3 dropPos = hit.getType() != HitResult.Type.MISS
                ? hit.getLocation().subtract(look.scale(0.2))
                : targetPos;

        Entity passenger = player.getFirstPassenger();
        double bbHeight = passenger != null ? passenger.getBbHeight() : 1.95;
        double bbWidth = passenger != null ? passenger.getBbWidth() : 0.6;
        double halfW = bbWidth * 0.45;
        double spawnY = Math.max(player.getY(), dropPos.y - (bbHeight * 0.5));
        Vec3 simPos = new Vec3(dropPos.x, spawnY, dropPos.z);

        float multiplier = GrabVillagerConfig.throwMultiplier;
        float velocity = (0.5f + (charge * 1.2f)) * multiplier;
        Vec3 simVel = new Vec3(look.x * velocity, (look.y * velocity) + 0.5D, look.z * velocity);

        for (int step = 0; step < 30; step++) {
            Vec3 nextPos = simPos.add(simVel);
            Vec3 rayStart = simPos.add(0.0, bbHeight * 0.4, 0.0);
            Vec3 rayEnd = nextPos.add(0.0, bbHeight * 0.4, 0.0);
            HitResult blockHit = level.clip(new ClipContext(
                    rayStart, rayEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player
            ));

            boolean boxBlocked = false;
            if (blockHit.getType() == HitResult.Type.MISS && step >= 1 && passenger != null) {
                AABB checkBox = new AABB(
                        nextPos.x - halfW, nextPos.y + 0.05, nextPos.z - halfW,
                        nextPos.x + halfW, nextPos.y + bbHeight * 0.95, nextPos.z + halfW
                );
                boxBlocked = !level.noCollision(passenger, checkBox);
            }

            Vec3 stepEnd = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : rayEnd;

            double dist = rayStart.distanceTo(stepEnd);
            int subSteps = Math.max(1, (int) Math.ceil(dist / 0.75));
            for (int s = 0; s < subSteps; s++) {
                double t = (double) s / (double) subSteps;
                double px = rayStart.x + (stepEnd.x - rayStart.x) * t;
                double py = rayStart.y + (stepEnd.y - rayStart.y) * t;
                double pz = rayStart.z + (stepEnd.z - rayStart.z) * t;

                level.addParticle(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 0, 0, 0);
            }

            if (blockHit.getType() != HitResult.Type.MISS || boxBlocked) {
                Vec3 impact = blockHit.getType() != HitResult.Type.MISS
                        ? blockHit.getLocation()
                        : nextPos.add(0.0, 0.1, 0.0);
                level.addParticle(ParticleTypes.HAPPY_VILLAGER, impact.x, impact.y + 0.1, impact.z, 0, 0.02, 0);
                level.addParticle(ParticleTypes.END_ROD, impact.x, impact.y + 0.05, impact.z, 0, 0, 0);
                break;
            }

            simPos = nextPos;
            simVel = new Vec3(simVel.x * 0.91, (simVel.y - 0.08) * 0.98, simVel.z * 0.91);
        }
    }
}
