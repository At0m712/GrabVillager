package atom.grabvillager.mixin.client;

import atom.grabvillager.duck.client.IVillagerFlightState;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VillagerRenderer.class)
public class VillagerRendererMixin {

    // Detect airborne flight state using both velocity and actual position delta for multiplayer accuracy
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/npc/villager/Villager;Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;F)V", at = @At("TAIL"))
    private void grabvillager$onExtractVillagerFlightState(Villager entity, VillagerRenderState state, float partialTick, CallbackInfo ci) {
        if (!(state instanceof IVillagerFlightState flightState)) {
            return;
        }

        double dx = entity.getX() - entity.xo;
        double dy = entity.getY() - entity.yo;
        double dz = entity.getZ() - entity.zo;
        double movedSqr = dx * dx + dy * dy + dz * dz;

        boolean isFastAirborne = entity.getDeltaMovement().lengthSqr() > 0.03 || movedSqr > 0.03;
        boolean inAir = !entity.onGround()
                && !entity.isInWater()
                && !entity.isInLava()
                && entity.getVehicle() == null
                && isFastAirborne;

        flightState.grabvillager$setFlyingInAir(inAir);
    }
}