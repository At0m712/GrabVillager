package atom.grabvillager.mixin.client;

import atom.grabvillager.duck.client.IVillagerRotationState;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.ZombieVillagerRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class HumanoidFlightModelMixin {

    // Animate panicked limbs and head for thrown Zombie Villagers
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void grabvillager$animateFlyingZombieVillager(HumanoidRenderState state, CallbackInfo ci) {
        if (!(state instanceof ZombieVillagerRenderState)
                || !(state instanceof IVillagerRotationState rotState)
                || !rotState.grabvillager$isFlyingInAir()) {
            return;
        }

        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        float wiggle = state.ageInTicks * 1.3f;

        model.rightLeg.xRot = Mth.sin(wiggle) * 0.9f;
        model.rightLeg.zRot = Mth.cos(wiggle * 0.5f) * 0.25f;
        model.leftLeg.xRot = -Mth.sin(wiggle) * 0.9f;
        model.leftLeg.zRot = -Mth.cos(wiggle * 0.5f) * 0.25f;

        model.rightArm.xRot = -2.2f + Mth.sin(wiggle * 1.2f) * 0.6f;
        model.rightArm.zRot = 0.35f + Mth.cos(wiggle * 0.9f) * 0.25f;
        model.leftArm.xRot = -2.2f - Mth.sin(wiggle * 1.2f) * 0.6f;
        model.leftArm.zRot = -0.35f - Mth.cos(wiggle * 0.9f) * 0.25f;

        model.head.zRot = Mth.sin(wiggle * 0.6f) * 0.25f;
        model.head.xRot += Mth.cos(wiggle * 0.7f) * 0.2f;
    }
}
