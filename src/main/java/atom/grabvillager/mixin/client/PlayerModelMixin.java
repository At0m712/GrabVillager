package atom.grabvillager.mixin.client;

import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.duck.client.IGrabVillagerState;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public class PlayerModelMixin {

    @Unique
    private static float grabvillager$smoothstep(float t) {
        t = Math.clamp(t, 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    // Override arm poses with smooth partial-tick interpolated carrying, charge-up, tremor, and throw whip
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void grabvillager$onSetupAnim(AvatarRenderState state, CallbackInfo ci) {
        if (!(state instanceof IGrabVillagerState customState)) {
            return;
        }

        boolean isCarrying = customState.grabvillager$isCarrying();
        float throwProgress = customState.grabvillager$getThrowProgress();
        if (!isCarrying && throwProgress < 0.0f) {
            return;
        }

        PlayerModel model = (PlayerModel) (Object) this;

        float targetXRight = model.rightArm.xRot;
        float targetXLeft = model.leftArm.xRot;
        float targetYRight = model.rightArm.yRot;
        float targetYLeft = model.leftArm.yRot;
        float targetZRight = model.rightArm.zRot;
        float targetZLeft = model.leftArm.zRot;

        if (throwProgress >= 0.0f) {
            float armX;
            if (throwProgress < 0.30f) {
                float p = grabvillager$smoothstep(throwProgress / 0.30f);
                armX = Mth.lerp(p, -2.8f, -4.15f);
            } else if (throwProgress < 0.52f) {
                float p = grabvillager$smoothstep((throwProgress - 0.30f) / 0.22f);
                armX = Mth.lerp(p, -4.15f, 0.55f);
            } else {
                float p = grabvillager$smoothstep((throwProgress - 0.52f) / 0.48f);
                targetXRight = Mth.lerp(p, 0.55f, targetXRight);
                targetXLeft = Mth.lerp(p, 0.55f, targetXLeft);
                targetZRight = Mth.lerp(p, 0.15f, targetZRight);
                targetZLeft = Mth.lerp(p, -0.15f, targetZLeft);
                model.rightArm.xRot = targetXRight;
                model.leftArm.xRot = targetXLeft;
                model.rightArm.zRot = targetZRight;
                model.leftArm.zRot = targetZLeft;
                return;
            }
            targetXRight = armX;
            targetXLeft = armX;
            targetZRight = Mth.lerp(throwProgress, 0.15f, targetZRight);
            targetZLeft = Mth.lerp(throwProgress, -0.15f, targetZLeft);
        } else {
            float rawProgress = !GrabVillagerConfig.allowTools ? 1.0f : customState.grabvillager$getChargeProgress();
            float charge = customState.grabvillager$getChargeProgress();
            float lift = grabvillager$smoothstep(rawProgress);

            if (lift > 0.0f) {
                float tremor = 0.0f;
                if (charge >= 0.85f) {
                    float intensity = (charge - 0.85f) / 0.15f;
                    tremor = Mth.sin(state.ageInTicks * 2.8f) * 0.045f * intensity;
                }
                float pullBack = charge * 0.25f;
                targetXRight = Mth.lerp(lift, targetXRight, -2.8f - pullBack) + tremor;
                targetXLeft = Mth.lerp(lift, targetXLeft, -2.8f - pullBack) - tremor;
                targetYRight = Mth.lerp(lift, targetYRight, 0.0f);
                targetYLeft = Mth.lerp(lift, targetYLeft, 0.0f);
                targetZRight = Mth.lerp(lift, targetZRight, 0.15f);
                targetZLeft = Mth.lerp(lift, targetZLeft, -0.15f);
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
