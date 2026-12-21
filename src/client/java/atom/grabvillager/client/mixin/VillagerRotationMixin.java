package atom.grabvillager.client.mixin;

import atom.grabvillager.client.GrabVillagerClientLogic;
import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.logic.GrabVillagerLogic;
import atom.grabvillager.client.IVillagerRotationState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class VillagerRotationMixin {

    // Extract carrier posture, smoothed charge progress, entity type, and airborne flight state
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void grabvillager$onExtractRenderState(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        if (!(state instanceof IVillagerRotationState customState)) {
            return;
        }

        if (!GrabVillagerLogic.isGrabbable(entity)) {
            customState.grabvillager$setRidingPlayer(false);
            customState.grabvillager$setFlyingInAir(false);
            return;
        }

        customState.grabvillager$setBaby(entity.isBaby());
        customState.grabvillager$setLlama(entity instanceof Llama);

        if (entity.getVehicle() instanceof Player player) {
            customState.grabvillager$setRidingPlayer(true);
            customState.grabvillager$setRidingLocalPlayer(player == Minecraft.getInstance().player);
            customState.grabvillager$setPlayerSwimAmount(player.getSwimAmount(partialTick));
            customState.grabvillager$setPlayerCrouching(player.isCrouching());
            customState.grabvillager$setChargeProgress(
                    GrabVillagerClientLogic.getInterpolatedCharge(player.getUUID(), partialTick)
            );
            customState.grabvillager$setFlyingInAir(false);
            customState.grabvillager$setFlightPitch(0.0f);
        } else {
            customState.grabvillager$setRidingPlayer(false);
            customState.grabvillager$setRidingLocalPlayer(false);
            customState.grabvillager$setChargeProgress(0.0f);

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

            customState.grabvillager$setFlyingInAir(inAir);
            double vertVel = Math.abs(entity.getDeltaMovement().y) > 0.02 ? entity.getDeltaMovement().y : dy;
            customState.grabvillager$setFlightPitch(inAir ? Mth.clamp((float) (-vertVel * 32.0), -25.0f, 35.0f) : 0.0f);
        }
    }

    // Apply carry posture (with baby pivot & llama horizontal carry), subtle bob/tremble, and flight pitch tilt
    @Inject(method = "setupRotations", at = @At("TAIL"))
    private void grabvillager$onSetupRotations(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo ci) {
        if (!(state instanceof IVillagerRotationState customState)) {
            return;
        }

        if (customState.grabvillager$isRidingPlayer()) {
            float charge = customState.grabvillager$getChargeProgress();
            float progress = !GrabVillagerConfig.allowTools ? 1.0f : charge;
            float swimAmount = customState.grabvillager$getPlayerSwimAmount();
            float sneakAngle = customState.grabvillager$isPlayerCrouching() ? 28.65f : 0.0f;

            // Organic breathing/carry bob and max-charge tremble
            float bob = Mth.sin(state.ageInTicks * 0.2f) * 0.02f;
            float trembleX = 0.0f;
            float trembleRoll = 0.0f;
            if (charge >= 0.8f) {
                float intensity = (charge - 0.8f) / 0.2f;
                trembleX = Mth.sin(state.ageInTicks * 2.8f) * 0.025f * intensity;
                trembleRoll = Mth.cos(state.ageInTicks * 3.1f) * 3.0f * intensity;
            }

            if (customState.grabvillager$isLlama()) {
                // Keep Llamas horizontally oriented instead of tipping vertically
                float baseAngleX = Mth.lerp(swimAmount, sneakAngle, 45.0f);
                poseStack.translate(trembleX, 0.5 + bob, 0.0);
                poseStack.rotateDegrees(Axis.YP, 180.0f * (1.0f - progress));
                poseStack.rotateDegrees(Axis.XP, Mth.lerp(progress, baseAngleX * 0.35f, 12.0f));
                poseStack.rotateDegrees(Axis.ZP, trembleRoll);
                poseStack.translate(0.0, -0.5, 0.0);

                float offsetY = Mth.lerp(progress, -0.05f, 0.05f);
                float offsetZ = Mth.lerp(progress, -0.25f, 0.25f);
                poseStack.translate(0.0, offsetY, offsetZ);
                return;
            }

            // Use lower pivot for baby villagers so they rest properly on hands/back
            float pivotY = customState.grabvillager$isBaby() ? 0.45f : 0.9f;
            poseStack.translate(trembleX, pivotY + bob, 0.0);

            float angleY = 180.0f * (1.0f - progress);
            poseStack.rotateDegrees(Axis.YP, angleY);

            float baseAngleX = Mth.lerp(swimAmount, sneakAngle, 90.0f);
            float angleX = Mth.lerp(progress, baseAngleX, 90.0f);
            poseStack.rotateDegrees(Axis.XP, angleX);
            poseStack.rotateDegrees(Axis.ZP, trembleRoll);

            poseStack.translate(0.0, -pivotY, 0.0);

            float sneakZ = customState.grabvillager$isPlayerCrouching() ? -0.02f : -0.15f;
            float baseZ = Mth.lerp(swimAmount, sneakZ, 1.0f);
            float offsetZ = Mth.lerp(progress, baseZ, 1.2f);

            float sneakY = customState.grabvillager$isPlayerCrouching() ? -0.1f : -0.2f;
            float baseY = Mth.lerp(swimAmount, sneakY, -0.6f);
            float offsetY = Mth.lerp(progress, baseY, -0.2f);

            poseStack.translate(0.0, offsetY, offsetZ);
        } else if (customState.grabvillager$isFlyingInAir()) {
            // Subtle flight pitch aligned with trajectory & comedic mid-air wobble
            float pivotY = customState.grabvillager$isBaby() ? 0.35f : 0.7f;
            poseStack.translate(0.0, pivotY, 0.0);
            poseStack.rotateDegrees(Axis.XP, customState.grabvillager$getFlightPitch());
            poseStack.rotateDegrees(Axis.ZP, Mth.sin(state.ageInTicks * 1.1f) * 6.0f);
            poseStack.translate(0.0, -pivotY, 0.0);
        }
    }
}
