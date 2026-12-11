package atom.grabvillager.mixin.client;

import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.core.GrabManager;
import atom.grabvillager.duck.client.IVillagerRotationState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class VillagerRotationMixin {

    // Extract carrier state and synced charge progress before rendering
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void grabvillager$onExtractRenderState(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        if (!(state instanceof IVillagerRotationState customState)) {
            return;
        }

        if (GrabManager.isGrabbable(entity) && entity.getVehicle() instanceof Player player) {
            customState.grabvillager$setRidingPlayer(true);
            customState.grabvillager$setRidingLocalPlayer(player == Minecraft.getInstance().player);
            customState.grabvillager$setPlayerSwimAmount(player.getSwimAmount(partialTick));
            customState.grabvillager$setPlayerCrouching(player.isCrouching());
            customState.grabvillager$setChargeProgress(GrabManager.getChargeProgress(player.getUUID()));
        } else {
            customState.grabvillager$setRidingPlayer(false);
            customState.grabvillager$setRidingLocalPlayer(false);
            customState.grabvillager$setChargeProgress(0.0f);
        }
    }

    // Apply carry and throw-charge rotations using the extracted render state
    @Inject(method = "setupRotations", at = @At("TAIL"))
    private void grabvillager$onSetupRotations(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo ci) {
        if (!(state instanceof IVillagerRotationState customState) || !customState.grabvillager$isRidingPlayer()) {
            return;
        }

        float progress = !GrabVillagerConfig.allowTools ? 1.0f : customState.grabvillager$getChargeProgress();
        float swimAmount = customState.grabvillager$getPlayerSwimAmount();
        float sneakAngle = customState.grabvillager$isPlayerCrouching() ? 28.65f : 0.0f;

        poseStack.translate(0.0, 0.9, 0.0);

        float angleY = 180.0f * (1.0f - progress);
        poseStack.rotateDegrees(Axis.YP, angleY);

        float baseAngleX = Mth.lerp(swimAmount, sneakAngle, 90.0f);
        float angleX = baseAngleX * (1.0f - progress) + 90.0f * progress;
        poseStack.rotateDegrees(Axis.XP, angleX);

        poseStack.translate(0.0, -0.9, 0.0);

        float sneakZ = customState.grabvillager$isPlayerCrouching() ? -0.02f : -0.15f;
        float baseZ = Mth.lerp(swimAmount, sneakZ, 1.0f);
        float offsetZ = baseZ * (1.0f - progress) + 1.2f * progress;

        float sneakY = customState.grabvillager$isPlayerCrouching() ? -0.1f : -0.2f;
        float baseY = Mth.lerp(swimAmount, sneakY, -0.6f);
        float offsetY = baseY * (1.0f - progress) + -0.2f * progress;

        poseStack.translate(0.0, offsetY, offsetZ);
    }
}