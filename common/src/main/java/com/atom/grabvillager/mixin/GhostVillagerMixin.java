package com.atom.grabvillager.mixin;

import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class GhostVillagerMixin {

    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
    private void grabvillager$onIsPickable(CallbackInfoReturnable<Boolean> cir) {
        if (GrabVillagerLogic.isGrabbable((Entity) (Object) this) && ((LivingEntity) (Object) this).getVehicle() instanceof Player) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void grabvillager$onCanAttack(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (!GrabVillagerConfig.protectCarriedFromAggro) return;
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof Mob && self.getVehicle() instanceof Player) {
            cir.setReturnValue(false);
            return;
        }
        if (target != null && target.getVehicle() instanceof Player && GrabVillagerLogic.isGrabbable(target)) {
            cir.setReturnValue(false);
        }
    }
}
