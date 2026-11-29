package com.atom.grabvillager.fabric;

import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import com.atom.grabvillager.network.ConfigSyncPayload;
import com.atom.grabvillager.network.VillagerDropPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;

public class GrabVillagerFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        GrabVillagerConfig.load();

        // Register network payloads
        PayloadTypeRegistry.playC2S().register(VillagerDropPayload.TYPE, VillagerDropPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(ConfigSyncPayload.TYPE, ConfigSyncPayload.CODEC);

        // Handle drop/throw command on server
        ServerPlayNetworking.registerGlobalReceiver(VillagerDropPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                GrabVillagerLogic.handleDropOrThrow(context.player(), payload.isThrow(), payload.charge(), payload.multiplier());
            });
        });

        // Sync server config to joining clients
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (ServerPlayNetworking.canSend(handler.getPlayer(), ConfigSyncPayload.TYPE)) {
                ServerPlayNetworking.send(handler.getPlayer(), new ConfigSyncPayload(
                        GrabVillagerConfig.throwMultiplier,
                        GrabVillagerConfig.allowTools
                ));
            }
        });

        // Clean up player cooldown map on disconnect
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            GrabVillagerLogic.onPlayerDisconnect(handler.getPlayer().getUUID());
        });

        // 1. Entity interaction
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (GrabVillagerLogic.isGrabbable(entity)) {
                if (GrabVillagerLogic.isCarryingVillager(player)) {
                    if (GrabVillagerLogic.shouldBlockActions(player)) {
                        return InteractionResult.FAIL;
                    }
                    return InteractionResult.PASS;
                }
                return GrabVillagerLogic.tryGrab(player, entity, hand);
            }

            // Targeted placement into vehicles (Minecarts & Boats)
            if (GrabVillagerLogic.isCarryingVillager(player)) {
                InteractionResult vehicleResult = GrabVillagerLogic.tryPlaceInVehicle(player, entity, hand);
                if (vehicleResult != InteractionResult.PASS) {
                    return vehicleResult;
                }
            }

            if (GrabVillagerLogic.shouldBlockActions(player)) return InteractionResult.FAIL;
            return InteractionResult.PASS;
        });

        // 2. Item use
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (GrabVillagerLogic.shouldBlockActions(player)) return InteractionResultHolder.fail(player.getItemInHand(hand));
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        });

        // 3. Block use
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (GrabVillagerLogic.shouldBlockActions(player)) return InteractionResult.FAIL;
            return InteractionResult.PASS;
        });

        // 4. Block attack
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (GrabVillagerLogic.shouldBlockActions(player)) return InteractionResult.FAIL;
            return InteractionResult.PASS;
        });

        // 5. Entity attack
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (GrabVillagerLogic.isOwnPassenger(player, entity)) return InteractionResult.FAIL;
            if (GrabVillagerLogic.shouldBlockActions(player)) return InteractionResult.FAIL;
            return InteractionResult.PASS;
        });
    }
}
