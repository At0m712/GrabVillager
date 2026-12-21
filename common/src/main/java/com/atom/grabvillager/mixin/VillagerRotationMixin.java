package com.atom.grabvillager.mixin;

import com.atom.grabvillager.client.GrabVillagerClientLogic;
import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class VillagerRotationMixin {

    @Inject(method = "setupRotations", at = @At("TAIL"))
    private void grabvillager$onSetupRotations(LivingEntity entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale, CallbackInfo ci) {
        if (!GrabVillagerLogic.isGrabbable(entity)) {
            return;
        }

        if (entity.getVehicle() instanceof Player player) {
            float charge = GrabVillagerClientLogic.getInterpolatedCharge(player.getUUID(), partialTick);
            float progress = !GrabVillagerConfig.allowTools ? 1.0f : charge;
            float swimAmount = player.getSwimAmount(partialTick);
            float sneakAngle = player.isCrouching() ? 28.65f : 0.0f;

            float carryBob = Mth.sin(bob * 0.2f) * 0.02f;
            float trembleX = 0.0f;
            float trembleRoll = 0.0f;
            if (charge >= 0.8f) {
                float intensity = (charge - 0.8f) / 0.2f;
                trembleX = Mth.sin(bob * 2.8f) * 0.025f * intensity;
                trembleRoll = Mth.cos(bob * 3.1f) * 3.0f * intensity;
            }

            if (entity instanceof Llama) {
                float baseAngleX = Mth.lerp(swimAmount, sneakAngle, 45.0f);
                poseStack.translate(trembleX, 0.5 + carryBob, 0.0);
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0f * (1.0f - progress)));
                poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(progress, baseAngleX * 0.35f, 12.0f)));
                poseStack.mulPose(Axis.ZP.rotationDegrees(trembleRoll));
                poseStack.translate(0.0, -0.5, 0.0);
                poseStack.translate(0.0, Mth.lerp(progress, -0.05f, 0.05f), Mth.lerp(progress, -0.25f, 0.25f));
                return;
            }

            float pivotY = entity.isBaby() ? 0.45f : 0.9f;
            poseStack.translate(trembleX, pivotY + carryBob, 0.0);

            poseStack.mulPose(Axis.YP.rotationDegrees(180.0f * (1.0f - progress)));
            float baseAngleX = Mth.lerp(swimAmount, sneakAngle, 90.0f);
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(progress, baseAngleX, 90.0f)));
            poseStack.mulPose(Axis.ZP.rotationDegrees(trembleRoll));

            poseStack.translate(0.0, -pivotY, 0.0);

            float sneakZ = player.isCrouching() ? -0.02f : -0.15f;
            float baseZ = Mth.lerp(swimAmount, sneakZ, 1.0f);
            float sneakY = player.isCrouching() ? -0.1f : -0.2f;
            float baseY = Mth.lerp(swimAmount, sneakY, -0.6f);
            poseStack.translate(0.0, Mth.lerp(progress, baseY, -0.2f), Mth.lerp(progress, baseZ, 1.2f));
        } else {
            double dx = entity.getX() - entity.xo;
            double dy = entity.getY() - entity.yo;
            double dz = entity.getZ() - entity.zo;
            boolean inAir = !entity.onGround()
                    && !entity.isInWater()
                    && !entity.isInLava()
                    && entity.getVehicle() == null
                    && (entity.getDeltaMovement().lengthSqr() > 0.03 || (dx * dx + dy * dy + dz * dz) > 0.03);
            if (inAir) {
                double vertVel = Math.abs(entity.getDeltaMovement().y) > 0.02 ? entity.getDeltaMovement().y : dy;
                float pitch = Mth.clamp((float) (-vertVel * 32.0), -25.0f, 35.0f);
                float pivotY = entity.isBaby() ? 0.35f : 0.7f;
                poseStack.translate(0.0, pivotY, 0.0);
                poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
                poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(bob * 1.1f) * 6.0f));
                poseStack.translate(0.0, -pivotY, 0.0);
            }
        }
    }
}
