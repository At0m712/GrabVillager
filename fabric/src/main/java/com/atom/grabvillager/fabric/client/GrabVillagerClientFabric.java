package com.atom.grabvillager.fabric.client;

import com.atom.grabvillager.client.GrabVillagerClientLogic;
import com.atom.grabvillager.client.GrabVillagerConfigScreen;
import com.atom.grabvillager.client.GrabVillagerOverlay;
import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import com.atom.grabvillager.network.ChargeSyncPayload;
import com.atom.grabvillager.network.ConfigSyncPayload;
import com.atom.grabvillager.network.VillagerDropPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class GrabVillagerClientFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        GrabVillagerConfig.load();
        KeyBindingHelper.registerKeyBinding(GrabVillagerClientLogic.DROP_KEY);

        GrabVillagerClientLogic.chargeSyncSender = charge -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && ClientPlayNetworking.canSend(ChargeSyncPayload.TYPE)) {
                ClientPlayNetworking.send(new ChargeSyncPayload(mc.player.getUUID(), charge, false));
            }
        };

        ClientPlayNetworking.registerGlobalReceiver(ChargeSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    GrabVillagerLogic.setChargeProgress(payload.playerId(), payload.charge());
                    if (payload.triggerThrow()) {
                        GrabVillagerClientLogic.triggerThrowAnim(payload.playerId());
                    }
                })
        );

        ClientPlayNetworking.registerGlobalReceiver(ConfigSyncPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (!context.client().isLocalServer()) {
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
                })
        );

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(() -> {
                    GrabVillagerLogic.clearClientState();
                    GrabVillagerClientLogic.clearClientState();
                    GrabVillagerConfig.resetServerSync();
                })
        );

        ClientTickEvents.END_CLIENT_TICK.register(client ->
                GrabVillagerClientLogic.tick((isThrow, charge) ->
                        ClientPlayNetworking.send(new VillagerDropPayload(isThrow, charge, GrabVillagerConfig.throwMultiplier))
                )
        );

        HudRenderCallback.EVENT.register((guiGraphics, deltaTracker) -> GrabVillagerOverlay.render(guiGraphics));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("grabvillager")
                        .executes(context -> {
                            context.getSource().sendFeedback(Component.translatable("text.grabvillager.command.opening"));
                            Minecraft.getInstance().tell(() -> Minecraft.getInstance().setScreen(new GrabVillagerConfigScreen()));
                            return 1;
                        }))
        );
    }
}
