package atom.grabvillager.mixin;

import atom.grabvillager.core.GrabManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class GhostVillagerMixin {

    // Make carried entities non-pickable so player raycasts pass right through them
    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
    private void grabvillager$onIsPickable(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.getVehicle() instanceof Player && GrabManager.isGrabbable(self)) {
            cir.setReturnValue(false);
        }
    }
}