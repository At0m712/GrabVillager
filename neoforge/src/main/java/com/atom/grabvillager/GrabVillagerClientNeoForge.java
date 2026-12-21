package com.atom.grabvillager.neoforge;

import com.atom.grabvillager.client.GrabVillagerClientLogic;
import com.atom.grabvillager.client.GrabVillagerConfigScreen;
import com.atom.grabvillager.client.GrabVillagerOverlay;
import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import com.atom.grabvillager.network.ChargeSyncPayload;
import com.atom.grabvillager.network.ConfigSyncPayload;
import com.atom.grabvillager.network.VillagerDropPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

public class GrabVillagerClientNeoForge {

    public static void registerConfigScreen(ModContainer modContainer) {
        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (container, parent) -> new GrabVillagerConfigScreen(parent)
        );
    }

    public static void handleChargeSync(UUID playerId, float charge, boolean triggerThrow) {
        GrabVillagerLogic.setChargeProgress(playerId, charge);
        if (triggerThrow) {
            GrabVillagerClientLogic.triggerThrowAnim(playerId);
        }
    }

    public static void handleConfigSync(ConfigSyncPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isLocalServer()) {
            GrabVillagerConfig.applyServerSync(
                    payload.throwMultiplier(),
                    payload.chargeTimeTicks(),
                    payload.allowTools(),
                    payload.enableThrowing(),
                    payload.requireSneakToGrab(),
                    payload.allowVehiclePlacement(),
                    payload.allowCatchMechanic(),
                    payload.allowSoftBounce(),
                    payload.protectCarriedFromAggro(),
                    payload.dismountOnDisconnect(),
                    payload.protectZombieSunburn(),
                    payload.babyThrowCelebration()
            );
        }
    }

    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        GrabVillagerLogic.clearClientState();
        GrabVillagerClientLogic.clearClientState();
        GrabVillagerConfig.resetServerSync();
    }

    public static void registerKeybinds(RegisterKeyMappingsEvent event) {
        GrabVillagerConfig.load();
        GrabVillagerClientLogic.chargeSyncSender = charge -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.getConnection() != null && mc.getConnection().hasChannel(ChargeSyncPayload.TYPE)) {
                PacketDistributor.sendToServer(new ChargeSyncPayload(mc.player.getUUID(), charge, false));
            }
        };
        event.register(GrabVillagerClientLogic.DROP_KEY);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        GrabVillagerClientLogic.tick((isThrow, charge) ->
                PacketDistributor.sendToServer(new VillagerDropPayload(isThrow, charge, GrabVillagerConfig.throwMultiplier))
        );
    }

    public static void onRenderGui(RenderGuiEvent.Post event) {
        GrabVillagerOverlay.render(event.getGuiGraphics());
    }

    public static void onClientCommand(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("grabvillager")
                        .executes(context -> {
                            context.getSource().sendSystemMessage(Component.translatable("text.grabvillager.command.opening"));
                            Minecraft.getInstance().tell(() -> Minecraft.getInstance().setScreen(new GrabVillagerConfigScreen()));
                            return 1;
                        })
        );
    }
}
