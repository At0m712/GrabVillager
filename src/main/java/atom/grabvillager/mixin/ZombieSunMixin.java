package atom.grabvillager.mixin;

import atom.grabvillager.config.GrabVillagerConfig;
import atom.grabvillager.logic.GrabVillagerLogic;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Zombie.class)
public abstract class ZombieSunMixin {

    // Prevent carried zombie villagers from burning in sunlight
    @Inject(method = "isSunSensitive", at = @At("HEAD"), cancellable = true)
    private void grabvillager$noSunburnWhenCarried(CallbackInfoReturnable<Boolean> cir) {
        if (!GrabVillagerConfig.protectZombieSunburn) return;
        Zombie self = (Zombie) (Object) this;
        if (self.getVehicle() instanceof Player && GrabVillagerLogic.isGrabbable(self)) {
            cir.setReturnValue(false);
        }
    }
}
