package atom.grabvillager.client;

import atom.grabvillager.GrabVillager;
import atom.grabvillager.client.gui.GrabVillagerConfigScreen;
import atom.grabvillager.client.gui.GrabVillagerOverlay;
import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.core.GrabManager;
import atom.grabvillager.network.ChargeSyncPayload;
import atom.grabvillager.network.ConfigSyncPayload;
import atom.grabvillager.network.VillagerDropPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class GrabVillagerClient implements ClientModInitializer {

    private static int screenOpenDelay = 0;

    public static final KeyMapping.Category GRAB_CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(GrabVillager.MOD_ID, "main")
    );

    public static KeyMapping dropKey;

    @Override
    public void onInitializeClient() {
        registerKeyMappings();
        registerNetworking();
        registerEvents();
        registerCommands();
    }

    private void registerKeyMappings() {
        dropKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.grabvillager.drop",
                InputConstants.KEY_G,
                GRAB_CATEGORY
        ));
    }

    private void registerNetworking() {
        // Sync remote players' charge progress and throw animations
        ClientPlayNetworking.registerGlobalReceiver(ChargeSyncPayload.PACKET_ID, (payload, context) ->
                context.client().execute(() -> {
                    GrabManager.setChargeProgress(payload.playerId(), payload.charge());
                    if (payload.triggerThrow()) {
                        ClientChargeHandler.triggerThrowAnim(payload.playerId());
                    }
                })
        );

        // Apply authoritative server config only when joining a remote multiplayer server
        ClientPlayNetworking.registerGlobalReceiver(ConfigSyncPayload.PACKET_ID, (payload, context) ->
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
    }

    private void registerEvents() {
        // Clear cached UUID states and server config overrides on disconnect
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(() -> {
                    GrabManager.clearClientState();
                    ClientChargeHandler.clearClientState();
                    GrabVillagerConfig.resetServerSync();
                })
        );

        // Handle charge input and delayed config screen opening
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientChargeHandler.tick((isThrow, charge) ->
                    ClientPlayNetworking.send(new VillagerDropPayload(isThrow, charge, GrabVillagerConfig.throwMultiplier))
            );

            if (screenOpenDelay > 0 && --screenOpenDelay == 0) {
                client.setScreenAndShow(new GrabVillagerConfigScreen());
            }
        });

        // Register HUD badge & charge gauge overlay
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath(GrabVillager.MOD_ID, "overlay"),
                (guiGraphics, deltaTracker) -> GrabVillagerOverlay.render(guiGraphics)
        );
    }

    private void registerCommands() {
        // Client command to open the configuration screen
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("grabvillager")
                        .executes(context -> {
                            context.getSource().sendFeedback(Component.translatable("text.grabvillager.command.opening"));
                            screenOpenDelay = 2;
                            return 1;
                        }))
        );
    }
}
