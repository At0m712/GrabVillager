package atom.grabvillager.client;

import atom.grabvillager.core.GrabManager;
import atom.grabvillager.network.ChargeSyncPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ClientChargeHandler {

    public static final int MAX_THROW_ANIM_TICKS = 10;

    // Tracks remaining throw animation ticks per player UUID
    private static final Map<UUID, Integer> THROW_ANIM_TICKS = new ConcurrentHashMap<>();

    private static float chargeProgress = 0.0f;
    private static float lastSyncedCharge = 0.0f;
    private static int ticksHeld = 0;
    private static boolean wasDown = false;

    public static float getChargeProgress() {
        return chargeProgress;
    }

    public static void setChargeProgress(float progress) {
        chargeProgress = progress;
    }

    public static int getTicksHeld() {
        return ticksHeld;
    }

    public static void setTicksHeld(int ticks) {
        ticksHeld = ticks;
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
        reset();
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
        boolean isCarrying = GrabManager.isCarryingVillager(client.player);
        boolean isDown = isCarrying && GrabVillagerClient.dropKey.isDown();

        if (isDown) {
            ticksHeld++;
            chargeProgress = Math.min(1.0f, ticksHeld / 20.0f);
        } else if (wasDown) {
            // Release key: drop or throw based on hold duration
            boolean isThrow = ticksHeld > 5;
            float finalCharge = isThrow ? chargeProgress : 0.0f;

            if (isThrow) {
                triggerThrowAnim(playerId);
            }

            callback.execute(isThrow, finalCharge);
            reset();
            lastSyncedCharge = 0.0f;
            GrabManager.setChargeProgress(playerId, 0.0f);
        } else {
            reset();
        }

        wasDown = isDown;

        // Update local state and sync with server only when charge changes
        GrabManager.setChargeProgress(playerId, chargeProgress);
        if (Math.abs(chargeProgress - lastSyncedCharge) > 0.01f || (chargeProgress == 0.0f && lastSyncedCharge != 0.0f)) {
            ClientPlayNetworking.send(new ChargeSyncPayload(playerId, chargeProgress, false));
            lastSyncedCharge = chargeProgress;
        }
    }

    private static void reset() {
        ticksHeld = 0;
        chargeProgress = 0.0f;
    }
}