package atom.grabvillager.duck.client;

public interface IGrabVillagerState {
    boolean grabvillager$isLocal();
    void grabvillager$setLocal(boolean local);

    boolean grabvillager$isCarrying();
    void grabvillager$setCarrying(boolean carrying);

    float grabvillager$getThrowProgress();
    void grabvillager$setThrowProgress(float progress);

    float grabvillager$getChargeProgress();
    void grabvillager$setChargeProgress(float progress);
}
