package atom.grabvillager.mixin;

import atom.grabvillager.logic.FlightPhysics;
import atom.grabvillager.logic.IThrownVillager;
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

import java.util.UUID;

@Mixin(LivingEntity.class)
public abstract class VillagerFlightMixin extends Entity implements IThrownVillager {

    @Unique private int grabvillager$thrownTicks = 0;
    @Unique private int grabvillager$flightTotalTicks = 0;
    @Unique private UUID grabvillager$thrower = null;
    @Unique private boolean grabvillager$hasBounced = false;
    @Unique private int grabvillager$bounceGraceTicks = 0;

    protected VillagerFlightMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public void grabvillager$setThrownTicks(int ticks) {
        this.grabvillager$thrownTicks = ticks;
        this.grabvillager$flightTotalTicks = 0;
        this.grabvillager$hasBounced = false;
        this.grabvillager$bounceGraceTicks = 0;
        if (ticks <= 0) {
            this.grabvillager$thrower = null;
        }
    }

    @Override
    public int grabvillager$getThrownTicks() {
        return this.grabvillager$thrownTicks;
    }

    @Override
    public void grabvillager$setThrower(UUID uuid) {
        this.grabvillager$thrower = uuid;
    }

    @Override
    public UUID grabvillager$getThrower() {
        return this.grabvillager$thrower;
    }

    @Override
    public boolean grabvillager$hasBounced() {
        return this.grabvillager$hasBounced;
    }

    @Override
    public void grabvillager$setHasBounced(boolean bounced) {
        this.grabvillager$hasBounced = bounced;
    }

    @Override
    public int grabvillager$getBounceGraceTicks() {
        return this.grabvillager$bounceGraceTicks;
    }

    @Override
    public void grabvillager$setBounceGraceTicks(int ticks) {
        this.grabvillager$bounceGraceTicks = ticks;
    }

    // Cancel fall damage while the entity is in thrown flight
    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    private void grabvillager$cancelFallDamage(double fallDistance, float multiplier, DamageSource damageSource, CallbackInfoReturnable<Boolean> cir) {
        if (this.grabvillager$thrownTicks > 0) {
            this.resetFallDistance();
            cir.setReturnValue(false);
        }
    }

    // Delegate flight effects, catch mechanic, soft bounce, and landing logic to FlightPhysics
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
                    serverLevel, self, this, this.grabvillager$thrownTicks, this.grabvillager$flightTotalTicks
            );
            if (this.grabvillager$thrownTicks == 0) {
                this.grabvillager$flightTotalTicks = 0;
            }
        }
    }
}
