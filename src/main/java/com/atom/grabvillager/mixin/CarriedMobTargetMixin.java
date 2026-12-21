package com.atom.grabvillager.mixin;

import com.atom.grabvillager.config.GrabVillagerConfig;
import com.atom.grabvillager.logic.GrabVillagerLogic;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class CarriedMobTargetMixin {

    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void grabvillager$onSetTarget(LivingEntity target, CallbackInfo ci) {
        if (!GrabVillagerConfig.protectCarriedFromAggro) return;
        Mob self = (Mob) (Object) this;
        if (self.getVehicle() instanceof Player) {
            ci.cancel();
            return;
        }
        if (target != null && target.getVehicle() instanceof Player && GrabVillagerLogic.isGrabbable(target)) {
            ci.cancel();
        }
    }
}
