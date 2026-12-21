package atom.grabvillager.client;

import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.logic.GrabVillagerLogic;
import atom.grabvillager.network.ChargeSyncPayload;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GrabVillagerClientLogic {

    public static final int MAX_THROW_ANIM_TICKS = 10;

    private static final Map<UUID, Integer> THROW_ANIM_TICKS = new ConcurrentHashMap<>();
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
}
