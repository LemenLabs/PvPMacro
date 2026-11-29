package com.pvpmacro;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Saved to config/pvpmacro.json. Edit and restart (or rejoin) to apply. */
public class Config {
    public boolean restoreSlot = true;
    public int bowMinChargeTicks = 5;
    public int stunSlamGapTicks = 0;
    public boolean expoUseLava = false;
    public int expoAheadBlocks = 1;
    public boolean lungeSwapPrefersWindCharge = true;
    public boolean elytraGuard = true;
    public double lowElytraFraction = 0.10;
    public int elytraGuardTick = 17;

    public int attributeSettleTicks = 1;
    public int lungeClickWaitTicks = 0;
    public boolean explicitSlotPackets = true;
    public boolean attributeSwapCompat = true;

    public boolean logSteps = true;
    public int expoGapTicks = 1;
    public int pearlCatchDelayTicks = 6;

    public String elytraMaceMode = "packet";

    public int configVersion = 0;
    public String pearlCatchMode = "aim";
    public int pearlFindTicks = 6;
    public boolean progressInChat = false;
    public boolean showProgress = false;
    public int chainQueueSize = 2;
    public int aimSyncTicks = 2;
    public boolean autoTotemReplaceOffhand = false;
    public int autoTotemDelayTicks = 2;

    public int lungeSwitchWaitTicks = 3;
    public boolean flightMaceMacros = true;

    public boolean autoTotemEnabled = false;
    public boolean restockEnabled = false;
    public int restockBelowPercent = 50;
    public boolean restockHotbar = true;
    public boolean restockOffhand = true;
    public int restockDelayTicks = 6;
    public int restockCheckTicks = 10;
    public java.util.List<String> restockIgnore = new java.util.ArrayList<>();
    public java.util.Map<String, Boolean> macroEnabled = new java.util.HashMap<>();

    public int lungeHoldMaxTicks = 100;

    // ---- Bow Boost configuration ----
    public String bowBoostMode = "auto";
    public int bowBoostDrawTicks = 4;
    public int bowBoostChargeTicks = 5;
    public double bowBoostPitch = -78.0;
    public boolean bowBoostRestoreLook = true;
    public int bowBoostSprintHoldTicks = 20;

    public boolean isMacroEnabled(String id) { return macroEnabled == null || macroEnabled.getOrDefault(id, true); }

    static final int CURRENT_VERSION = 111;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    public static Config get() {
        if (instance == null) load();
        return instance;
    }

    private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("pvpmacro.json"); }

    public static void load() {
        Path p = path();
        instance = null;
        if (Files.exists(p)) {
            try {
                instance = GSON.fromJson(Files.readString(p), Config.class);
            } catch (Exception e) {
                org.slf4j.LoggerFactory.getLogger("PvpMacro").warn("config/pvpmacro.json could not be read ({}), keeping a copy as pvpmacro.json.bad and using defaults", e.toString());
                try { Files.copy(p, p.resolveSibling("pvpmacro.json.bad"), java.nio.file.StandardCopyOption.REPLACE_EXISTING); } catch (Exception ignored) {}
            }
        }
        if (instance == null) instance = new Config();
        if (instance.configVersion < 105) instance.pearlCatchDelayTicks = 6;
        if (instance.configVersion < 109) {
            instance.showProgress = false;
            instance.progressInChat = false;
        }
        instance.configVersion = CURRENT_VERSION;
        instance.restockBelowPercent = Math.max(5, Math.min(95, instance.restockBelowPercent));
        instance.restockDelayTicks = Math.max(1, instance.restockDelayTicks);
        instance.restockCheckTicks = Math.max(2, instance.restockCheckTicks);
        if (instance.restockIgnore == null) instance.restockIgnore = new java.util.ArrayList<>();
        if (instance.macroEnabled == null) instance.macroEnabled = new java.util.HashMap<>();
        instance.macroEnabled.remove("bow_boost");
        if (instance.pearlCatchMode == null || !instance.pearlCatchMode.equalsIgnoreCase("straight")) instance.pearlCatchMode = "aim";
        instance.pearlFindTicks = Math.max(1, instance.pearlFindTicks);
        instance.chainQueueSize = Math.max(0, instance.chainQueueSize);
        instance.aimSyncTicks = Math.max(1, instance.aimSyncTicks);
        instance.autoTotemDelayTicks = Math.max(0, instance.autoTotemDelayTicks);
        instance.lungeSwitchWaitTicks = Math.max(0, instance.lungeSwitchWaitTicks);
        instance.lungeClickWaitTicks = Math.max(0, instance.lungeClickWaitTicks);
        instance.lungeHoldMaxTicks = Math.max(1, Math.min(Steps.HOLD_HARD_CAP_TICKS, instance.lungeHoldMaxTicks == 0 ? 100 : instance.lungeHoldMaxTicks));
        instance.attributeSettleTicks = Math.max(0, instance.attributeSettleTicks);
        instance.expoGapTicks = Math.max(0, instance.expoGapTicks);
        instance.pearlCatchDelayTicks = Math.max(0, instance.pearlCatchDelayTicks);
        if (instance.elytraMaceMode == null || !instance.elytraMaceMode.equalsIgnoreCase("chestplate")) instance.elytraMaceMode = "packet";
        instance.bowBoostDrawTicks = Math.max(3, Math.min(20, instance.bowBoostDrawTicks));
        instance.bowBoostSprintHoldTicks = Math.max(0, instance.bowBoostSprintHoldTicks);
        instance.bowBoostChargeTicks = Math.max(1, instance.bowBoostChargeTicks);
        if (instance.bowBoostMode == null || !instance.bowBoostMode.equalsIgnoreCase("manual")) instance.bowBoostMode = "auto";
        instance.bowBoostPitch = Math.max(-90.0, Math.min(90.0, instance.bowBoostPitch));
        save();
    }

    public static void save() {
        try {
            Path p = path();
            Path tmp = p.resolveSibling("pvpmacro.json.tmp");
            Files.writeString(tmp, GSON.toJson(get()));
            try {
                Files.move(tmp, p, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, p, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {}
    }

    public static void resetToDefaults() {
        Config fresh = new Config();
        fresh.configVersion = CURRENT_VERSION;
        instance = fresh;
        save();
    }
}
