package atom.grabvillager;

import atom.grabvillager.client.GrabVillagerClient;
import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.logic.GrabVillagerLogic;
import atom.grabvillager.network.ChargeSyncPayload;
import atom.grabvillager.network.ConfigSyncPayload;
import atom.grabvillager.network.VillagerDropPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(GrabVillager.MOD_ID)
public class GrabVillager {

    public static final String MOD_ID = "grabvillager";
    public static final String MOD_NAME = "Grab Villager";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

    public GrabVillager(IEventBus modEventBus, ModContainer modContainer) {
        LOG.info("Grab Villager (NeoForge) loaded!");
        GrabVillagerConfig.load();

        modEventBus.addListener(this::registerPayloadHandlers);
        NeoForge.EVENT_BUS.register(this);

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            GrabVillagerClient.init(modEventBus, modContainer);
        }
    }

    private void registerPayloadHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(MOD_ID).optional();

        registrar.playToServer(
                VillagerDropPayload.PACKET_ID,
                VillagerDropPayload.PACKET_CODEC,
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
                ChargeSyncPayload.PACKET_ID,
                ChargeSyncPayload.PACKET_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.flow().isServerbound()) {
                        if (context.player() instanceof ServerPlayer sender) {
                            float clamped = Math.max(0.0f, Math.min(1.0f, payload.charge()));
                            broadcastCharge(sender, clamped, false);
                        }
                    } else if (FMLEnvironment.getDist() == Dist.CLIENT) {
                        GrabVillagerClient.handleChargeSync(payload.playerId(), payload.charge(), payload.triggerThrow());
                    }
                })
        );

        registrar.playToClient(
                ConfigSyncPayload.PACKET_ID,
                ConfigSyncPayload.PACKET_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (FMLEnvironment.getDist() == Dist.CLIENT) {
                        GrabVillagerClient.handleConfigSync(payload);
                    }
                })
        );
    }

    public static void broadcastCharge(ServerPlayer sender, float charge, boolean triggerThrow) {
        GrabVillagerLogic.setChargeProgress(sender.getUUID(), charge);
        ChargeSyncPayload packet = new ChargeSyncPayload(sender.getUUID(), charge, triggerThrow);
        PacketDistributor.sendToPlayersTrackingEntity(sender, packet);
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer
                && serverPlayer.connection.hasChannel(ConfigSyncPayload.PACKET_ID)) {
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

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            GrabVillagerLogic.onPlayerDisconnect(serverPlayer);
        } else {
            GrabVillagerLogic.onPlayerDisconnect(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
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

    @SubscribeEvent
    public void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (GrabVillagerLogic.shouldBlockActions(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (GrabVillagerLogic.shouldBlockActions(event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (GrabVillagerLogic.shouldBlockActions(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (GrabVillagerLogic.isOwnPassenger(player, event.getTarget())) {
            event.setCanceled(true);
            return;
        }
        if (GrabVillagerLogic.shouldBlockActions(player)) {
            event.setCanceled(true);
        }
    }
}
