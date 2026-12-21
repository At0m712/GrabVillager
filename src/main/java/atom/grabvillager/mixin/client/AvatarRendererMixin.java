package atom.grabvillager.mixin.client;

import atom.grabvillager.client.ClientChargeHandler;
import atom.grabvillager.core.GrabManager;
import atom.grabvillager.duck.client.IGrabVillagerState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {

    // Extract carrying, smoothed charge, and interpolated throw animation progress for all players
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void grabvillager$onExtractAvatarRenderState(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        if (!(state instanceof IGrabVillagerState customState)) {
            return;
        }

        boolean isCarrying = !entity.getPassengers().isEmpty() && GrabManager.isGrabbable(entity.getFirstPassenger());
        boolean isLocal = entity == Minecraft.getInstance().player;

        customState.grabvillager$setCarrying(isCarrying);
        customState.grabvillager$setLocal(isLocal);
        customState.grabvillager$setChargeProgress(
                isCarrying ? ClientChargeHandler.getInterpolatedCharge(entity.getUUID(), partialTick) : 0.0f
        );
        customState.grabvillager$setThrowProgress(
                ClientChargeHandler.getInterpolatedThrowProgress(entity.getUUID(), partialTick)
        );
    }
}
