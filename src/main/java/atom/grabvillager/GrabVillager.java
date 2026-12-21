package atom.grabvillager;

import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.core.GrabManager;
import atom.grabvillager.network.ModNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GrabVillager implements ModInitializer {

    public static final String MOD_ID = "grabvillager";
    public static final String MOD_NAME = "Grab Villager";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

    @Override
    public void onInitialize() {
        LOG.info("Initializing {}...", MOD_NAME);
        GrabVillagerConfig.load();
        ModNetworking.registerCommon();
        registerEvents();
    }

    private void registerEvents() {
        // Sync server config to joining players
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                ModNetworking.sendConfig(handler.getPlayer())
        );

        // Safely dismount carried villager and clean up state on disconnect
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                GrabManager.onPlayerDisconnect(handler.getPlayer())
        );

        // Entity interaction: grab, block trading while carrying, or place into vehicles
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (GrabManager.isGrabbable(entity)) {
                if (GrabManager.isCarryingVillager(player)) {
                    return GrabManager.shouldBlockActions(player) ? InteractionResult.FAIL : InteractionResult.PASS;
                }
                return GrabManager.tryGrab(player, entity, hand);
            }

            if (GrabManager.isCarryingVillager(player)) {
                InteractionResult vehicleResult = GrabManager.tryPlaceInVehicle(player, entity, hand);
                if (vehicleResult != InteractionResult.PASS) {
                    return vehicleResult;
                }
            }

            return GrabManager.shouldBlockActions(player) ? InteractionResult.FAIL : InteractionResult.PASS;
        });

        // Block item, block, and attack actions while carrying (if tools are disabled)
        UseItemCallback.EVENT.register((player, world, hand) ->
                GrabManager.shouldBlockActions(player) ? InteractionResult.FAIL : InteractionResult.PASS
        );

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) ->
                GrabManager.shouldBlockActions(player) ? InteractionResult.FAIL : InteractionResult.PASS
        );

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) ->
                GrabManager.shouldBlockActions(player) ? InteractionResult.FAIL : InteractionResult.PASS
        );

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (GrabManager.isOwnPassenger(player, entity) || GrabManager.shouldBlockActions(player)) {
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });
    }
}
