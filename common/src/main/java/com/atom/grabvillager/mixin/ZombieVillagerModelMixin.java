package com.atom.grabvillager.mixin;

import com.atom.grabvillager.logic.GrabVillagerLogic;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.ZombieVillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ZombieVillagerModel.class)
public abstract class ZombieVillagerModelMixin<T extends Zombie> extends HumanoidModel<T> {

    public ZombieVillagerModelMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/monster/Zombie;FFFFF)V", at = @At("TAIL"))
    private void grabvillager$animateFlyingZombieVillager(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (GrabVillagerLogic.isGrabbable(entity) && !entity.onGround() && !entity.isInWater() && entity.getVehicle() == null && entity.getDeltaMovement().lengthSqr() > 0.03) {
            float wiggle = ageInTicks * 1.3f;

            this.rightLeg.xRot = Mth.sin(wiggle) * 0.9f;
            this.rightLeg.zRot = Mth.cos(wiggle * 0.5f) * 0.25f;
            this.leftLeg.xRot = -Mth.sin(wiggle) * 0.9f;
            this.leftLeg.zRot = -Mth.cos(wiggle * 0.5f) * 0.25f;

            this.rightArm.xRot = -2.2f + Mth.sin(wiggle * 0.9f) * 0.4f;
            this.leftArm.xRot = -2.2f - Mth.sin(wiggle * 0.9f) * 0.4f;
            this.rightArm.zRot = 0.35f + Mth.cos(wiggle * 0.6f) * 0.2f;
            this.leftArm.zRot = -0.35f - Mth.cos(wiggle * 0.6f) * 0.2f;

            this.head.zRot = Mth.sin(wiggle * 0.6f) * 0.25f;
            this.head.xRot += Mth.cos(wiggle * 0.7f) * 0.2f;
        }
    }
}
