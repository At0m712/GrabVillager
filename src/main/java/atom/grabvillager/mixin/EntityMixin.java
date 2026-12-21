package atom.grabvillager.mixin;

import atom.grabvillager.core.GrabManager;
import atom.grabvillager.logic.IEntityPassengerCheck;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin implements IEntityPassengerCheck {

    @Shadow
    protected abstract boolean canAddPassenger(Entity passenger);

    @Override
    public boolean grabvillager$canAcceptPassenger(Entity passenger) {
        return this.canAddPassenger(passenger);
    }

    // Allow players to carry a single grabbable passenger
    @Inject(method = "canAddPassenger", at = @At("HEAD"), cancellable = true)
    private void grabvillager$allowPlayerPassenger(Entity passenger, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player
                && player.isAlive()
                && player.getPassengers().isEmpty()
                && GrabManager.isGrabbable(passenger)) {
            cir.setReturnValue(true);
        }
    }

    // Allow living players without passengers to accept a rider
    @Inject(method = "couldAcceptPassenger", at = @At("HEAD"), cancellable = true)
    private void grabvillager$allowAccept(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && player.isAlive() && player.getPassengers().isEmpty()) {
            cir.setReturnValue(true);
        }
    }

    // Bypass EntityType.canSerialize() check so grabbable entities can ride players
    @Redirect(
            method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z")
    )
    private boolean grabvillager$allowPlayerVehicleSerialize(EntityType<?> instance, Entity vehicle, boolean force, boolean sendEvent) {
        if (vehicle instanceof Player && GrabManager.isGrabbable((Entity) (Object) this)) {
            return true;
        }
        return instance.canSerialize();
    }
}
