package atom.grabvillager.config;

import atom.grabvillager.GrabVillager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;

public class GrabVillagerConfig {
    // --- Server-synced gameplay rules ---
    public static float throwMultiplier = 1.0f; // 0.1 .. 3.0
    public static boolean allowTools = false;
    public static boolean enableThrowing = true;
    public static boolean requireSneakToGrab = true;
    public static boolean allowVehiclePlacement = true;
    public static boolean allowCatchMechanic = true;
    public static boolean allowSoftBounce = true;
    public static boolean protectCarriedFromAggro = true;
    public static boolean dismountOnDisconnect = true;

    // --- Client HUD & visual options ---
    public static boolean showHudBadge = true;
    public static boolean showTrajectoryPreview = true;
    public static boolean showChargeBar = true;
    public static int barColorIndex = 0; // 0..3
    public static float barSize = 1.0f; // 0.1 .. 1.0
    public static int barOffsetX = 0; // -400 .. 400
    public static int barOffsetY = 0; // -400 .. 400
    public static boolean barVertical = false;

    // --- Audio options ---
    public static boolean enableSounds = true;
    public static float soundVolume = 1.0f; // 0.0 .. 1.0
    public static boolean enableChargeDing = true;
    public static boolean enableThrowWhoosh = true;

    // --- Preserved local gameplay values while connected to a remote server ---
    private static float localThrowMultiplier = 1.0f;
    private static boolean localAllowTools = false;
    private static boolean localEnableThrowing = true;
    private static boolean localRequireSneakToGrab = true;
    private static boolean localAllowVehiclePlacement = true;
    private static boolean localAllowCatchMechanic = true;
    private static boolean localAllowSoftBounce = true;
    private static boolean localProtectCarriedFromAggro = true;
    private static boolean localDismountOnDisconnect = true;
    private static boolean serverLocked = false;

    private static final File FILE = Paths.get("config", "grabvillager.json").toFile();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static boolean isServerLocked() {
        return serverLocked;
    }

    public static void applyServerSync(
            float serverThrowMultiplier,
            boolean serverAllowTools,
            boolean serverEnableThrowing,
            boolean serverRequireSneakToGrab,
            boolean serverAllowVehiclePlacement,
            boolean serverAllowCatchMechanic,
            boolean serverAllowSoftBounce,
            boolean serverProtectCarriedFromAggro,
            boolean serverDismountOnDisconnect
    ) {
        if (!serverLocked) {
            captureLocalGameplay();
        }
        serverLocked = true;
        throwMultiplier = clamp(serverThrowMultiplier, 0.1f, 3.0f);
        allowTools = serverAllowTools;
        enableThrowing = serverEnableThrowing;
        requireSneakToGrab = serverRequireSneakToGrab;
        allowVehiclePlacement = serverAllowVehiclePlacement;
        allowCatchMechanic = serverAllowCatchMechanic;
        allowSoftBounce = serverAllowSoftBounce;
        protectCarriedFromAggro = serverProtectCarriedFromAggro;
        dismountOnDisconnect = serverDismountOnDisconnect;
    }

    public static void resetServerSync() {
        if (!serverLocked) {
            return;
        }
        serverLocked = false;
        throwMultiplier = localThrowMultiplier;
        allowTools = localAllowTools;
        enableThrowing = localEnableThrowing;
        requireSneakToGrab = localRequireSneakToGrab;
        allowVehiclePlacement = localAllowVehiclePlacement;
        allowCatchMechanic = localAllowCatchMechanic;
        allowSoftBounce = localAllowSoftBounce;
        protectCarriedFromAggro = localProtectCarriedFromAggro;
        dismountOnDisconnect = localDismountOnDisconnect;
    }

    private static void captureLocalGameplay() {
        localThrowMultiplier = throwMultiplier;
        localAllowTools = allowTools;
        localEnableThrowing = enableThrowing;
        localRequireSneakToGrab = requireSneakToGrab;
        localAllowVehiclePlacement = allowVehiclePlacement;
        localAllowCatchMechanic = allowCatchMechanic;
        localAllowSoftBounce = allowSoftBounce;
        localProtectCarriedFromAggro = protectCarriedFromAggro;
        localDismountOnDisconnect = dismountOnDisconnect;
    }

    public static void resetDefaults() {
        if (!serverLocked) {
            throwMultiplier = 1.0f;
            allowTools = false;
            enableThrowing = true;
            requireSneakToGrab = true;
            allowVehiclePlacement = true;
            allowCatchMechanic = true;
            allowSoftBounce = true;
            protectCarriedFromAggro = true;
            dismountOnDisconnect = true;
        }

        showHudBadge = true;
        showTrajectoryPreview = true;
        showChargeBar = true;
        barColorIndex = 0;
        barSize = 1.0f;
        barOffsetX = 0;
        barOffsetY = 0;
        barVertical = false;

        enableSounds = true;
        soundVolume = 1.0f;
        enableChargeDing = true;
        enableThrowWhoosh = true;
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
            if (json.has("allowTools")) allowTools = json.get("allowTools").getAsBoolean();
            if (json.has("enableThrowing")) enableThrowing = json.get("enableThrowing").getAsBoolean();
            if (json.has("requireSneakToGrab")) requireSneakToGrab = json.get("requireSneakToGrab").getAsBoolean();
            if (json.has("allowVehiclePlacement")) allowVehiclePlacement = json.get("allowVehiclePlacement").getAsBoolean();
            if (json.has("allowCatchMechanic")) allowCatchMechanic = json.get("allowCatchMechanic").getAsBoolean();
            if (json.has("allowSoftBounce")) allowSoftBounce = json.get("allowSoftBounce").getAsBoolean();
            if (json.has("protectCarriedFromAggro")) protectCarriedFromAggro = json.get("protectCarriedFromAggro").getAsBoolean();
            if (json.has("dismountOnDisconnect")) dismountOnDisconnect = json.get("dismountOnDisconnect").getAsBoolean();

            if (json.has("showHudBadge")) showHudBadge = json.get("showHudBadge").getAsBoolean();
            if (json.has("showTrajectoryPreview")) showTrajectoryPreview = json.get("showTrajectoryPreview").getAsBoolean();
            if (json.has("showChargeBar")) showChargeBar = json.get("showChargeBar").getAsBoolean();
            if (json.has("barColorIndex")) barColorIndex = json.get("barColorIndex").getAsInt();
            if (json.has("barSize")) barSize = json.get("barSize").getAsFloat();
            if (json.has("barOffsetX")) barOffsetX = json.get("barOffsetX").getAsInt();
            if (json.has("barOffsetY")) barOffsetY = json.get("barOffsetY").getAsInt();
            if (json.has("barVertical")) barVertical = json.get("barVertical").getAsBoolean();

            if (json.has("enableSounds")) enableSounds = json.get("enableSounds").getAsBoolean();
            if (json.has("soundVolume")) soundVolume = json.get("soundVolume").getAsFloat();
            if (json.has("enableChargeDing")) enableChargeDing = json.get("enableChargeDing").getAsBoolean();
            if (json.has("enableThrowWhoosh")) enableThrowWhoosh = json.get("enableThrowWhoosh").getAsBoolean();

            clampAll();
            captureLocalGameplay();
        } catch (Exception e) {
            GrabVillager.LOG.warn("Failed to load config from {}, using defaults.", FILE.getPath(), e);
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
            json.addProperty("allowTools", localAllowTools);
            json.addProperty("enableThrowing", localEnableThrowing);
            json.addProperty("requireSneakToGrab", localRequireSneakToGrab);
            json.addProperty("allowVehiclePlacement", localAllowVehiclePlacement);
            json.addProperty("allowCatchMechanic", localAllowCatchMechanic);
            json.addProperty("allowSoftBounce", localAllowSoftBounce);
            json.addProperty("protectCarriedFromAggro", localProtectCarriedFromAggro);
            json.addProperty("dismountOnDisconnect", localDismountOnDisconnect);

            json.addProperty("showHudBadge", showHudBadge);
            json.addProperty("showTrajectoryPreview", showTrajectoryPreview);
            json.addProperty("showChargeBar", showChargeBar);
            json.addProperty("barColorIndex", barColorIndex);
            json.addProperty("barSize", barSize);
            json.addProperty("barOffsetX", barOffsetX);
            json.addProperty("barOffsetY", barOffsetY);
            json.addProperty("barVertical", barVertical);

            json.addProperty("enableSounds", enableSounds);
            json.addProperty("soundVolume", soundVolume);
            json.addProperty("enableChargeDing", enableChargeDing);
            json.addProperty("enableThrowWhoosh", enableThrowWhoosh);

            try (FileWriter writer = new FileWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
        } catch (Exception e) {
            GrabVillager.LOG.warn("Failed to save config to {}.", FILE.getPath(), e);
        }
    }

    private static void clampAll() {
        throwMultiplier = clamp(throwMultiplier, 0.1f, 3.0f);
        barSize = clamp(barSize, 0.1f, 1.0f);
        barOffsetX = Math.max(-400, Math.min(400, barOffsetX));
        barOffsetY = Math.max(-400, Math.min(400, barOffsetY));
        barColorIndex = Math.floorMod(barColorIndex, 4);
        soundVolume = clamp(soundVolume, 0.0f, 1.0f);
    }

    private static float clamp(float val, float min, float max) {
        if (Float.isNaN(val)) return min;
        return Math.max(min, Math.min(max, val));
    }

    public record Snapshot(
            float throwMultiplier,
            boolean allowTools,
            boolean enableThrowing,
            boolean requireSneakToGrab,
            boolean allowVehiclePlacement,
            boolean allowCatchMechanic,
            boolean allowSoftBounce,
            boolean protectCarriedFromAggro,
            boolean dismountOnDisconnect,
            boolean showHudBadge,
            boolean showTrajectoryPreview,
            boolean showChargeBar,
            int barColorIndex,
            float barSize,
            int barOffsetX,
            int barOffsetY,
            boolean barVertical,
            boolean enableSounds,
            float soundVolume,
            boolean enableChargeDing,
            boolean enableThrowWhoosh
    ) {
        public static Snapshot capture() {
            return new Snapshot(
                    GrabVillagerConfig.throwMultiplier,
                    GrabVillagerConfig.allowTools,
                    GrabVillagerConfig.enableThrowing,
                    GrabVillagerConfig.requireSneakToGrab,
                    GrabVillagerConfig.allowVehiclePlacement,
                    GrabVillagerConfig.allowCatchMechanic,
                    GrabVillagerConfig.allowSoftBounce,
                    GrabVillagerConfig.protectCarriedFromAggro,
                    GrabVillagerConfig.dismountOnDisconnect,
                    GrabVillagerConfig.showHudBadge,
                    GrabVillagerConfig.showTrajectoryPreview,
                    GrabVillagerConfig.showChargeBar,
                    GrabVillagerConfig.barColorIndex,
                    GrabVillagerConfig.barSize,
                    GrabVillagerConfig.barOffsetX,
                    GrabVillagerConfig.barOffsetY,
                    GrabVillagerConfig.barVertical,
                    GrabVillagerConfig.enableSounds,
                    GrabVillagerConfig.soundVolume,
                    GrabVillagerConfig.enableChargeDing,
                    GrabVillagerConfig.enableThrowWhoosh
            );
        }

        public void restore() {
            if (!GrabVillagerConfig.serverLocked) {
                GrabVillagerConfig.throwMultiplier = this.throwMultiplier;
                GrabVillagerConfig.allowTools = this.allowTools;
                GrabVillagerConfig.enableThrowing = this.enableThrowing;
                GrabVillagerConfig.requireSneakToGrab = this.requireSneakToGrab;
                GrabVillagerConfig.allowVehiclePlacement = this.allowVehiclePlacement;
                GrabVillagerConfig.allowCatchMechanic = this.allowCatchMechanic;
                GrabVillagerConfig.allowSoftBounce = this.allowSoftBounce;
                GrabVillagerConfig.protectCarriedFromAggro = this.protectCarriedFromAggro;
                GrabVillagerConfig.dismountOnDisconnect = this.dismountOnDisconnect;
            }
            GrabVillagerConfig.showHudBadge = this.showHudBadge;
            GrabVillagerConfig.showTrajectoryPreview = this.showTrajectoryPreview;
            GrabVillagerConfig.showChargeBar = this.showChargeBar;
            GrabVillagerConfig.barColorIndex = this.barColorIndex;
            GrabVillagerConfig.barSize = this.barSize;
            GrabVillagerConfig.barOffsetX = this.barOffsetX;
            GrabVillagerConfig.barOffsetY = this.barOffsetY;
            GrabVillagerConfig.barVertical = this.barVertical;
            GrabVillagerConfig.enableSounds = this.enableSounds;
            GrabVillagerConfig.soundVolume = this.soundVolume;
            GrabVillagerConfig.enableChargeDing = this.enableChargeDing;
            GrabVillagerConfig.enableThrowWhoosh = this.enableThrowWhoosh;
        }
    }
}
