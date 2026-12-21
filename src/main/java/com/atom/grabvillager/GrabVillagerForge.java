package com.atom.grabvillager;

import com.atom.grabvillager.client.GrabVillagerClientForge;
import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import com.atom.grabvillager.network.ConfigSyncPacket;
import com.atom.grabvillager.network.GrabVillagerNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.PacketDistributor;

@Mod("grabvillager")
public class GrabVillagerForge {

    public GrabVillagerForge() {
        GrabVillagerConfig.load();
        GrabVillagerNetwork.register();

        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLoggedOut);
        MinecraftForge.EVENT_BUS.addListener(this::onEntityInteract);
        MinecraftForge.EVENT_BUS.addListener(this::onRightClickItem);
        MinecraftForge.EVENT_BUS.addListener(this::onRightClickBlock);
        MinecraftForge.EVENT_BUS.addListener(this::onLeftClickBlock);
        MinecraftForge.EVENT_BUS.addListener(this::onAttackEntity);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GrabVillagerClientForge.init(modEventBus));
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer
                && GrabVillagerNetwork.CHANNEL.isRemotePresent(serverPlayer.connection.connection)) {
            GrabVillagerNetwork.CHANNEL.send(
                    PacketDistributor.PLAYER.with(() -> serverPlayer),
                    new ConfigSyncPacket(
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
                    )
            );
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
