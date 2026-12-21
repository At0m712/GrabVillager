package atom.grabvillager.client.mixin;

import atom.grabvillager.client.GrabVillagerClientLogic;
import atom.grabvillager.logic.GrabVillagerLogic;
import atom.grabvillager.client.IGrabVillagerState;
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

        boolean isCarrying = !entity.getPassengers().isEmpty() && GrabVillagerLogic.isGrabbable(entity.getFirstPassenger());
        boolean isLocal = entity == Minecraft.getInstance().player;

        customState.grabvillager$setCarrying(isCarrying);
        customState.grabvillager$setLocal(isLocal);
        customState.grabvillager$setChargeProgress(
                isCarrying ? GrabVillagerClientLogic.getInterpolatedCharge(entity.getUUID(), partialTick) : 0.0f
        );
        customState.grabvillager$setThrowProgress(
                GrabVillagerClientLogic.getInterpolatedThrowProgress(entity.getUUID(), partialTick)
        );
    }
}
