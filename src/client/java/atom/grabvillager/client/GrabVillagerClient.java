package atom.grabvillager.client;

import atom.grabvillager.GrabVillager;
import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.logic.GrabVillagerLogic;
import atom.grabvillager.network.ConfigSyncPayload;
import atom.grabvillager.network.VillagerDropPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

import java.util.UUID;

public class GrabVillagerClient {

    private static int screenOpenDelay = 0;

    public static final KeyMapping.Category GRAB_CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(GrabVillager.MOD_ID, "main")
    );

    public static KeyMapping dropKey;

    public static void init(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (container, parent) -> new GrabVillagerConfigScreen(parent)
        );

        modEventBus.addListener(GrabVillagerClient::registerKeys);
        modEventBus.addListener(GrabVillagerClient::registerGuiLayers);

        NeoForge.EVENT_BUS.addListener(GrabVillagerClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(GrabVillagerClient::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(GrabVillagerClient::onClientLogout);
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

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        dropKey = new KeyMapping(
                "key.grabvillager.drop",
                InputConstants.KEY_G,
                GRAB_CATEGORY
        );
        event.register(dropKey);
    }

    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(
                Identifier.fromNamespaceAndPath(GrabVillager.MOD_ID, "overlay"),
                (guiGraphics, deltaTracker) -> GrabVillagerOverlay.render(guiGraphics)
        );
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        GrabVillagerClientLogic.tick((isThrow, charge) ->
                ClientPacketDistributor.sendToServer(
                        new VillagerDropPayload(isThrow, charge, GrabVillagerConfig.throwMultiplier)
                )
        );

        Minecraft client = Minecraft.getInstance();
        if (screenOpenDelay > 0 && --screenOpenDelay == 0) {
            client.setScreenAndShow(new GrabVillagerConfigScreen());
        }
    }

    public static void onRegisterCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("grabvillager")
                .executes(context -> {
                    context.getSource().sendSystemMessage(Component.translatable("text.grabvillager.command.opening"));
                    screenOpenDelay = 2;
                    return 1;
                }));
    }
}
