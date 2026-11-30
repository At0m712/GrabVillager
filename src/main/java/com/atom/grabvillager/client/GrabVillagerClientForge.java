package com.atom.grabvillager.client;

import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.network.GrabVillagerNetwork;
import com.atom.grabvillager.network.VillagerDropPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;

public class GrabVillagerClientForge {

    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(GrabVillagerClientForge::registerKeybinds);

        MinecraftForge.EVENT_BUS.addListener(GrabVillagerClientForge::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(GrabVillagerClientForge::onRenderGuiOverlay);
        MinecraftForge.EVENT_BUS.addListener(GrabVillagerClientForge::onClientCommand);
        MinecraftForge.EVENT_BUS.addListener(GrabVillagerClientForge::onClientLogout);
    }

    public static void handleConfigSync(float throwMultiplier, boolean allowTools) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isLocalServer()) {
            GrabVillagerConfig.applyServerSync(throwMultiplier, allowTools);
        }
    }

    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        GrabVillagerConfig.clearServerSync();
    }

    public static void registerKeybinds(RegisterKeyMappingsEvent event) {
        GrabVillagerConfig.load();
        event.register(GrabVillagerClientLogic.DROP_KEY);
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        GrabVillagerClientLogic.tick((isThrow, charge) -> {
            GrabVillagerNetwork.CHANNEL.sendToServer(new VillagerDropPacket(isThrow, charge, GrabVillagerConfig.throwMultiplier));
        });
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
                            Minecraft.getInstance().tell(() -> {
                                Minecraft.getInstance().setScreen(new GrabVillagerConfigScreen());
                            });
                            return 1;
                        })
        );
    }
}
