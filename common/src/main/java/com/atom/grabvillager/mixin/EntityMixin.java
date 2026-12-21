package com.atom.grabvillager.mixin;

import com.atom.grabvillager.logic.GrabVillagerLogic;
import com.atom.grabvillager.logic.IEntityPassengerCheck;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin implements IEntityPassengerCheck {

    @Shadow
    protected abstract boolean canAddPassenger(Entity passenger);

    @Override
    public boolean grabvillager$canAcceptPassenger(Entity passenger) {
        return this.canAddPassenger(passenger);
    }

    // 1. Allow the player to accept a villager or grabbable passenger
    @Inject(method = "canAddPassenger", at = @At("HEAD"), cancellable = true)
    private void grabvillager$allowPlayerPassenger(Entity passenger, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player
                && player.isAlive()
                && player.getPassengers().isEmpty()
                && GrabVillagerLogic.isGrabbable(passenger)) {
            cir.setReturnValue(true);
        }
    }

    // 2. Allow couldAcceptPassenger on players
    @Inject(method = "couldAcceptPassenger", at = @At("HEAD"), cancellable = true)
    private void grabvillager$allowAccept(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && player.isAlive() && player.getPassengers().isEmpty()) {
            cir.setReturnValue(true);
        }
    }
}
