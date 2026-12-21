package com.atom.grabvillager.mixin;

import com.atom.grabvillager.client.GrabVillagerClientLogic;
import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public class PlayerModelMixin<T extends LivingEntity> {

    @Unique
    private static float grabvillager$smoothstep(float t) {
        t = Mth.clamp(t, 0.0f, 1.0f);
        return t * t * (3.0f - 2.0f * t);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void grabvillager$onSetupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof Player player)) {
            return;
        }

        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        boolean isCarrying = GrabVillagerLogic.isCarryingVillager(player);
        float throwProgress = GrabVillagerClientLogic.getInterpolatedThrowProgress(player.getUUID(), partialTick);

        if (!isCarrying && throwProgress < 0.0f) {
            return;
        }

        PlayerModel<?> model = (PlayerModel<?>) (Object) this;
        float targetXRight = model.rightArm.xRot;
        float targetXLeft = model.leftArm.xRot;
        float targetYRight = model.rightArm.yRot;
        float targetYLeft = model.leftArm.yRot;
        float targetZRight = model.rightArm.zRot;
        float targetZLeft = model.leftArm.zRot;

        if (throwProgress >= 0.0f) {
            if (throwProgress < 0.30f) {
                float armX = Mth.lerp(grabvillager$smoothstep(throwProgress / 0.30f), -2.8f, -4.15f);
                targetXRight = armX;
                targetXLeft = armX;
                targetZRight = Mth.lerp(throwProgress, 0.15f, targetZRight);
                targetZLeft = Mth.lerp(throwProgress, -0.15f, targetZLeft);
            } else if (throwProgress < 0.52f) {
                float armX = Mth.lerp(grabvillager$smoothstep((throwProgress - 0.30f) / 0.22f), -4.15f, 0.55f);
                targetXRight = armX;
                targetXLeft = armX;
                targetZRight = Mth.lerp(throwProgress, 0.15f, targetZRight);
                targetZLeft = Mth.lerp(throwProgress, -0.15f, targetZLeft);
            } else {
                float p = grabvillager$smoothstep((throwProgress - 0.52f) / 0.48f);
                targetXRight = Mth.lerp(p, 0.55f, targetXRight);
                targetXLeft = Mth.lerp(p, 0.55f, targetXLeft);
                targetZRight = Mth.lerp(p, 0.15f, targetZRight);
                targetZLeft = Mth.lerp(p, -0.15f, targetZLeft);
            }
        } else {
            float charge = GrabVillagerClientLogic.getInterpolatedCharge(player.getUUID(), partialTick);
            float rawProgress = !GrabVillagerConfig.allowTools ? 1.0f : charge;
            float lift = grabvillager$smoothstep(rawProgress);

            if (lift > 0.0f) {
                float tremor = 0.0f;
                if (charge >= 0.85f) {
                    tremor = Mth.sin(ageInTicks * 2.8f) * 0.045f * ((charge - 0.85f) / 0.15f);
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

        model.rightSleeve.copyFrom(model.rightArm);
        model.leftSleeve.copyFrom(model.leftArm);
    }
}
