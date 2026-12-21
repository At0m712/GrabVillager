package atom.grabvillager.mixin;

import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.logic.GrabVillagerLogic;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class CarriedMobTargetMixin {

    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void grabvillager$onSetTarget(LivingEntity target, CallbackInfo ci) {
        if (!GrabVillagerConfig.protectCarriedFromAggro) return;
        Mob self = (Mob) (Object) this;
        if (grabvillager$isCarriedGrabbable(self) || grabvillager$isCarriedGrabbable(target)) {
            ci.cancel();
        }
    }

    @Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void grabvillager$onCanAttack(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (!GrabVillagerConfig.protectCarriedFromAggro) return;
        Mob self = (Mob) (Object) this;
        if (grabvillager$isCarriedGrabbable(self) || grabvillager$isCarriedGrabbable(target)) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private static boolean grabvillager$isCarriedGrabbable(Entity entity) {
        return entity != null && entity.getVehicle() instanceof Player && GrabVillagerLogic.isGrabbable(entity);
    }
}
