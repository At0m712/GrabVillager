package atom.grabvillager.mixin.client;

import atom.grabvillager.duck.client.IVillagerRotationState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin implements IVillagerRotationState {

    @Unique private boolean grabvillager$isRidingPlayer;
    @Unique private boolean grabvillager$isRidingLocalPlayer;
    @Unique private float grabvillager$playerSwimAmount;
    @Unique private boolean grabvillager$isPlayerCrouching;
    @Unique private float grabvillager$chargeProgress;
    @Unique private boolean grabvillager$isBaby;
    @Unique private boolean grabvillager$isLlama;
    @Unique private boolean grabvillager$isFlyingInAir;
    @Unique private float grabvillager$flightPitch;

    @Override public boolean grabvillager$isRidingPlayer() { return grabvillager$isRidingPlayer; }
    @Override public void grabvillager$setRidingPlayer(boolean riding) { this.grabvillager$isRidingPlayer = riding; }

    @Override public boolean grabvillager$isRidingLocalPlayer() { return grabvillager$isRidingLocalPlayer; }
    @Override public void grabvillager$setRidingLocalPlayer(boolean local) { this.grabvillager$isRidingLocalPlayer = local; }

    @Override public float grabvillager$getPlayerSwimAmount() { return grabvillager$playerSwimAmount; }
    @Override public void grabvillager$setPlayerSwimAmount(float amount) { this.grabvillager$playerSwimAmount = amount; }

    @Override public boolean grabvillager$isPlayerCrouching() { return grabvillager$isPlayerCrouching; }
    @Override public void grabvillager$setPlayerCrouching(boolean crouching) { this.grabvillager$isPlayerCrouching = crouching; }

    @Override public float grabvillager$getChargeProgress() { return grabvillager$chargeProgress; }
    @Override public void grabvillager$setChargeProgress(float progress) { this.grabvillager$chargeProgress = progress; }

    @Override public boolean grabvillager$isBaby() { return grabvillager$isBaby; }
    @Override public void grabvillager$setBaby(boolean baby) { this.grabvillager$isBaby = baby; }

    @Override public boolean grabvillager$isLlama() { return grabvillager$isLlama; }
    @Override public void grabvillager$setLlama(boolean llama) { this.grabvillager$isLlama = llama; }

    @Override public boolean grabvillager$isFlyingInAir() { return grabvillager$isFlyingInAir; }
    @Override public void grabvillager$setFlyingInAir(boolean flying) { this.grabvillager$isFlyingInAir = flying; }

    @Override public float grabvillager$getFlightPitch() { return grabvillager$flightPitch; }
    @Override public void grabvillager$setFlightPitch(float pitch) { this.grabvillager$flightPitch = pitch; }
}
