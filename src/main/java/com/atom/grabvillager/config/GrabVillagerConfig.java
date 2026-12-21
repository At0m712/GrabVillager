package com.atom.grabvillager.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;

public class GrabVillagerConfig {
    // --- Server-synced gameplay rules (12) ---
    public static float throwMultiplier = 1.0f;         // 0.1 .. 3.0
    public static int chargeTimeTicks = 20;             // 10 .. 60 (0.5s .. 3.0s)
    public static boolean allowTools = false;
    public static boolean enableThrowing = true;
    public static boolean requireSneakToGrab = true;
    public static boolean allowVehiclePlacement = true;
    public static boolean allowCatchMechanic = true;
    public static boolean allowSoftBounce = true;
    public static boolean protectCarriedFromAggro = true;
    public static boolean dismountOnDisconnect = true;
    public static boolean protectZombieSunburn = true;
    public static boolean babyThrowCelebration = true;

    // --- Client HUD & visual options (15) ---
    public static boolean showHudBadge = true;
    public static int badgeHealthMode = 0;              // 0=Always, 1=Injured Only, 2=Off
    public static int badgePosition = 0;                // 0=Above Hotbar, 1=Top Center, 2=Top Left, 3=Top Right
    public static int badgeOffsetX = 0;                 // -400 .. 400
    public static int badgeOffsetY = 0;                 // -400 .. 400

    public static boolean showChargeBar = true;
    public static boolean showTrajectoryPreview = true;
    public static boolean showChargePercent = true;
    public static int barStyle = 0;                     // 0=Classic, 1=Segmented, 2=Pill, 3=Minimal, 4=Crosshair Ring
    public static int barColorIndex = 0;                // 0..7
    public static int barAnchor = 0;                    // 0=Above Hotbar, 1=Under Crosshair, 2=Top Center, 3=Left, 4=Right, 5=Bottom Right
    public static boolean barVertical = false;
    public static float barSize = 1.0f;                 // 0.5 .. 2.0
    public static int barOffsetX = 0;                   // -500 .. 500
    public static int barOffsetY = 0;                   // -500 .. 500

    // --- Audio options (5) ---
    public static boolean enableSounds = true;
    public static float soundVolume = 1.0f;             // 0.0 .. 1.0
    public static boolean enableChargeDing = true;
    public static boolean enableThrowWhoosh = true;
    public static boolean enableMobVoices = true;

    // --- Preserved local gameplay values while connected to a remote server ---
    private static float localThrowMultiplier = 1.0f;
    private static int localChargeTimeTicks = 20;
    private static boolean localAllowTools = false;
    private static boolean localEnableThrowing = true;
    private static boolean localRequireSneakToGrab = true;
    private static boolean localAllowVehiclePlacement = true;
    private static boolean localAllowCatchMechanic = true;
    private static boolean localAllowSoftBounce = true;
    private static boolean localProtectCarriedFromAggro = true;
    private static boolean localDismountOnDisconnect = true;
    private static boolean localProtectZombieSunburn = true;
    private static boolean localBabyThrowCelebration = true;
    private static boolean serverLocked = false;

    private static final Logger LOG = LoggerFactory.getLogger("Grab Villager");
    private static final File FILE = Paths.get("config", "grabvillager.json").toFile();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static boolean isServerLocked() {
        return serverLocked;
    }

    public static void applyServerSync(
            float serverThrowMultiplier,
            int serverChargeTimeTicks,
            boolean serverAllowTools,
            boolean serverEnableThrowing,
            boolean serverRequireSneakToGrab,
            boolean serverAllowVehiclePlacement,
            boolean serverAllowCatchMechanic,
            boolean serverAllowSoftBounce,
            boolean serverProtectCarriedFromAggro,
            boolean serverDismountOnDisconnect,
            boolean serverProtectZombieSunburn,
            boolean serverBabyThrowCelebration
    ) {
        if (!serverLocked) {
            captureLocalGameplay();
        }
        serverLocked = true;
        throwMultiplier = clamp(serverThrowMultiplier, 0.1f, 3.0f);
        chargeTimeTicks = Math.max(10, Math.min(60, serverChargeTimeTicks));
        allowTools = serverAllowTools;
        enableThrowing = serverEnableThrowing;
        requireSneakToGrab = serverRequireSneakToGrab;
        allowVehiclePlacement = serverAllowVehiclePlacement;
        allowCatchMechanic = serverAllowCatchMechanic;
        allowSoftBounce = serverAllowSoftBounce;
        protectCarriedFromAggro = serverProtectCarriedFromAggro;
        dismountOnDisconnect = serverDismountOnDisconnect;
        protectZombieSunburn = serverProtectZombieSunburn;
        babyThrowCelebration = serverBabyThrowCelebration;
    }

    public static void resetServerSync() {
        if (!serverLocked) {
            return;
        }
        serverLocked = false;
        throwMultiplier = localThrowMultiplier;
        chargeTimeTicks = localChargeTimeTicks;
        allowTools = localAllowTools;
        enableThrowing = localEnableThrowing;
        requireSneakToGrab = localRequireSneakToGrab;
        allowVehiclePlacement = localAllowVehiclePlacement;
        allowCatchMechanic = localAllowCatchMechanic;
        allowSoftBounce = localAllowSoftBounce;
        protectCarriedFromAggro = localProtectCarriedFromAggro;
        dismountOnDisconnect = localDismountOnDisconnect;
        protectZombieSunburn = localProtectZombieSunburn;
        babyThrowCelebration = localBabyThrowCelebration;
    }

    private static void captureLocalGameplay() {
        localThrowMultiplier = throwMultiplier;
        localChargeTimeTicks = chargeTimeTicks;
        localAllowTools = allowTools;
        localEnableThrowing = enableThrowing;
        localRequireSneakToGrab = requireSneakToGrab;
        localAllowVehiclePlacement = allowVehiclePlacement;
        localAllowCatchMechanic = allowCatchMechanic;
        localAllowSoftBounce = allowSoftBounce;
        localProtectCarriedFromAggro = protectCarriedFromAggro;
        localDismountOnDisconnect = dismountOnDisconnect;
        localProtectZombieSunburn = protectZombieSunburn;
        localBabyThrowCelebration = babyThrowCelebration;
    }

    public static void resetGameplayDefaults() {
        if (serverLocked) return;
        throwMultiplier = 1.0f;
        chargeTimeTicks = 20;
        allowTools = false;
        enableThrowing = true;
        requireSneakToGrab = true;
        allowVehiclePlacement = true;
        allowCatchMechanic = true;
        allowSoftBounce = true;
        protectCarriedFromAggro = true;
        dismountOnDisconnect = true;
        protectZombieSunburn = true;
        babyThrowCelebration = true;
    }

    public static void resetHudDefaults() {
        showHudBadge = true;
        badgeHealthMode = 0;
        badgePosition = 0;
        badgeOffsetX = 0;
        badgeOffsetY = 0;

        showChargeBar = true;
        showTrajectoryPreview = true;
        showChargePercent = true;
        barStyle = 0;
        barColorIndex = 0;
        barAnchor = 0;
        barVertical = false;
        barSize = 1.0f;
        barOffsetX = 0;
        barOffsetY = 0;
    }

    public static void resetAudioDefaults() {
        enableSounds = true;
        soundVolume = 1.0f;
        enableChargeDing = true;
        enableThrowWhoosh = true;
        enableMobVoices = true;
    }

    public static void resetDefaults() {
        resetGameplayDefaults();
        resetHudDefaults();
        resetAudioDefaults();
    }

    public static void load() {
        if (!FILE.exists()) {
            save();
            return;
        }

        try (FileReader reader = new FileReader(FILE, StandardCharsets.UTF_8)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            if (json == null) {
                save();
                return;
            }

            if (json.has("throwMultiplier")) throwMultiplier = json.get("throwMultiplier").getAsFloat();
            if (json.has("chargeTimeTicks")) chargeTimeTicks = json.get("chargeTimeTicks").getAsInt();
            if (json.has("allowTools")) allowTools = json.get("allowTools").getAsBoolean();
            if (json.has("enableThrowing")) enableThrowing = json.get("enableThrowing").getAsBoolean();
            if (json.has("requireSneakToGrab")) requireSneakToGrab = json.get("requireSneakToGrab").getAsBoolean();
            if (json.has("allowVehiclePlacement")) allowVehiclePlacement = json.get("allowVehiclePlacement").getAsBoolean();
            if (json.has("allowCatchMechanic")) allowCatchMechanic = json.get("allowCatchMechanic").getAsBoolean();
            if (json.has("allowSoftBounce")) allowSoftBounce = json.get("allowSoftBounce").getAsBoolean();
            if (json.has("protectCarriedFromAggro")) protectCarriedFromAggro = json.get("protectCarriedFromAggro").getAsBoolean();
            if (json.has("dismountOnDisconnect")) dismountOnDisconnect = json.get("dismountOnDisconnect").getAsBoolean();
            if (json.has("protectZombieSunburn")) protectZombieSunburn = json.get("protectZombieSunburn").getAsBoolean();
            if (json.has("babyThrowCelebration")) babyThrowCelebration = json.get("babyThrowCelebration").getAsBoolean();

            if (json.has("showHudBadge")) showHudBadge = json.get("showHudBadge").getAsBoolean();
            if (json.has("badgeHealthMode")) badgeHealthMode = json.get("badgeHealthMode").getAsInt();
            if (json.has("badgePosition")) badgePosition = json.get("badgePosition").getAsInt();
            if (json.has("badgeOffsetX")) badgeOffsetX = json.get("badgeOffsetX").getAsInt();
            if (json.has("badgeOffsetY")) badgeOffsetY = json.get("badgeOffsetY").getAsInt();

            if (json.has("showChargeBar")) showChargeBar = json.get("showChargeBar").getAsBoolean();
            if (json.has("showTrajectoryPreview")) showTrajectoryPreview = json.get("showTrajectoryPreview").getAsBoolean();
            if (json.has("showChargePercent")) showChargePercent = json.get("showChargePercent").getAsBoolean();
            if (json.has("barStyle")) barStyle = json.get("barStyle").getAsInt();
            if (json.has("barColorIndex")) barColorIndex = json.get("barColorIndex").getAsInt();
            if (json.has("barAnchor")) barAnchor = json.get("barAnchor").getAsInt();
            if (json.has("barVertical")) barVertical = json.get("barVertical").getAsBoolean();
            if (json.has("barSize")) barSize = json.get("barSize").getAsFloat();
            if (json.has("barOffsetX")) barOffsetX = json.get("barOffsetX").getAsInt();
            if (json.has("barOffsetY")) barOffsetY = json.get("barOffsetY").getAsInt();

            if (json.has("enableSounds")) enableSounds = json.get("enableSounds").getAsBoolean();
            if (json.has("soundVolume")) soundVolume = json.get("soundVolume").getAsFloat();
            if (json.has("enableChargeDing")) enableChargeDing = json.get("enableChargeDing").getAsBoolean();
            if (json.has("enableThrowWhoosh")) enableThrowWhoosh = json.get("enableThrowWhoosh").getAsBoolean();
            if (json.has("enableMobVoices")) enableMobVoices = json.get("enableMobVoices").getAsBoolean();

            clampAll();
            captureLocalGameplay();
        } catch (Exception e) {
            LOG.warn("Failed to load config from {}, using defaults.", FILE.getPath(), e);
        }
    }

    public static void save() {
        try {
            clampAll();
            if (!serverLocked) {
                captureLocalGameplay();
            }

            File parent = FILE.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }

            JsonObject json = new JsonObject();
            json.addProperty("throwMultiplier", localThrowMultiplier);
            json.addProperty("chargeTimeTicks", localChargeTimeTicks);
            json.addProperty("allowTools", localAllowTools);
            json.addProperty("enableThrowing", localEnableThrowing);
            json.addProperty("requireSneakToGrab", localRequireSneakToGrab);
            json.addProperty("allowVehiclePlacement", localAllowVehiclePlacement);
            json.addProperty("allowCatchMechanic", localAllowCatchMechanic);
            json.addProperty("allowSoftBounce", localAllowSoftBounce);
            json.addProperty("protectCarriedFromAggro", localProtectCarriedFromAggro);
            json.addProperty("dismountOnDisconnect", localDismountOnDisconnect);
            json.addProperty("protectZombieSunburn", localProtectZombieSunburn);
            json.addProperty("babyThrowCelebration", localBabyThrowCelebration);

            json.addProperty("showHudBadge", showHudBadge);
            json.addProperty("badgeHealthMode", badgeHealthMode);
            json.addProperty("badgePosition", badgePosition);
            json.addProperty("badgeOffsetX", badgeOffsetX);
            json.addProperty("badgeOffsetY", badgeOffsetY);

            json.addProperty("showChargeBar", showChargeBar);
            json.addProperty("showTrajectoryPreview", showTrajectoryPreview);
            json.addProperty("showChargePercent", showChargePercent);
            json.addProperty("barStyle", barStyle);
            json.addProperty("barColorIndex", barColorIndex);
            json.addProperty("barAnchor", barAnchor);
            json.addProperty("barVertical", barVertical);
            json.addProperty("barSize", barSize);
            json.addProperty("barOffsetX", barOffsetX);
            json.addProperty("barOffsetY", barOffsetY);

            json.addProperty("enableSounds", enableSounds);
            json.addProperty("soundVolume", soundVolume);
            json.addProperty("enableChargeDing", enableChargeDing);
            json.addProperty("enableThrowWhoosh", enableThrowWhoosh);
            json.addProperty("enableMobVoices", enableMobVoices);

            try (FileWriter writer = new FileWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
        } catch (Exception e) {
            LOG.warn("Failed to save config to {}.", FILE.getPath(), e);
        }
    }

    private static void clampAll() {
        throwMultiplier = clamp(throwMultiplier, 0.1f, 3.0f);
        chargeTimeTicks = Math.max(10, Math.min(60, chargeTimeTicks));
        badgeHealthMode = Math.floorMod(badgeHealthMode, 3);
        badgePosition = Math.floorMod(badgePosition, 4);
        badgeOffsetX = Math.max(-400, Math.min(400, badgeOffsetX));
        badgeOffsetY = Math.max(-400, Math.min(400, badgeOffsetY));
        barStyle = Math.floorMod(barStyle, 5);
        barColorIndex = Math.floorMod(barColorIndex, 8);
        barAnchor = Math.floorMod(barAnchor, 6);
        barSize = clamp(barSize, 0.5f, 2.0f);
        barOffsetX = Math.max(-500, Math.min(500, barOffsetX));
        barOffsetY = Math.max(-500, Math.min(500, barOffsetY));
        soundVolume = clamp(soundVolume, 0.0f, 1.0f);
    }

    private static float clamp(float val, float min, float max) {
        if (Float.isNaN(val)) return min;
        return Math.max(min, Math.min(max, val));
    }

    public record Snapshot(
            float throwMultiplier, int chargeTimeTicks, boolean allowTools, boolean enableThrowing,
            boolean requireSneakToGrab, boolean allowVehiclePlacement, boolean allowCatchMechanic,
            boolean allowSoftBounce, boolean protectCarriedFromAggro, boolean dismountOnDisconnect,
            boolean protectZombieSunburn, boolean babyThrowCelebration,
            boolean showHudBadge, int badgeHealthMode, int badgePosition, int badgeOffsetX, int badgeOffsetY,
            boolean showChargeBar, boolean showTrajectoryPreview, boolean showChargePercent,
            int barStyle, int barColorIndex, int barAnchor, boolean barVertical,
            float barSize, int barOffsetX, int barOffsetY,
            boolean enableSounds, float soundVolume, boolean enableChargeDing,
            boolean enableThrowWhoosh, boolean enableMobVoices
    ) {
        public static Snapshot capture() {
            return new Snapshot(
                    GrabVillagerConfig.throwMultiplier, GrabVillagerConfig.chargeTimeTicks,
                    GrabVillagerConfig.allowTools, GrabVillagerConfig.enableThrowing,
                    GrabVillagerConfig.requireSneakToGrab, GrabVillagerConfig.allowVehiclePlacement,
                    GrabVillagerConfig.allowCatchMechanic, GrabVillagerConfig.allowSoftBounce,
                    GrabVillagerConfig.protectCarriedFromAggro, GrabVillagerConfig.dismountOnDisconnect,
                    GrabVillagerConfig.protectZombieSunburn, GrabVillagerConfig.babyThrowCelebration,
                    GrabVillagerConfig.showHudBadge, GrabVillagerConfig.badgeHealthMode,
                    GrabVillagerConfig.badgePosition, GrabVillagerConfig.badgeOffsetX, GrabVillagerConfig.badgeOffsetY,
                    GrabVillagerConfig.showChargeBar, GrabVillagerConfig.showTrajectoryPreview,
                    GrabVillagerConfig.showChargePercent, GrabVillagerConfig.barStyle,
                    GrabVillagerConfig.barColorIndex, GrabVillagerConfig.barAnchor,
                    GrabVillagerConfig.barVertical, GrabVillagerConfig.barSize,
                    GrabVillagerConfig.barOffsetX, GrabVillagerConfig.barOffsetY,
                    GrabVillagerConfig.enableSounds, GrabVillagerConfig.soundVolume,
                    GrabVillagerConfig.enableChargeDing, GrabVillagerConfig.enableThrowWhoosh,
                    GrabVillagerConfig.enableMobVoices
            );
        }

        public boolean hasChanges() {
            return !this.equals(capture());
        }

        public void restore() {
            if (!GrabVillagerConfig.serverLocked) {
                GrabVillagerConfig.throwMultiplier = this.throwMultiplier;
                GrabVillagerConfig.chargeTimeTicks = this.chargeTimeTicks;
                GrabVillagerConfig.allowTools = this.allowTools;
                GrabVillagerConfig.enableThrowing = this.enableThrowing;
                GrabVillagerConfig.requireSneakToGrab = this.requireSneakToGrab;
                GrabVillagerConfig.allowVehiclePlacement = this.allowVehiclePlacement;
                GrabVillagerConfig.allowCatchMechanic = this.allowCatchMechanic;
                GrabVillagerConfig.allowSoftBounce = this.allowSoftBounce;
                GrabVillagerConfig.protectCarriedFromAggro = this.protectCarriedFromAggro;
                GrabVillagerConfig.dismountOnDisconnect = this.dismountOnDisconnect;
                GrabVillagerConfig.protectZombieSunburn = this.protectZombieSunburn;
                GrabVillagerConfig.babyThrowCelebration = this.babyThrowCelebration;
            }
            GrabVillagerConfig.showHudBadge = this.showHudBadge;
            GrabVillagerConfig.badgeHealthMode = this.badgeHealthMode;
            GrabVillagerConfig.badgePosition = this.badgePosition;
            GrabVillagerConfig.badgeOffsetX = this.badgeOffsetX;
            GrabVillagerConfig.badgeOffsetY = this.badgeOffsetY;
            GrabVillagerConfig.showChargeBar = this.showChargeBar;
            GrabVillagerConfig.showTrajectoryPreview = this.showTrajectoryPreview;
            GrabVillagerConfig.showChargePercent = this.showChargePercent;
            GrabVillagerConfig.barStyle = this.barStyle;
            GrabVillagerConfig.barColorIndex = this.barColorIndex;
            GrabVillagerConfig.barAnchor = this.barAnchor;
            GrabVillagerConfig.barVertical = this.barVertical;
            GrabVillagerConfig.barSize = this.barSize;
            GrabVillagerConfig.barOffsetX = this.barOffsetX;
            GrabVillagerConfig.barOffsetY = this.barOffsetY;
            GrabVillagerConfig.enableSounds = this.enableSounds;
            GrabVillagerConfig.soundVolume = this.soundVolume;
            GrabVillagerConfig.enableChargeDing = this.enableChargeDing;
            GrabVillagerConfig.enableThrowWhoosh = this.enableThrowWhoosh;
            GrabVillagerConfig.enableMobVoices = this.enableMobVoices;
        }
    }
}
