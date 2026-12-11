package atom.grabvillager.mixin;

import atom.grabvillager.core.FlightPhysics;
import atom.grabvillager.duck.IThrownVillager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class VillagerFlightMixin extends Entity implements IThrownVillager {

    @Unique private int grabvillager$thrownTicks = 0;
    @Unique private int grabvillager$flightTotalTicks = 0;

    protected VillagerFlightMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public void grabvillager$setThrownTicks(int ticks) {
        this.grabvillager$thrownTicks = ticks;
        this.grabvillager$flightTotalTicks = 0;
    }

    @Override
    public int grabvillager$getThrownTicks() {
        return this.grabvillager$thrownTicks;
    }

    // Cancel fall damage while the entity is in thrown flight
    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    private void grabvillager$cancelFallDamage(double fallDistance, float multiplier, DamageSource damageSource, CallbackInfoReturnable<Boolean> cir) {
        if (this.grabvillager$thrownTicks > 0) {
            this.resetFallDistance();
            cir.setReturnValue(false);
        }
    }

    // Delegate flight effects and landing logic to FlightPhysics
    @Inject(method = "tick", at = @At("TAIL"))
    private void grabvillager$onFlightTick(CallbackInfo ci) {
        if (this.grabvillager$thrownTicks <= 0) {
            return;
        }

        this.grabvillager$thrownTicks--;
        this.grabvillager$flightTotalTicks++;

        if (this.level() instanceof ServerLevel serverLevel) {
            LivingEntity self = (LivingEntity) (Object) this;
            this.grabvillager$thrownTicks = FlightPhysics.tickFlight(
                    serverLevel, self, this.grabvillager$thrownTicks, this.grabvillager$flightTotalTicks
            );
            if (this.grabvillager$thrownTicks == 0) {
                this.grabvillager$flightTotalTicks = 0;
            }
        }
    }
}