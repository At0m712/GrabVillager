package com.atom.grabvillager.client;

import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import com.atom.grabvillager.network.ChargeSyncPacket;
import com.atom.grabvillager.network.ConfigSyncPacket;
import com.atom.grabvillager.network.GrabVillagerNetwork;
import com.atom.grabvillager.network.VillagerDropPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;

import java.util.UUID;

public class GrabVillagerClientForge {

    public static void init(IEventBus modEventBus) {
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new GrabVillagerConfigScreen(parent))
        );

        modEventBus.addListener(GrabVillagerClientForge::registerKeybinds);

        MinecraftForge.EVENT_BUS.addListener(GrabVillagerClientForge::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(GrabVillagerClientForge::onRenderGuiOverlay);
        MinecraftForge.EVENT_BUS.addListener(GrabVillagerClientForge::onClientCommand);
        MinecraftForge.EVENT_BUS.addListener(GrabVillagerClientForge::onClientLogout);
    }

    public static void handleChargeSync(UUID playerId, float charge, boolean triggerThrow) {
        GrabVillagerLogic.setChargeProgress(playerId, charge);
        if (triggerThrow) {
            GrabVillagerClientLogic.triggerThrowAnim(playerId);
        }
    }

    public static void handleConfigSync(ConfigSyncPacket msg) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isLocalServer()) {
            GrabVillagerConfig.applyServerSync(
                    msg.throwMultiplier,
                    msg.chargeTimeTicks,
                    msg.allowTools,
                    msg.enableThrowing,
                    msg.requireSneakToGrab,
                    msg.allowVehiclePlacement,
                    msg.allowCatchMechanic,
                    msg.allowSoftBounce,
                    msg.protectCarriedFromAggro,
                    msg.dismountOnDisconnect,
                    msg.protectZombieSunburn,
                    msg.babyThrowCelebration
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
            if (mc.player != null && mc.getConnection() != null
                    && GrabVillagerNetwork.CHANNEL.isRemotePresent(mc.getConnection().getConnection())) {
                GrabVillagerNetwork.CHANNEL.sendToServer(new ChargeSyncPacket(mc.player.getUUID(), charge, false));
            }
        };
        event.register(GrabVillagerClientLogic.DROP_KEY);
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        GrabVillagerClientLogic.tick((isThrow, charge) ->
                GrabVillagerNetwork.CHANNEL.sendToServer(new VillagerDropPacket(isThrow, charge, GrabVillagerConfig.throwMultiplier))
        );
    }

    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() == VanillaGuiOverlay.HOTBAR.type()) {
            GrabVillagerOverlay.render(event.getGuiGraphics());
        }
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
