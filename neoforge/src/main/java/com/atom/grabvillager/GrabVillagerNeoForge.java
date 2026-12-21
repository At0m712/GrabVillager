package com.atom.grabvillager.neoforge;

import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import com.atom.grabvillager.network.ChargeSyncPayload;
import com.atom.grabvillager.network.ConfigSyncPayload;
import com.atom.grabvillager.network.VillagerDropPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod("grabvillager")
public class GrabVillagerNeoForge {

    public GrabVillagerNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        GrabVillagerConfig.load();

        modEventBus.addListener(this::registerPayloads);

        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(this::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(this::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(this::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(this::onLeftClickBlock);
        NeoForge.EVENT_BUS.addListener(this::onAttackEntity);

        if (FMLEnvironment.dist.isClient()) {
            GrabVillagerClientNeoForge.registerConfigScreen(modContainer);
            modEventBus.addListener(GrabVillagerClientNeoForge::registerKeybinds);
            NeoForge.EVENT_BUS.addListener(GrabVillagerClientNeoForge::onClientTick);
            NeoForge.EVENT_BUS.addListener(GrabVillagerClientNeoForge::onRenderGui);
            NeoForge.EVENT_BUS.addListener(GrabVillagerClientNeoForge::onClientCommand);
            NeoForge.EVENT_BUS.addListener(GrabVillagerClientNeoForge::onClientLogout);
        }
    }

    private void registerPayloads(final RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("grabvillager").optional();

        registrar.playToServer(
                VillagerDropPayload.TYPE,
                VillagerDropPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer serverPlayer) {
                        boolean allowedThrow = payload.isThrow() && GrabVillagerConfig.enableThrowing;
                        boolean canThrow = allowedThrow && GrabVillagerLogic.isCarryingVillager(serverPlayer);
                        GrabVillagerLogic.handleDropOrThrow(serverPlayer, allowedThrow, payload.charge(), payload.multiplier());
                        broadcastCharge(serverPlayer, 0.0f, canThrow);
                    }
                })
        );

        registrar.playBidirectional(
                ChargeSyncPayload.TYPE,
                ChargeSyncPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.flow().isServerbound()) {
                        if (context.player() instanceof ServerPlayer sender) {
                            broadcastCharge(sender, Math.max(0.0f, Math.min(1.0f, payload.charge())), false);
                        }
                    } else if (FMLEnvironment.dist.isClient()) {
                        GrabVillagerClientNeoForge.handleChargeSync(payload.playerId(), payload.charge(), payload.triggerThrow());
                    }
                })
        );

        registrar.playToClient(
                ConfigSyncPayload.TYPE,
                ConfigSyncPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (FMLEnvironment.dist.isClient()) {
                        GrabVillagerClientNeoForge.handleConfigSync(payload);
                    }
                })
        );
    }

    private static void broadcastCharge(ServerPlayer sender, float charge, boolean triggerThrow) {
        GrabVillagerLogic.setChargeProgress(sender.getUUID(), charge);
        PacketDistributor.sendToPlayersTrackingEntity(sender, new ChargeSyncPayload(sender.getUUID(), charge, triggerThrow));
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer && serverPlayer.connection.hasChannel(ConfigSyncPayload.TYPE)) {
            PacketDistributor.sendToPlayer(serverPlayer, new ConfigSyncPayload(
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
    }

    private void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            GrabVillagerLogic.onPlayerDisconnect(serverPlayer);
        } else {
            GrabVillagerLogic.onPlayerDisconnect(event.getEntity().getUUID());
        }
    }

    private void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (GrabVillagerLogic.isGrabbable(event.getTarget())) {
            if (GrabVillagerLogic.isCarryingVillager(player)) {
                if (GrabVillagerLogic.shouldBlockActions(player)) {
                    event.setCancellationResult(InteractionResult.FAIL);
                    event.setCanceled(true);
                }
                return;
            }
            InteractionResult result = GrabVillagerLogic.tryGrab(player, event.getTarget(), event.getHand());
            if (result != InteractionResult.PASS) {
                event.setCancellationResult(result);
                event.setCanceled(true);
            }
            return;
        }

        if (GrabVillagerLogic.isCarryingVillager(player)) {
            InteractionResult vehicleResult = GrabVillagerLogic.tryPlaceInVehicle(player, event.getTarget(), event.getHand());
            if (vehicleResult != InteractionResult.PASS) {
                event.setCancellationResult(vehicleResult);
                event.setCanceled(true);
                return;
            }
        }

        if (GrabVillagerLogic.shouldBlockActions(player)) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    private void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (GrabVillagerLogic.shouldBlockActions(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    private void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (GrabVillagerLogic.shouldBlockActions(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    private void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (GrabVillagerLogic.shouldBlockActions(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private void onAttackEntity(AttackEntityEvent event) {
        if (GrabVillagerLogic.isOwnPassenger(event.getEntity(), event.getTarget())
                || GrabVillagerLogic.shouldBlockActions(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
