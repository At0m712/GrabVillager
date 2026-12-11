package atom.grabvillager.mixin.client;

import atom.grabvillager.client.ClientChargeHandler;
import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.duck.client.IGrabVillagerState;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public class PlayerModelMixin {

    // Override arm poses during carrying, charge-up, and throw follow-through
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void grabvillager$onSetupAnim(AvatarRenderState state, CallbackInfo ci) {
        if (!(state instanceof IGrabVillagerState customState)) {
            return;
        }

        boolean isCarrying = customState.grabvillager$isCarrying();
        int throwTicks = customState.grabvillager$getThrowTicks();
        if (!isCarrying && throwTicks <= 0) {
            return;
        }

        PlayerModel model = (PlayerModel) (Object) this;

        float targetXRight = model.rightArm.xRot;
        float targetXLeft = model.leftArm.xRot;
        float targetYRight = model.rightArm.yRot;
        float targetYLeft = model.leftArm.yRot;
        float targetZRight = model.rightArm.zRot;
        float targetZLeft = model.leftArm.zRot;

        if (throwTicks > 0) {
            float animProgress = (ClientChargeHandler.MAX_THROW_ANIM_TICKS - throwTicks)
                    / (float) ClientChargeHandler.MAX_THROW_ANIM_TICKS;

            if (animProgress < 0.33f) {
                // Phase 1: Wind-up
                float p = animProgress / 0.33f;
                float armX = Mth.lerp(p, -2.8f, -4.2f);
                targetXRight = armX;
                targetXLeft = armX;
            } else if (animProgress < 0.5f) {
                // Phase 2: Forward whip
                float p = (animProgress - 0.33f) / 0.17f;
                float armX = Mth.lerp(p, -4.2f, 0.5f);
                targetXRight = armX;
                targetXLeft = armX;
            } else {
                // Phase 3: Smooth recovery to default pose
                float p = (animProgress - 0.5f) / 0.5f;
                targetXRight = Mth.lerp(p, 0.5f, targetXRight);
                targetXLeft = Mth.lerp(p, 0.5f, targetXLeft);
            }

            targetZRight = Mth.lerp(animProgress, 0.15f, model.rightArm.zRot);
            targetZLeft = Mth.lerp(animProgress, -0.15f, model.leftArm.zRot);
        } else {
            // Raise arms while carrying or charging throw
            float progress = !GrabVillagerConfig.allowTools ? 1.0f : customState.grabvillager$getChargeProgress();
            if (progress > 0.0f) {
                targetXRight = Mth.lerp(progress, targetXRight, -2.8f);
                targetXLeft = Mth.lerp(progress, targetXLeft, -2.8f);
                targetYRight = Mth.lerp(progress, targetYRight, 0.0f);
                targetYLeft = Mth.lerp(progress, targetYLeft, 0.0f);
                targetZRight = Mth.lerp(progress, targetZRight, 0.15f);
                targetZLeft = Mth.lerp(progress, targetZLeft, -0.15f);
            }
        }

        model.rightArm.xRot = targetXRight;
        model.leftArm.xRot = targetXLeft;
        model.rightArm.yRot = targetYRight;
        model.leftArm.yRot = targetYLeft;
        model.rightArm.zRot = targetZRight;
        model.leftArm.zRot = targetZLeft;
    }
}