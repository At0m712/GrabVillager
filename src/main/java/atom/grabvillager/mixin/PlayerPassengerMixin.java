package atom.grabvillager.mixin;

import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.core.GrabManager;
import atom.grabvillager.network.ModNetworking;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class PlayerPassengerMixin {

    @Inject(method = "positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V", at = @At("HEAD"), cancellable = true)
    private void grabvillager$onPositionRider(Entity passenger, Entity.MoveFunction callback, CallbackInfo ci) {
        if (!((Object) this instanceof Player player) || !GrabManager.isGrabbable(passenger)) {
            return;
        }

        // Auto-dismount when sleeping, gliding, or riding another vehicle
        if (player.isSleeping() || player.isFallFlying() || player.getVehicle() != null) {
            passenger.stopRiding();
            passenger.setPos(player.getX(), player.getY(), player.getZ());

            if (!player.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
                ModNetworking.broadcastCharge(serverPlayer, 0.0f);
                serverPlayer.level().getChunkSource().sendToTrackingPlayersAndSelf(
                        player, new ClientboundSetPassengersPacket(player)
                );
            }
            ci.cancel();
            return;
        }

        // Sync lift progress for all players in multiplayer
        float progress = !GrabVillagerConfig.allowTools ? 1.0f : GrabManager.getChargeProgress(player.getUUID());

        if (passenger instanceof LivingEntity livingPassenger) {
            livingPassenger.setYBodyRot(player.yBodyRot);
            livingPassenger.yBodyRotO = player.yBodyRotO;
            livingPassenger.setYHeadRot(player.yHeadRot);
            livingPassenger.yHeadRotO = player.yHeadRotO;
        }

        double backY = player.getY() + (player.getBbHeight() * 0.4);
        if (player.isCrouching()) {
            backY -= 0.15;
        }
        if (player.isVisuallySwimming()) {
            backY = player.getY() + 0.7;
        }

        double headY = player.getY() + player.getBbHeight() + 0.4;
        double newY = backY + (headY - backY) * progress;

        double offsetX = 0.0;
        double offsetZ = 0.0;

        // Offset baby entities backward when lifted overhead
        if (passenger instanceof LivingEntity living && living.isBaby()) {
            double backwardDistance = 0.4 * progress;
            float bodyYawRad = player.yBodyRot * ((float) Math.PI / 180.0F);
            offsetX = Math.sin(bodyYawRad) * backwardDistance;
            offsetZ = -Math.cos(bodyYawRad) * backwardDistance;
        }

        callback.accept(passenger, player.getX() + offsetX, newY, player.getZ() + offsetZ);
        ci.cancel();
    }
}