package atom.grabvillager.network;

import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.core.GrabManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public class ModNetworking {

    public static void registerCommon() {
        // Register C2S payloads
        PayloadTypeRegistry.serverboundPlay().register(
                VillagerDropPayload.PACKET_ID,
                VillagerDropPayload.PACKET_CODEC
        );
        PayloadTypeRegistry.serverboundPlay().register(
                ChargeSyncPayload.PACKET_ID,
                ChargeSyncPayload.PACKET_CODEC
        );

        // Register S2C payloads
        PayloadTypeRegistry.clientboundPlay().register(
                ChargeSyncPayload.PACKET_ID,
                ChargeSyncPayload.PACKET_CODEC
        );
        PayloadTypeRegistry.clientboundPlay().register(
                ConfigSyncPayload.PACKET_ID,
                ConfigSyncPayload.PACKET_CODEC
        );

        // Handle drop/throw requests and trigger remote throw animation
        ServerPlayNetworking.registerGlobalReceiver(VillagerDropPayload.PACKET_ID, (payload, context) -> {
            ServerPlayer sender = context.player();
            context.server().execute(() -> {
                boolean allowedThrow = payload.isThrow() && GrabVillagerConfig.enableThrowing;
                boolean canThrow = allowedThrow && GrabManager.isCarryingVillager(sender);
                GrabManager.handleDropOrThrow(sender, allowedThrow, payload.charge(), payload.multiplier());
                broadcastCharge(sender, 0.0f, canThrow);
            });
        });

        // Relay charge progress to tracking players
        ServerPlayNetworking.registerGlobalReceiver(ChargeSyncPayload.PACKET_ID, (payload, context) -> {
            ServerPlayer sender = context.player();
            float clampedCharge = Math.max(0.0f, Math.min(1.0f, payload.charge()));

            context.server().execute(() -> broadcastCharge(sender, clampedCharge, false));
        });
    }

    public static void sendConfig(ServerPlayer player) {
        ServerPlayNetworking.send(player, new ConfigSyncPayload(
                GrabVillagerConfig.throwMultiplier,
                GrabVillagerConfig.chargeTimeTicks,
                GrabVillagerConfig.allowTools,
                GrabVillagerConfig.enableThrowing,
                GrabVillagerConfig.requireSneakToGrab,
                GrabVillagerConfig.allowVehiclePlacement,
                GrabVillagerConfig.allowCatchMechanic,
                GrabVillagerConfig.allowSoftBounce,
                GrabVillagerConfig.protectCarriedFromAggro,
                GrabVillagerConfig.dismountOnDisconnect,
                GrabVillagerConfig.protectZombieSunburn,
                GrabVillagerConfig.babyThrowCelebration
        ));
    }

    public static void broadcastCharge(ServerPlayer sender, float charge) {
        broadcastCharge(sender, charge, false);
    }

    public static void broadcastCharge(ServerPlayer sender, float charge, boolean triggerThrow) {
        GrabManager.setChargeProgress(sender.getUUID(), charge);
        ChargeSyncPayload syncPacket = new ChargeSyncPayload(sender.getUUID(), charge, triggerThrow);

        for (ServerPlayer watcher : PlayerLookup.tracking(sender)) {
            if (!watcher.getUUID().equals(sender.getUUID())) {
                ServerPlayNetworking.send(watcher, syncPacket);
            }
        }
    }
}
