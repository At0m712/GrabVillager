package atom.grabvillager.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.file.Paths;

public class GrabVillagerConfig {
    public static float throwMultiplier = 1.0f; // Max 3.0
    public static boolean allowTools = false;
    public static int barColorIndex = 0;
    public static float barSize = 1.0f; // Max 1.0
    public static int barOffsetX = 0;
    public static int barOffsetY = 0;
    public static boolean barVertical = false;

    // Preserves local values while overridden by a remote server
    private static float localThrowMultiplier = 1.0f;
    private static boolean localAllowTools = false;
    private static boolean serverLocked = false;

    private static final File FILE = Paths.get("config", "grabvillager.json").toFile();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static boolean isServerLocked() {
        return serverLocked;
    }

    public static void applyServerSync(boolean serverAllowTools, float serverThrowMultiplier) {
        if (!serverLocked) {
            localAllowTools = allowTools;
            localThrowMultiplier = throwMultiplier;
        }
        serverLocked = true;
        allowTools = serverAllowTools;
        throwMultiplier = Math.max(0.1f, Math.min(3.0f, serverThrowMultiplier));
    }

    public static void resetServerSync() {
        if (serverLocked) {
            serverLocked = false;
            allowTools = localAllowTools;
            throwMultiplier = localThrowMultiplier;
        }
    }

    public static void load() {
        if (!FILE.exists()) {
            return;
        }

        try (FileReader reader = new FileReader(FILE)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            if (json == null) return;

            if (json.has("throwMultiplier")) throwMultiplier = json.get("throwMultiplier").getAsFloat();
            if (json.has("allowTools")) allowTools = json.get("allowTools").getAsBoolean();
            if (json.has("barColorIndex")) barColorIndex = json.get("barColorIndex").getAsInt();
            if (json.has("barSize")) barSize = json.get("barSize").getAsFloat();
            if (json.has("barOffsetX")) barOffsetX = json.get("barOffsetX").getAsInt();
            if (json.has("barOffsetY")) barOffsetY = json.get("barOffsetY").getAsInt();
            if (json.has("barVertical")) barVertical = json.get("barVertical").getAsBoolean();

            throwMultiplier = Math.max(0.1f, Math.min(3.0f, throwMultiplier));
            barSize = Math.max(0.1f, Math.min(1.0f, barSize));
            barColorIndex = Math.floorMod(barColorIndex, 4);

            localThrowMultiplier = throwMultiplier;
            localAllowTools = allowTools;
        } catch (Exception ignored) {}
    }

    public static void save() {
        try {
            throwMultiplier = Math.max(0.1f, Math.min(3.0f, throwMultiplier));
            barSize = Math.max(0.1f, Math.min(1.0f, barSize));
            barColorIndex = Math.floorMod(barColorIndex, 4);

            if (!serverLocked) {
                localThrowMultiplier = throwMultiplier;
                localAllowTools = allowTools;
            }

            FILE.getParentFile().mkdirs();
            JsonObject json = new JsonObject();
            json.addProperty("throwMultiplier", localThrowMultiplier);
            json.addProperty("allowTools", localAllowTools);
            json.addProperty("barColorIndex", barColorIndex);
            json.addProperty("barSize", barSize);
            json.addProperty("barOffsetX", barOffsetX);
            json.addProperty("barOffsetY", barOffsetY);
            json.addProperty("barVertical", barVertical);

            try (FileWriter writer = new FileWriter(FILE)) {
                GSON.toJson(json, writer);
            }
        } catch (Exception ignored) {}
    }
}