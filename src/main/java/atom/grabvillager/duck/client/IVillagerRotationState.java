package atom.grabvillager.duck.client;

// Duck interface for LivingEntityRenderState to pass carrier, charge, posture, and flight data
public interface IVillagerRotationState {
    boolean grabvillager$isRidingPlayer();
    void grabvillager$setRidingPlayer(boolean riding);

    boolean grabvillager$isRidingLocalPlayer();
    void grabvillager$setRidingLocalPlayer(boolean local);

    float grabvillager$getPlayerSwimAmount();
    void grabvillager$setPlayerSwimAmount(float amount);

    boolean grabvillager$isPlayerCrouching();
    void grabvillager$setPlayerCrouching(boolean crouching);

    float grabvillager$getChargeProgress();
    void grabvillager$setChargeProgress(float progress);

    boolean grabvillager$isBaby();
    void grabvillager$setBaby(boolean baby);

    boolean grabvillager$isLlama();
    void grabvillager$setLlama(boolean llama);

    boolean grabvillager$isFlyingInAir();
    void grabvillager$setFlyingInAir(boolean flying);

    float grabvillager$getFlightPitch();
    void grabvillager$setFlightPitch(float pitch);
}
