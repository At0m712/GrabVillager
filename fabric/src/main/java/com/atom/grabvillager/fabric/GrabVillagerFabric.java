package com.atom.grabvillager.fabric;

import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import com.atom.grabvillager.network.ChargeSyncPayload;
import com.atom.grabvillager.network.ConfigSyncPayload;
import com.atom.grabvillager.network.VillagerDropPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;

public class GrabVillagerFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        GrabVillagerConfig.load();

        PayloadTypeRegistry.playC2S().register(VillagerDropPayload.TYPE, VillagerDropPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ChargeSyncPayload.TYPE, ChargeSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ChargeSyncPayload.TYPE, ChargeSyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ConfigSyncPayload.TYPE, ConfigSyncPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(VillagerDropPayload.TYPE, (payload, context) -> {
            ServerPlayer sender = context.player();
            context.server().execute(() -> {
                boolean allowedThrow = payload.isThrow() && GrabVillagerConfig.enableThrowing;
                boolean canThrow = allowedThrow && GrabVillagerLogic.isCarryingVillager(sender);
                GrabVillagerLogic.handleDropOrThrow(sender, allowedThrow, payload.charge(), payload.multiplier());
                broadcastCharge(sender, 0.0f, canThrow);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(ChargeSyncPayload.TYPE, (payload, context) -> {
            ServerPlayer sender = context.player();
            float clamped = Math.max(0.0f, Math.min(1.0f, payload.charge()));
            context.server().execute(() -> broadcastCharge(sender, clamped, false));
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (ServerPlayNetworking.canSend(handler.getPlayer(), ConfigSyncPayload.TYPE)) {
                ServerPlayNetworking.send(handler.getPlayer(), new ConfigSyncPayload(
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
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                GrabVillagerLogic.onPlayerDisconnect(handler.getPlayer())
        );

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (GrabVillagerLogic.isGrabbable(entity)) {
                if (GrabVillagerLogic.isCarryingVillager(player)) {
                    return GrabVillagerLogic.shouldBlockActions(player) ? InteractionResult.FAIL : InteractionResult.PASS;
                }
                return GrabVillagerLogic.tryGrab(player, entity, hand);
            }

            if (GrabVillagerLogic.isCarryingVillager(player)) {
                InteractionResult vehicleResult = GrabVillagerLogic.tryPlaceInVehicle(player, entity, hand);
                if (vehicleResult != InteractionResult.PASS) {
                    return vehicleResult;
                }
            }

            return GrabVillagerLogic.shouldBlockActions(player) ? InteractionResult.FAIL : InteractionResult.PASS;
        });

        UseItemCallback.EVENT.register((player, world, hand) ->
                GrabVillagerLogic.shouldBlockActions(player)
                        ? InteractionResultHolder.fail(player.getItemInHand(hand))
                        : InteractionResultHolder.pass(player.getItemInHand(hand))
        );

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) ->
                GrabVillagerLogic.shouldBlockActions(player) ? InteractionResult.FAIL : InteractionResult.PASS
        );

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) ->
                GrabVillagerLogic.shouldBlockActions(player) ? InteractionResult.FAIL : InteractionResult.PASS
        );

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (GrabVillagerLogic.isOwnPassenger(player, entity) || GrabVillagerLogic.shouldBlockActions(player)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }

    private static void broadcastCharge(ServerPlayer sender, float charge, boolean triggerThrow) {
        GrabVillagerLogic.setChargeProgress(sender.getUUID(), charge);
        ChargeSyncPayload packet = new ChargeSyncPayload(sender.getUUID(), charge, triggerThrow);
        for (ServerPlayer watcher : PlayerLookup.tracking(sender)) {
            if (!watcher.getUUID().equals(sender.getUUID()) && ServerPlayNetworking.canSend(watcher, ChargeSyncPayload.TYPE)) {
                ServerPlayNetworking.send(watcher, packet);
            }
        }
    }
}
