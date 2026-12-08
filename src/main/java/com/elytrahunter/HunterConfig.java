package com.elytrahunter;

import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/** Properties-file config: .minecraft/config/elytrahunter.properties */
public final class HunterConfig {
    public static final int MIN_INTERVAL = 1;
    public static final int MAX_INTERVAL = 40;

    /** Master switch (H key / menu). */
    public static boolean enabled = true;
    /** Customizable hotkeys. */
    public static int menuKey = GLFW.GLFW_KEY_RIGHT_SHIFT;
    public static int toggleKey = GLFW.GLFW_KEY_H;

    /** Ticks between two firework uses (20 ticks = 1 second). */
    public static int fireworkInterval = 2;
    public static double retreatDistance = 8.0;
    public static final double MIN_RETREAT = 0.5;
    public static final double MAX_RETREAT = 30.0;
    public static boolean retreatFireworks = false;
    public static boolean hotbarMode = false;
    public static boolean rgb = false;
    public static boolean showMarker = true;
    public static boolean showPanel = true;
    public static boolean beeMode = false;

    public static boolean smoothRotation = false;
    public static final int MIN_ROT_SPEED = 5;
    public static final int MAX_ROT_SPEED = 180;
    public static int yawSpeed = 54;
    public static int pitchSpeed = 42;
    public static int predictMode = 1;
    public static final int PREDICT_MODES = 3;
    public static final double MIN_PREDICT = 0.5;
    public static final double MAX_PREDICT = 3.0;
    public static double predictMultiplier = 1.9;
    public static int aimPoint = 0;
    public static boolean safeMode = false;
    public static final int MIN_FAR = 10;
    public static final int MAX_FAR = 100;
    public static int farDistance = 50;
    public static int farInterval = 2;

    // ---- Anchor Aura ----
    public static boolean anchorEnabled = false;
    public static int anchorSpeed = 10;
    public static int anchorRange = 5;
    public static boolean anchorDoubleShield = true;
    public static boolean anchorNoShield = false;
    public static boolean anchorRotate = true;

    // ---- Crystal Aura ----
    public static boolean crystalEnabled = false;
    public static int crystalBreakSpeed = 20;
    public static int crystalPlaceSpeed = 20;
    public static int crystalRange = 4;
    public static int crystalMinDamage = 4;
    public static int crystalMaxSelfDamage = 5;
    public static boolean hitCrystal = false;
    public static boolean crystalRotate = true;
    public static boolean crystalObsidian = true;
    /** Crystal Optimizer: removes ping delay by ignoring just-broken crystals client-side immediately. */
    public static boolean crystalOptimizer = true;
    public static boolean crystalPingSync = true;

    // ---- Totem ----
    public static boolean totemEnabled = false;
    public static int totemDelay = 0;
    public static boolean totemOnlyOnPop = true;
    public static boolean invTotemEnabled = false;
    public static int invTotemDelay = 0;
    public static boolean invTotemOnlyOnPop = true;

    // ---- Movement / Combat / Render ----
    public static boolean flightEnabled = false;
    public static int flightSpeed = 5;
    public static boolean flightAntiKick = true;
    public static boolean noclipEnabled = false;
    public static int noclipSpeed = 5;
    public static boolean boatFlyEnabled = false;
    public static int boatSpeed = 8;
    public static int boatVSpeed = 5;
    public static boolean elytraFlyEnabled = false;
    public static int elytraFlySpeed = 10;
    public static boolean speedEnabled = false;
    public static int speedMult = 20;
    public static boolean autoSprintEnabled = false;
    public static boolean spiderEnabled = false;
    public static int spiderSpeed = 5;
    public static boolean jesusEnabled = false;
    public static boolean scaffoldEnabled = false;
    public static boolean scaffoldRotate = false;
    public static boolean killAuraEnabled = false;
    public static int killAuraSpeed = 12;
    public static int killAuraRange = 3;
    public static boolean killAuraCooldown = true;
    public static boolean killAuraRotate = true;
    public static boolean espEnabled = false;
    public static boolean espBox = true;
    public static boolean espTracers = true;
    public static boolean espNames = true;
    public static int espRange = 120;
    public static boolean fullbrightEnabled = false;
    public static boolean hitParticlesEnabled = true;
    public static int hitParticleCount = 8;

    // ---- 15 New Anarchy Modules ----
    public static boolean surroundEnabled = false;
    public static boolean surroundOnlyGround = true;
    public static boolean surroundRotate = true;

    public static boolean autoMineEnabled = false;
    public static int autoMineRange = 5;
    public static boolean autoMineRotate = true;

    public static boolean autoArmorEnabled = false;
    public static int autoArmorDelay = 2;

    public static boolean criticalsEnabled = false;

    public static boolean triggerBotEnabled = false;
    public static int triggerBotRange = 4;
    public static boolean triggerBotCooldown = true;

    public static boolean autoGappleEnabled = false;
    public static int autoGappleHealth = 12;

    public static boolean autoXpEnabled = false;
    public static int autoXpSpeed = 10;

    public static boolean velocityEnabled = false;
    public static int velocityHorizontal = 0;
    public static int velocityVertical = 0;

    public static boolean stepEnabled = false;
    public static int stepHeight = 2;

    public static boolean noFallEnabled = false;
    public static boolean safeWalkEnabled = false;

    public static boolean antiAfkEnabled = false;
    public static int antiAfkInterval = 20;

    public static boolean autoRespawnEnabled = false;

    public static boolean holeEspEnabled = false;
    public static int holeEspRange = 12;

    public static boolean storageEspEnabled = false;
    public static int storageEspRange = 64;

    // ---- Base Finding Modules ----
    public static boolean stashFinderEnabled = false;
    public static int stashMinCount = 5;
    public static int stashRange = 64;

    public static boolean newChunksEnabled = false;
    public static int newChunksRange = 64;

    public static boolean spawnerEspEnabled = false;
    public static int spawnerEspRange = 64;

    public static boolean portalEspEnabled = false;
    public static int portalEspRange = 64;

    public static boolean baseRadarEnabled = false;
    public static int baseRadarRange = 120;

    public static boolean susChunkEnabled = false;
    public static int susChunkRange = 64;
    public static int susChunkMinBlocks = 4;

    public static boolean chunkScannerEnabled = false;
    public static int chunkScannerRange = 48;
    public static int chunkScannerMode = 0;

    public static boolean freecamEnabled = false;
    public static int freecamSpeed = 8;

    /** Theme: default neon magenta/pink like the 67 GUI screenshot. */
    public static int themeHue = 328;
    public static int themeSat = 78;
    public static int panelAlpha = 88;
    public static int uiScale = 100;

    /** ClickGUI panel positions (-1 = default). */
    public static final int[] panelX = {-1, -1, -1, -1, -1, -1};
    public static final int[] panelY = {-1, -1, -1, -1, -1, -1};

    /** Loaded module keybinds (module name -> GLFW keycode). */
    public static final Map<String, Integer> moduleBinds = new HashMap<>();

    private HunterConfig() {}

    private static boolean bool(Properties p, String key, boolean def) {
        return Boolean.parseBoolean(p.getProperty(key, Boolean.toString(def)));
    }

    private static int num(Properties p, String key, int def, int min, int max) {
        return clampInt(p.getProperty(key, Integer.toString(def)), def, min, max);
    }

    private static int clampInt(String raw, int fallback, int min, int max) {
        int v;
        try {
            v = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            v = fallback;
        }
        return Math.max(min, Math.min(max, v));
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("elytrahunter.properties");
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(f)) {
            p.load(r);
        } catch (IOException e) {
            return;
        }
        enabled = bool(p, "enabled", true);
        menuKey = num(p, "menuKey", GLFW.GLFW_KEY_RIGHT_SHIFT, -1, 512);
        toggleKey = num(p, "toggleKey", GLFW.GLFW_KEY_H, -1, 512);
        showMarker = bool(p, "showMarker", true);
        showPanel = bool(p, "showPanel", true);
        retreatFireworks = bool(p, "retreatFireworks", false);
        hotbarMode = bool(p, "hotbarMode", false);
        rgb = bool(p, "rgb", false);
        beeMode = bool(p, "beeMode", false);
        smoothRotation = bool(p, "smoothRotation", false);
        safeMode = bool(p, "safeMode", false);
        yawSpeed = num(p, "yawSpeed", 54, MIN_ROT_SPEED, MAX_ROT_SPEED);
        pitchSpeed = num(p, "pitchSpeed", 42, MIN_ROT_SPEED, MAX_ROT_SPEED);
        predictMode = num(p, "predictMode", 1, 0, PREDICT_MODES - 1);
        aimPoint = num(p, "aimPoint", 0, 0, 1);
        farDistance = num(p, "farDistance", 50, MIN_FAR, MAX_FAR);
        farInterval = num(p, "farInterval", 2, MIN_INTERVAL, MAX_INTERVAL);

        anchorEnabled = bool(p, "anchorEnabled", false);
        anchorSpeed = num(p, "anchorSpeed", 10, 1, 20);
        anchorRange = num(p, "anchorRange", 5, 2, 8);
        anchorDoubleShield = bool(p, "anchorDoubleShield", true);
        anchorNoShield = bool(p, "anchorNoShield", false);
        anchorRotate = bool(p, "anchorRotate", true);

        crystalEnabled = bool(p, "crystalEnabled", false);
        crystalBreakSpeed = num(p, "crystalBreakSpeed", 20, 1, 20);
        crystalPlaceSpeed = num(p, "crystalPlaceSpeed", 20, 1, 20);
        crystalRange = num(p, "crystalRange", 4, 2, 5);
        crystalMinDamage = num(p, "crystalMinDamage", 4, 1, 30);
        crystalMaxSelfDamage = num(p, "crystalMaxSelfDamage", 5, 0, 20);
        hitCrystal = bool(p, "hitCrystal", false);
        crystalRotate = bool(p, "crystalRotate", true);
        crystalObsidian = bool(p, "crystalObsidian", true);
        crystalOptimizer = bool(p, "crystalOptimizer", true);
        crystalPingSync = bool(p, "crystalPingSync", true);

        themeHue = num(p, "themeHue", 328, 0, 360);
        themeSat = num(p, "themeSat", 78, 0, 100);
        panelAlpha = num(p, "panelAlpha", 88, 30, 100);
        uiScale = num(p, "uiScale", 100, 60, 160);

        totemEnabled = bool(p, "totemEnabled", false);
        totemDelay = num(p, "totemDelay", 0, 0, 10);
        totemOnlyOnPop = bool(p, "totemOnlyOnPop", true);
        invTotemEnabled = bool(p, "invTotemEnabled", false);
        invTotemDelay = num(p, "invTotemDelay", 0, 0, 10);
        invTotemOnlyOnPop = bool(p, "invTotemOnlyOnPop", true);

        flightEnabled = bool(p, "flightEnabled", false);
        flightSpeed = num(p, "flightSpeed", 5, 1, 20);
        flightAntiKick = bool(p, "flightAntiKick", true);
        noclipEnabled = bool(p, "noclipEnabled", false);
        noclipSpeed = num(p, "noclipSpeed", 5, 1, 20);
        boatFlyEnabled = bool(p, "boatFlyEnabled", false);
        boatSpeed = num(p, "boatSpeed", 8, 1, 30);
        boatVSpeed = num(p, "boatVSpeed", 5, 1, 20);
        elytraFlyEnabled = bool(p, "elytraFlyEnabled", false);
        elytraFlySpeed = num(p, "elytraFlySpeed", 10, 1, 40);
        speedEnabled = bool(p, "speedEnabled", false);
        speedMult = num(p, "speedMult", 20, 10, 60);
        autoSprintEnabled = bool(p, "autoSprintEnabled", false);
        spiderEnabled = bool(p, "spiderEnabled", false);
        spiderSpeed = num(p, "spiderSpeed", 5, 1, 10);
        jesusEnabled = bool(p, "jesusEnabled", false);
        scaffoldEnabled = bool(p, "scaffoldEnabled", false);
        scaffoldRotate = bool(p, "scaffoldRotate", false);
        killAuraEnabled = bool(p, "killAuraEnabled", false);
        killAuraSpeed = num(p, "killAuraSpeed", 12, 1, 20);
        killAuraRange = num(p, "killAuraRange", 3, 2, 6);
        killAuraCooldown = bool(p, "killAuraCooldown", true);
        killAuraRotate = bool(p, "killAuraRotate", true);
        espEnabled = bool(p, "espEnabled", false);
        espBox = bool(p, "espBox", true);
        espTracers = bool(p, "espTracers", true);
        espNames = bool(p, "espNames", true);
        espRange = num(p, "espRange", 120, 20, 200);
        fullbrightEnabled = bool(p, "fullbrightEnabled", false);
        hitParticlesEnabled = bool(p, "hitParticlesEnabled", true);
        hitParticleCount = num(p, "hitParticleCount", 8, 2, 24);

        surroundEnabled = bool(p, "surroundEnabled", false);
        surroundOnlyGround = bool(p, "surroundOnlyGround", true);
        surroundRotate = bool(p, "surroundRotate", true);
        autoMineEnabled = bool(p, "autoMineEnabled", false);
        autoMineRange = num(p, "autoMineRange", 5, 2, 6);
        autoMineRotate = bool(p, "autoMineRotate", true);
        autoArmorEnabled = bool(p, "autoArmorEnabled", false);
        autoArmorDelay = num(p, "autoArmorDelay", 2, 0, 10);
        criticalsEnabled = bool(p, "criticalsEnabled", false);
        triggerBotEnabled = bool(p, "triggerBotEnabled", false);
        triggerBotRange = num(p, "triggerBotRange", 4, 2, 6);
        triggerBotCooldown = bool(p, "triggerBotCooldown", true);
        autoGappleEnabled = bool(p, "autoGappleEnabled", false);
        autoGappleHealth = num(p, "autoGappleHealth", 12, 2, 20);
        autoXpEnabled = bool(p, "autoXpEnabled", false);
        autoXpSpeed = num(p, "autoXpSpeed", 10, 1, 20);
        velocityEnabled = bool(p, "velocityEnabled", false);
        velocityHorizontal = num(p, "velocityHorizontal", 0, 0, 100);
        velocityVertical = num(p, "velocityVertical", 0, 0, 100);
        stepEnabled = bool(p, "stepEnabled", false);
        stepHeight = num(p, "stepHeight", 2, 1, 3);
        noFallEnabled = bool(p, "noFallEnabled", false);
        safeWalkEnabled = bool(p, "safeWalkEnabled", false);
        antiAfkEnabled = bool(p, "antiAfkEnabled", false);
        antiAfkInterval = num(p, "antiAfkInterval", 20, 5, 60);
        autoRespawnEnabled = bool(p, "autoRespawnEnabled", false);
        holeEspEnabled = bool(p, "holeEspEnabled", false);
        holeEspRange = num(p, "holeEspRange", 12, 4, 24);
        storageEspEnabled = bool(p, "storageEspEnabled", false);
        storageEspRange = num(p, "storageEspRange", 64, 16, 128);
        stashFinderEnabled = bool(p, "stashFinderEnabled", false);
        stashMinCount = num(p, "stashMinCount", 5, 2, 30);
        stashRange = num(p, "stashRange", 64, 24, 96);
        newChunksEnabled = bool(p, "newChunksEnabled", false);
        newChunksRange = num(p, "newChunksRange", 64, 24, 96);
        spawnerEspEnabled = bool(p, "spawnerEspEnabled", false);
        spawnerEspRange = num(p, "spawnerEspRange", 64, 16, 96);
        portalEspEnabled = bool(p, "portalEspEnabled", false);
        portalEspRange = num(p, "portalEspRange", 64, 16, 96);
        baseRadarEnabled = bool(p, "baseRadarEnabled", false);
        baseRadarRange = num(p, "baseRadarRange", 120, 32, 160);
        susChunkEnabled = bool(p, "susChunkEnabled", false);
        susChunkRange = num(p, "susChunkRange", 64, 24, 96);
        susChunkMinBlocks = num(p, "susChunkMinBlocks", 4, 2, 20);
        chunkScannerEnabled = bool(p, "chunkScannerEnabled", false);
        chunkScannerRange = num(p, "chunkScannerRange", 48, 16, 96);
        chunkScannerMode = num(p, "chunkScannerMode", 0, 0, 2);
        freecamEnabled = bool(p, "freecamEnabled", false);
        freecamSpeed = num(p, "freecamSpeed", 8, 1, 25);

        for (int i = 0; i < panelX.length; i++) {
            panelX[i] = num(p, "guiX" + i, -1, -1, 5000);
            panelY[i] = num(p, "guiY" + i, -1, -1, 5000);
        }

        moduleBinds.clear();
        for (String key : p.stringPropertyNames()) {
            if (key.startsWith("bind.")) {
                String modName = key.substring(5);
                moduleBinds.put(modName, clampInt(p.getProperty(key, "-1"), -1, -1, 512));
            }
        }
        applyBindsToModules();

        try {
            predictMultiplier = Double.parseDouble(p.getProperty("predictMultiplier", "1.9").trim());
        } catch (NumberFormatException e) {
            predictMultiplier = 1.9;
        }
        predictMultiplier = Math.max(MIN_PREDICT, Math.min(MAX_PREDICT, predictMultiplier));
        try {
            retreatDistance = Double.parseDouble(p.getProperty("retreatDistance", "8").trim());
        } catch (NumberFormatException e) {
            retreatDistance = 8.0;
        }
        retreatDistance = Math.max(MIN_RETREAT, Math.min(MAX_RETREAT, retreatDistance));
        try {
            fireworkInterval = Integer.parseInt(p.getProperty("fireworkInterval", "2").trim());
        } catch (NumberFormatException e) {
            fireworkInterval = 2;
        }
        fireworkInterval = Math.max(MIN_INTERVAL, Math.min(MAX_INTERVAL, fireworkInterval));
    }

    static void applyBindsToModules() {
        for (Modules.Module m : Modules.ALL) {
            Integer b = moduleBinds.get(m.name);
            if (b != null) m.keybind = b;
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled));
        p.setProperty("menuKey", Integer.toString(menuKey));
        p.setProperty("toggleKey", Integer.toString(toggleKey));
        p.setProperty("fireworkInterval", Integer.toString(fireworkInterval));
        p.setProperty("showMarker", Boolean.toString(showMarker));
        p.setProperty("showPanel", Boolean.toString(showPanel));
        p.setProperty("retreatDistance", Double.toString(retreatDistance));
        p.setProperty("retreatFireworks", Boolean.toString(retreatFireworks));
        p.setProperty("hotbarMode", Boolean.toString(hotbarMode));
        p.setProperty("rgb", Boolean.toString(rgb));
        p.setProperty("beeMode", Boolean.toString(beeMode));
        p.setProperty("smoothRotation", Boolean.toString(smoothRotation));
        p.setProperty("safeMode", Boolean.toString(safeMode));
        p.setProperty("yawSpeed", Integer.toString(yawSpeed));
        p.setProperty("pitchSpeed", Integer.toString(pitchSpeed));
        p.setProperty("predictMode", Integer.toString(predictMode));
        p.setProperty("predictMultiplier", Double.toString(predictMultiplier));
        p.setProperty("aimPoint", Integer.toString(aimPoint));
        p.setProperty("farDistance", Integer.toString(farDistance));
        p.setProperty("farInterval", Integer.toString(farInterval));

        p.setProperty("anchorEnabled", Boolean.toString(anchorEnabled));
        p.setProperty("anchorSpeed", Integer.toString(anchorSpeed));
        p.setProperty("anchorRange", Integer.toString(anchorRange));
        p.setProperty("anchorDoubleShield", Boolean.toString(anchorDoubleShield));
        p.setProperty("anchorNoShield", Boolean.toString(anchorNoShield));
        p.setProperty("anchorRotate", Boolean.toString(anchorRotate));

        p.setProperty("crystalEnabled", Boolean.toString(crystalEnabled));
        p.setProperty("crystalBreakSpeed", Integer.toString(crystalBreakSpeed));
        p.setProperty("crystalPlaceSpeed", Integer.toString(crystalPlaceSpeed));
        p.setProperty("crystalRange", Integer.toString(crystalRange));
        p.setProperty("crystalMinDamage", Integer.toString(crystalMinDamage));
        p.setProperty("crystalMaxSelfDamage", Integer.toString(crystalMaxSelfDamage));
        p.setProperty("hitCrystal", Boolean.toString(hitCrystal));
        p.setProperty("crystalRotate", Boolean.toString(crystalRotate));
        p.setProperty("crystalObsidian", Boolean.toString(crystalObsidian));
        p.setProperty("crystalOptimizer", Boolean.toString(crystalOptimizer));
        p.setProperty("crystalPingSync", Boolean.toString(crystalPingSync));

        p.setProperty("themeHue", Integer.toString(themeHue));
        p.setProperty("themeSat", Integer.toString(themeSat));
        p.setProperty("panelAlpha", Integer.toString(panelAlpha));
        p.setProperty("uiScale", Integer.toString(uiScale));

        p.setProperty("totemEnabled", Boolean.toString(totemEnabled));
        p.setProperty("totemDelay", Integer.toString(totemDelay));
        p.setProperty("totemOnlyOnPop", Boolean.toString(totemOnlyOnPop));
        p.setProperty("invTotemEnabled", Boolean.toString(invTotemEnabled));
        p.setProperty("invTotemDelay", Integer.toString(invTotemDelay));
        p.setProperty("invTotemOnlyOnPop", Boolean.toString(invTotemOnlyOnPop));

        p.setProperty("flightEnabled", Boolean.toString(flightEnabled));
        p.setProperty("flightSpeed", Integer.toString(flightSpeed));
        p.setProperty("flightAntiKick", Boolean.toString(flightAntiKick));
        p.setProperty("noclipEnabled", Boolean.toString(noclipEnabled));
        p.setProperty("noclipSpeed", Integer.toString(noclipSpeed));
        p.setProperty("boatFlyEnabled", Boolean.toString(boatFlyEnabled));
        p.setProperty("boatSpeed", Integer.toString(boatSpeed));
        p.setProperty("boatVSpeed", Integer.toString(boatVSpeed));
        p.setProperty("elytraFlyEnabled", Boolean.toString(elytraFlyEnabled));
        p.setProperty("elytraFlySpeed", Integer.toString(elytraFlySpeed));
        p.setProperty("speedEnabled", Boolean.toString(speedEnabled));
        p.setProperty("speedMult", Integer.toString(speedMult));
        p.setProperty("autoSprintEnabled", Boolean.toString(autoSprintEnabled));
        p.setProperty("spiderEnabled", Boolean.toString(spiderEnabled));
        p.setProperty("spiderSpeed", Integer.toString(spiderSpeed));
        p.setProperty("jesusEnabled", Boolean.toString(jesusEnabled));
        p.setProperty("scaffoldEnabled", Boolean.toString(scaffoldEnabled));
        p.setProperty("scaffoldRotate", Boolean.toString(scaffoldRotate));
        p.setProperty("killAuraEnabled", Boolean.toString(killAuraEnabled));
        p.setProperty("killAuraSpeed", Integer.toString(killAuraSpeed));
        p.setProperty("killAuraRange", Integer.toString(killAuraRange));
        p.setProperty("killAuraCooldown", Boolean.toString(killAuraCooldown));
        p.setProperty("killAuraRotate", Boolean.toString(killAuraRotate));
        p.setProperty("espEnabled", Boolean.toString(espEnabled));
        p.setProperty("espBox", Boolean.toString(espBox));
        p.setProperty("espTracers", Boolean.toString(espTracers));
        p.setProperty("espNames", Boolean.toString(espNames));
        p.setProperty("espRange", Integer.toString(espRange));
        p.setProperty("fullbrightEnabled", Boolean.toString(fullbrightEnabled));
        p.setProperty("hitParticlesEnabled", Boolean.toString(hitParticlesEnabled));
        p.setProperty("hitParticleCount", Integer.toString(hitParticleCount));

        p.setProperty("surroundEnabled", Boolean.toString(surroundEnabled));
        p.setProperty("surroundOnlyGround", Boolean.toString(surroundOnlyGround));
        p.setProperty("surroundRotate", Boolean.toString(surroundRotate));
        p.setProperty("autoMineEnabled", Boolean.toString(autoMineEnabled));
        p.setProperty("autoMineRange", Integer.toString(autoMineRange));
        p.setProperty("autoMineRotate", Boolean.toString(autoMineRotate));
        p.setProperty("autoArmorEnabled", Boolean.toString(autoArmorEnabled));
        p.setProperty("autoArmorDelay", Integer.toString(autoArmorDelay));
        p.setProperty("criticalsEnabled", Boolean.toString(criticalsEnabled));
        p.setProperty("triggerBotEnabled", Boolean.toString(triggerBotEnabled));
        p.setProperty("triggerBotRange", Integer.toString(triggerBotRange));
        p.setProperty("triggerBotCooldown", Boolean.toString(triggerBotCooldown));
        p.setProperty("autoGappleEnabled", Boolean.toString(autoGappleEnabled));
        p.setProperty("autoGappleHealth", Integer.toString(autoGappleHealth));
        p.setProperty("autoXpEnabled", Boolean.toString(autoXpEnabled));
        p.setProperty("autoXpSpeed", Integer.toString(autoXpSpeed));
        p.setProperty("velocityEnabled", Boolean.toString(velocityEnabled));
        p.setProperty("velocityHorizontal", Integer.toString(velocityHorizontal));
        p.setProperty("velocityVertical", Integer.toString(velocityVertical));
        p.setProperty("stepEnabled", Boolean.toString(stepEnabled));
        p.setProperty("stepHeight", Integer.toString(stepHeight));
        p.setProperty("noFallEnabled", Boolean.toString(noFallEnabled));
        p.setProperty("safeWalkEnabled", Boolean.toString(safeWalkEnabled));
        p.setProperty("antiAfkEnabled", Boolean.toString(antiAfkEnabled));
        p.setProperty("antiAfkInterval", Integer.toString(antiAfkInterval));
        p.setProperty("autoRespawnEnabled", Boolean.toString(autoRespawnEnabled));
        p.setProperty("holeEspEnabled", Boolean.toString(holeEspEnabled));
        p.setProperty("holeEspRange", Integer.toString(holeEspRange));
        p.setProperty("storageEspEnabled", Boolean.toString(storageEspEnabled));
        p.setProperty("storageEspRange", Integer.toString(storageEspRange));
        p.setProperty("stashFinderEnabled", Boolean.toString(stashFinderEnabled));
        p.setProperty("stashMinCount", Integer.toString(stashMinCount));
        p.setProperty("stashRange", Integer.toString(stashRange));
        p.setProperty("newChunksEnabled", Boolean.toString(newChunksEnabled));
        p.setProperty("newChunksRange", Integer.toString(newChunksRange));
        p.setProperty("spawnerEspEnabled", Boolean.toString(spawnerEspEnabled));
        p.setProperty("spawnerEspRange", Integer.toString(spawnerEspRange));
        p.setProperty("portalEspEnabled", Boolean.toString(portalEspEnabled));
        p.setProperty("portalEspRange", Integer.toString(portalEspRange));
        p.setProperty("baseRadarEnabled", Boolean.toString(baseRadarEnabled));
        p.setProperty("baseRadarRange", Integer.toString(baseRadarRange));
        p.setProperty("susChunkEnabled", Boolean.toString(susChunkEnabled));
        p.setProperty("susChunkRange", Integer.toString(susChunkRange));
        p.setProperty("susChunkMinBlocks", Integer.toString(susChunkMinBlocks));
        p.setProperty("chunkScannerEnabled", Boolean.toString(chunkScannerEnabled));
        p.setProperty("chunkScannerRange", Integer.toString(chunkScannerRange));
        p.setProperty("chunkScannerMode", Integer.toString(chunkScannerMode));
        p.setProperty("freecamEnabled", Boolean.toString(freecamEnabled));
        p.setProperty("freecamSpeed", Integer.toString(freecamSpeed));

        for (int i = 0; i < panelX.length; i++) {
            p.setProperty("guiX" + i, Integer.toString(panelX[i]));
            p.setProperty("guiY" + i, Integer.toString(panelY[i]));
        }

        for (Modules.Module m : Modules.ALL) {
            if (m.keybind >= 0) {
                p.setProperty("bind." + m.name, Integer.toString(m.keybind));
                moduleBinds.put(m.name, m.keybind);
            }
        }

        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Zenox Client");
        } catch (IOException ignored) {
        }
    }

    public static void resetDefaults() {
        menuKey = GLFW.GLFW_KEY_RIGHT_SHIFT;
        toggleKey = GLFW.GLFW_KEY_H;
        themeHue = 328;
        themeSat = 78;
        panelAlpha = 88;
        uiScale = 100;
        rgb = false;
        crystalOptimizer = true;
        crystalPingSync = true;
        anchorNoShield = false;
        for (Modules.Module m : Modules.ALL) m.keybind = -1;
        moduleBinds.clear();
        save();
    }
}
