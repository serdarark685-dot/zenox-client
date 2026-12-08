package com.elytrahunter;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Module list shown in the NanoVG ClickGUI and in the side tab. */
final class Modules {

    static final String[] CATEGORIES = {"COMBAT", "HAREKET", "ELYTRA", "G\u00d6RSEL", "ANAR\u015e\u0130", "BASE"};

    static abstract class Setting {
        final String name;

        Setting(String name) {
            this.name = name;
        }
    }

    static final class Switch extends Setting {
        final BooleanSupplier get;
        final Runnable flip;

        Switch(String name, BooleanSupplier get, Runnable flip) {
            super(name);
            this.get = get;
            this.flip = flip;
        }
    }

    static final class Cycle extends Setting {
        final Supplier<String> text;
        final Runnable next;

        Cycle(String name, Supplier<String> text, Runnable next) {
            super(name);
            this.text = text;
            this.next = next;
        }
    }

    static final class Slider extends Setting {
        final int min;
        final int max;
        final IntSupplier get;
        final IntConsumer set;
        final IntFunction<String> text;

        Slider(String name, int min, int max, IntSupplier get, IntConsumer set, IntFunction<String> text) {
            super(name);
            this.min = min;
            this.max = max;
            this.get = get;
            this.set = set;
            this.text = text;
        }

        double fraction() {
            return (get.getAsInt() - min) / (double) (max - min);
        }
    }

    static final class Module {
        final String name;
        final String description;
        final int category;
        final BooleanSupplier on;
        final Runnable toggle;
        final List<Setting> settings = new ArrayList<>();
        int keybind = GLFW.GLFW_KEY_UNKNOWN;
        boolean open;

        Module(String name, String description, int category, BooleanSupplier on, Runnable toggle) {
            this.name = name;
            this.description = description;
            this.category = category;
            this.on = on;
            this.toggle = toggle;
        }

        Module add(Setting s) {
            settings.add(s);
            return this;
        }
    }

    static final List<Module> ALL = new ArrayList<>();
    static final List<Module> LISTED = new ArrayList<>();

    private static final String[] PREDICT_NAMES = {"KAPALI", "HUNTER", "\u00c7ARPAN"};
    private static final String[] AIM_NAMES = {"G\u00d6VDE", "G\u00d6Z"};
    private static final String[] SCAN_MODES = {"\u00dcS BLOKLARI", "DE\u011eERL\u0130LER", "YAPI/RAY"};

    private Modules() {}

    private static String perSec(int v) {
        return v + "/sn";
    }

    static String keyName(int key) {
        if (key < 0) return "NONE";
        switch (key) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT: return "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_SHIFT: return "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_CONTROL: return "RCTRL";
            case GLFW.GLFW_KEY_LEFT_CONTROL: return "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_ALT: return "RALT";
            case GLFW.GLFW_KEY_LEFT_ALT: return "LALT";
            case GLFW.GLFW_KEY_SPACE: return "SPACE";
            case GLFW.GLFW_KEY_TAB: return "TAB";
            case GLFW.GLFW_KEY_ENTER: return "ENTER";
            case GLFW.GLFW_KEY_BACKSPACE: return "BKSP";
            case GLFW.GLFW_KEY_CAPS_LOCK: return "CAPS";
            case GLFW.GLFW_KEY_INSERT: return "INS";
            case GLFW.GLFW_KEY_DELETE: return "DEL";
            case GLFW.GLFW_KEY_HOME: return "HOME";
            case GLFW.GLFW_KEY_END: return "END";
            case GLFW.GLFW_KEY_PAGE_UP: return "PGUP";
            case GLFW.GLFW_KEY_PAGE_DOWN: return "PGDN";
            case GLFW.GLFW_KEY_UP: return "UP";
            case GLFW.GLFW_KEY_DOWN: return "DOWN";
            case GLFW.GLFW_KEY_LEFT: return "LEFT";
            case GLFW.GLFW_KEY_RIGHT: return "RIGHT";
            case GLFW.GLFW_KEY_GRAVE_ACCENT: return "GRAVE";
            default: {
                if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F12) {
                    return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
                }
                String n = GLFW.glfwGetKeyName(key, 0);
                if (n != null && !n.isEmpty()) return n.toUpperCase(Locale.ROOT);
                return "K" + key;
            }
        }
    }

    static {
        // ---------------------------------------------------------------- 0: COMBAT
        Module anchor = new Module("Anchor Aura", "Otomatik glowstone kalkanl\u0131 veya kalkans\u0131z anchor patlat\u0131r.", 0,
                () -> HunterConfig.anchorEnabled, () -> HunterConfig.anchorEnabled = !HunterConfig.anchorEnabled);
        anchor.add(new Slider("H\u0131z", 1, 20,
                () -> HunterConfig.anchorSpeed, v -> HunterConfig.anchorSpeed = v, Modules::perSec));
        anchor.add(new Slider("Hedef menzili", 2, 8,
                () -> HunterConfig.anchorRange, v -> HunterConfig.anchorRange = v, v -> v + " blok"));
        anchor.add(new Switch("Kalkans\u0131z mod",
                () -> HunterConfig.anchorNoShield, () -> HunterConfig.anchorNoShield = !HunterConfig.anchorNoShield));
        anchor.add(new Switch("\u00c7ift kat kalkan",
                () -> HunterConfig.anchorDoubleShield, () -> HunterConfig.anchorDoubleShield = !HunterConfig.anchorDoubleShield));
        anchor.add(new Switch("D\u00f6nd\u00fcr",
                () -> HunterConfig.anchorRotate, () -> HunterConfig.anchorRotate = !HunterConfig.anchorRotate));

        Module crystal = new Module("Crystal Aura", "Ping ba\u011f\u0131ms\u0131z Crystal Optimizer ile h\u0131zl\u0131 kristal PvP.", 0,
                () -> HunterConfig.crystalEnabled, () -> HunterConfig.crystalEnabled = !HunterConfig.crystalEnabled);
        crystal.add(new Switch("Crystal Optimizer",
                () -> HunterConfig.crystalOptimizer, () -> HunterConfig.crystalOptimizer = !HunterConfig.crystalOptimizer));
        crystal.add(new Switch("Ping senkronu",
                () -> HunterConfig.crystalPingSync, () -> HunterConfig.crystalPingSync = !HunterConfig.crystalPingSync));
        crystal.add(new Slider("Patlatma h\u0131z\u0131", 1, 20,
                () -> HunterConfig.crystalBreakSpeed, v -> HunterConfig.crystalBreakSpeed = v, Modules::perSec));
        crystal.add(new Slider("Koyma h\u0131z\u0131", 1, 20,
                () -> HunterConfig.crystalPlaceSpeed, v -> HunterConfig.crystalPlaceSpeed = v, Modules::perSec));
        crystal.add(new Slider("Koyma menzili", 2, 5,
                () -> HunterConfig.crystalRange, v -> HunterConfig.crystalRange = v, v -> v + " blok"));
        crystal.add(new Slider("Min hedef hasar\u0131", 1, 30,
                () -> HunterConfig.crystalMinDamage, v -> HunterConfig.crystalMinDamage = v, v -> String.format(Locale.ROOT, "%.1f kalp", v / 2.0)));
        crystal.add(new Slider("Maks kendi hasar\u0131", 0, 20,
                () -> HunterConfig.crystalMaxSelfDamage, v -> HunterConfig.crystalMaxSelfDamage = v, v -> String.format(Locale.ROOT, "%.1f kalp", v / 2.0)));
        crystal.add(new Switch("Obsidyen koy",
                () -> HunterConfig.crystalObsidian, () -> HunterConfig.crystalObsidian = !HunterConfig.crystalObsidian));
        crystal.add(new Switch("Hit crystal",
                () -> HunterConfig.hitCrystal, () -> HunterConfig.hitCrystal = !HunterConfig.hitCrystal));
        crystal.add(new Switch("D\u00f6nd\u00fcr",
                () -> HunterConfig.crystalRotate, () -> HunterConfig.crystalRotate = !HunterConfig.crystalRotate));

        Module totem = new Module("Auto Totem", "Sol eli an\u0131nda totem ile doldurur.", 0,
                () -> HunterConfig.totemEnabled, () -> HunterConfig.totemEnabled = !HunterConfig.totemEnabled);
        totem.add(new Slider("Gecikme", 0, 10,
                () -> HunterConfig.totemDelay, v -> HunterConfig.totemDelay = v, v -> v == 0 ? "an\u0131nda" : v + " tick"));
        totem.add(new Switch("Sadece patlay\u0131nca",
                () -> HunterConfig.totemOnlyOnPop, () -> HunterConfig.totemOnlyOnPop = !HunterConfig.totemOnlyOnPop));

        Module invTotem = new Module("Inv Totem", "Envanteri a\u00e7arak totem yerle\u015ftirir.", 0,
                () -> HunterConfig.invTotemEnabled, () -> HunterConfig.invTotemEnabled = !HunterConfig.invTotemEnabled);
        invTotem.add(new Slider("Gecikme", 0, 10,
                () -> HunterConfig.invTotemDelay, v -> HunterConfig.invTotemDelay = v, v -> v == 0 ? "an\u0131nda" : v + " tick"));
        invTotem.add(new Switch("Sadece patlay\u0131nca",
                () -> HunterConfig.invTotemOnlyOnPop, () -> HunterConfig.invTotemOnlyOnPop = !HunterConfig.invTotemOnlyOnPop));

        Module kill = new Module("Kill Aura", "Menzildeki en yak\u0131n oyuncuya otomatik vurur.", 0,
                () -> HunterConfig.killAuraEnabled, () -> HunterConfig.killAuraEnabled = !HunterConfig.killAuraEnabled);
        kill.add(new Slider("H\u0131z", 1, 20,
                () -> HunterConfig.killAuraSpeed, v -> HunterConfig.killAuraSpeed = v, Modules::perSec));
        kill.add(new Slider("Menzil", 2, 6,
                () -> HunterConfig.killAuraRange, v -> HunterConfig.killAuraRange = v, v -> v + " blok"));
        kill.add(new Switch("Cooldown bekle",
                () -> HunterConfig.killAuraCooldown, () -> HunterConfig.killAuraCooldown = !HunterConfig.killAuraCooldown));
        kill.add(new Switch("D\u00f6nd\u00fcr",
                () -> HunterConfig.killAuraRotate, () -> HunterConfig.killAuraRotate = !HunterConfig.killAuraRotate));

        Module triggerBot = new Module("TriggerBot", "\u0130mle\u00e7 hedefe geldi\u011finde otomatik vurur.", 0,
                () -> HunterConfig.triggerBotEnabled, () -> HunterConfig.triggerBotEnabled = !HunterConfig.triggerBotEnabled);
        triggerBot.add(new Slider("Menzil", 2, 6,
                () -> HunterConfig.triggerBotRange, v -> HunterConfig.triggerBotRange = v, v -> v + " blok"));
        triggerBot.add(new Switch("Cooldown bekle",
                () -> HunterConfig.triggerBotCooldown, () -> HunterConfig.triggerBotCooldown = !HunterConfig.triggerBotCooldown));

        Module criticals = new Module("Criticals", "Vuru\u015flarda kritik hasar i\u00e7in z\u0131plama uygular.", 0,
                () -> HunterConfig.criticalsEnabled, () -> HunterConfig.criticalsEnabled = !HunterConfig.criticalsEnabled);

        Module surround = new Module("Surround", "Ayaklar\u0131n\u0131n etraf\u0131n\u0131 obsidyen ile kapat\u0131r.", 0,
                () -> HunterConfig.surroundEnabled, () -> HunterConfig.surroundEnabled = !HunterConfig.surroundEnabled);
        surround.add(new Switch("Sadece yerde",
                () -> HunterConfig.surroundOnlyGround, () -> HunterConfig.surroundOnlyGround = !HunterConfig.surroundOnlyGround));
        surround.add(new Switch("D\u00f6nd\u00fcr",
                () -> HunterConfig.surroundRotate, () -> HunterConfig.surroundRotate = !HunterConfig.surroundRotate));

        Module autoMine = new Module("Auto Mine", "Rakip surround bloklar\u0131n\u0131 kazma ile k\u0131rar.", 0,
                () -> HunterConfig.autoMineEnabled, () -> HunterConfig.autoMineEnabled = !HunterConfig.autoMineEnabled);
        autoMine.add(new Slider("Menzil", 2, 6,
                () -> HunterConfig.autoMineRange, v -> HunterConfig.autoMineRange = v, v -> v + " blok"));
        autoMine.add(new Switch("D\u00f6nd\u00fcr",
                () -> HunterConfig.autoMineRotate, () -> HunterConfig.autoMineRotate = !HunterConfig.autoMineRotate));

        Module autoArmor = new Module("Auto Armor", "Envanterdeki en iyi z\u0131rh\u0131 otomatik giyer.", 0,
                () -> HunterConfig.autoArmorEnabled, () -> HunterConfig.autoArmorEnabled = !HunterConfig.autoArmorEnabled);
        autoArmor.add(new Slider("Gecikme", 0, 10,
                () -> HunterConfig.autoArmorDelay, v -> HunterConfig.autoArmorDelay = v, v -> v + " tick"));

        Module autoGapple = new Module("Auto Gapple", "Can azald\u0131\u011f\u0131nda sol ele alt\u0131n elma al\u0131r.", 0,
                () -> HunterConfig.autoGappleEnabled, () -> HunterConfig.autoGappleEnabled = !HunterConfig.autoGappleEnabled);
        autoGapple.add(new Slider("Can e\u015fi\u011fi", 2, 20,
                () -> HunterConfig.autoGappleHealth, v -> HunterConfig.autoGappleHealth = v, v -> String.format(Locale.ROOT, "%.1f kalp", v / 2.0)));

        // ---------------------------------------------------------------- 1: HAREKET
        Module flight = new Module("Flight", "Havada serbest\u00e7e u\u00e7man\u0131 sa\u011flar.", 1,
                () -> HunterConfig.flightEnabled, () -> HunterConfig.flightEnabled = !HunterConfig.flightEnabled);
        flight.add(new Slider("H\u0131z", 1, 20,
                () -> HunterConfig.flightSpeed, v -> HunterConfig.flightSpeed = v, v -> String.format(Locale.ROOT, "%.1fx", v * 0.4)));
        flight.add(new Switch("Anti-kick",
                () -> HunterConfig.flightAntiKick, () -> HunterConfig.flightAntiKick = !HunterConfig.flightAntiKick));

        Module noclip = new Module("NoClip", "Bloklar\u0131n i\u00e7inden ge\u00e7meni sa\u011flar.", 1,
                () -> HunterConfig.noclipEnabled, () -> HunterConfig.noclipEnabled = !HunterConfig.noclipEnabled);
        noclip.add(new Slider("H\u0131z", 1, 20,
                () -> HunterConfig.noclipSpeed, v -> HunterConfig.noclipSpeed = v, v -> String.format(Locale.ROOT, "%.1fx", v * 0.4)));

        Module boat = new Module("Boat Fly", "Tekne ile havada u\u00e7may\u0131 sa\u011flar.", 1,
                () -> HunterConfig.boatFlyEnabled, () -> HunterConfig.boatFlyEnabled = !HunterConfig.boatFlyEnabled);
        boat.add(new Slider("H\u0131z", 1, 30,
                () -> HunterConfig.boatSpeed, v -> HunterConfig.boatSpeed = v, v -> String.format(Locale.ROOT, "%.1f b/t", v * 0.1)));
        boat.add(new Slider("Dikey h\u0131z", 1, 20,
                () -> HunterConfig.boatVSpeed, v -> HunterConfig.boatVSpeed = v, v -> String.format(Locale.ROOT, "%.2f b/t", v * 0.05)));

        Module efly = new Module("Elytra Fly", "Fi\u015feksiz elytra u\u00e7u\u015f kontrol\u00fc.", 1,
                () -> HunterConfig.elytraFlyEnabled, () -> HunterConfig.elytraFlyEnabled = !HunterConfig.elytraFlyEnabled);
        efly.add(new Slider("H\u0131z", 1, 40,
                () -> HunterConfig.elytraFlySpeed, v -> HunterConfig.elytraFlySpeed = v, v -> String.format(Locale.ROOT, "%.1f b/t", v * 0.1)));

        Module speed = new Module("Speed", "Y\u00fcr\u00fcme ve strafe h\u0131z\u0131n\u0131 art\u0131r\u0131r.", 1,
                () -> HunterConfig.speedEnabled, () -> HunterConfig.speedEnabled = !HunterConfig.speedEnabled);
        speed.add(new Slider("\u00c7arpan", 10, 60,
                () -> HunterConfig.speedMult, v -> HunterConfig.speedMult = v, v -> String.format(Locale.ROOT, "%.1fx", v / 10.0)));

        Module sprint = new Module("Auto Sprint", "\u0130leri giderken otomatik ko\u015far.", 1,
                () -> HunterConfig.autoSprintEnabled, () -> HunterConfig.autoSprintEnabled = !HunterConfig.autoSprintEnabled);

        Module spider = new Module("Spider", "Duvarlara \u00f6r\u00fcmcek gibi t\u0131rman\u0131r.", 1,
                () -> HunterConfig.spiderEnabled, () -> HunterConfig.spiderEnabled = !HunterConfig.spiderEnabled);
        spider.add(new Slider("H\u0131z", 1, 10,
                () -> HunterConfig.spiderSpeed, v -> HunterConfig.spiderSpeed = v, v -> String.valueOf(v)));

        Module jesus = new Module("Jesus", "Su ve lav \u00fczerinde batmadan y\u00fcr\u00fcr.", 1,
                () -> HunterConfig.jesusEnabled, () -> HunterConfig.jesusEnabled = !HunterConfig.jesusEnabled);

        Module scaffold = new Module("Scaffold", "Alt\u0131na otomatik blok yerle\u015ftirir.", 1,
                () -> HunterConfig.scaffoldEnabled, () -> HunterConfig.scaffoldEnabled = !HunterConfig.scaffoldEnabled);
        scaffold.add(new Switch("D\u00f6nd\u00fcr",
                () -> HunterConfig.scaffoldRotate, () -> HunterConfig.scaffoldRotate = !HunterConfig.scaffoldRotate));

        Module velocity = new Module("Velocity", "Geri tepmeyi (knockback) azalt\u0131r veya s\u0131f\u0131rlar.", 1,
                () -> HunterConfig.velocityEnabled, () -> HunterConfig.velocityEnabled = !HunterConfig.velocityEnabled);
        velocity.add(new Slider("Yatay %", 0, 100,
                () -> HunterConfig.velocityHorizontal, v -> HunterConfig.velocityHorizontal = v, v -> v + "%"));
        velocity.add(new Slider("Dikey %", 0, 100,
                () -> HunterConfig.velocityVertical, v -> HunterConfig.velocityVertical = v, v -> v + "%"));

        Module step = new Module("Step", "Z\u0131plamadan bloklar\u0131n \u00fcst\u00fcne \u00e7\u0131kar.", 1,
                () -> HunterConfig.stepEnabled, () -> HunterConfig.stepEnabled = !HunterConfig.stepEnabled);
        step.add(new Slider("Y\u00fckseklik", 1, 3,
                () -> HunterConfig.stepHeight, v -> HunterConfig.stepHeight = v, v -> v + " blok"));

        Module noFall = new Module("NoFall", "Y\u00fcksekten d\u00fc\u015fme hasar\u0131n\u0131 engeller.", 1,
                () -> HunterConfig.noFallEnabled, () -> HunterConfig.noFallEnabled = !HunterConfig.noFallEnabled);

        Module safeWalk = new Module("SafeWalk", "Blok kenarlar\u0131ndan d\u00fc\u015fmeni engeller.", 1,
                () -> HunterConfig.safeWalkEnabled, () -> HunterConfig.safeWalkEnabled = !HunterConfig.safeWalkEnabled);

        // ---------------------------------------------------------------- 2: ELYTRA
        Module hunter = new Module("Elytra Hunter", "Havada elytral\u0131 hedefleri otomatik avlar.", 2,
                () -> HunterConfig.enabled, () -> HunterConfig.enabled = !HunterConfig.enabled);
        hunter.add(new Switch("Ar\u0131 modu",
                () -> HunterConfig.beeMode, () -> HunterConfig.beeMode = !HunterConfig.beeMode));
        hunter.add(new Switch("Yumu\u015fak d\u00f6n\u00fc\u015f",
                () -> HunterConfig.smoothRotation, () -> HunterConfig.smoothRotation = !HunterConfig.smoothRotation));
        hunter.add(new Switch("G\u00fcvenli mod",
                () -> HunterConfig.safeMode, () -> HunterConfig.safeMode = !HunterConfig.safeMode));
        hunter.add(new Switch("Geri \u00e7ekilirken fi\u015fek",
                () -> HunterConfig.retreatFireworks, () -> HunterConfig.retreatFireworks = !HunterConfig.retreatFireworks));
        hunter.add(new Cycle("Fi\u015fek eli",
                () -> HunterConfig.hotbarMode ? "HOTBAR" : "SOL EL",
                () -> HunterConfig.hotbarMode = !HunterConfig.hotbarMode));
        hunter.add(new Cycle("Hedef tahmini",
                () -> PREDICT_NAMES[HunterConfig.predictMode],
                () -> HunterConfig.predictMode = (HunterConfig.predictMode + 1) % PREDICT_NAMES.length));
        hunter.add(new Cycle("Ni\u015fan noktas\u0131",
                () -> AIM_NAMES[HunterConfig.aimPoint],
                () -> HunterConfig.aimPoint = (HunterConfig.aimPoint + 1) % AIM_NAMES.length));
        hunter.add(new Slider("Fi\u015fek aral\u0131\u011f\u0131", HunterConfig.MIN_INTERVAL, HunterConfig.MAX_INTERVAL,
                () -> HunterConfig.fireworkInterval, v -> HunterConfig.fireworkInterval = v, v -> v + " tick"));
        hunter.add(new Slider("Geri \u00e7ekilme", 1, 60,
                () -> (int) Math.round(HunterConfig.retreatDistance * 2.0),
                v -> HunterConfig.retreatDistance = v / 2.0,
                v -> String.format(Locale.ROOT, "%.1f blok", v / 2.0)));
        hunter.add(new Slider("Yaw h\u0131z\u0131", HunterConfig.MIN_ROT_SPEED, HunterConfig.MAX_ROT_SPEED,
                () -> HunterConfig.yawSpeed, v -> HunterConfig.yawSpeed = v, v -> v + "\u00b0/t"));
        hunter.add(new Slider("Pitch h\u0131z\u0131", HunterConfig.MIN_ROT_SPEED, HunterConfig.MAX_ROT_SPEED,
                () -> HunterConfig.pitchSpeed, v -> HunterConfig.pitchSpeed = v, v -> v + "\u00b0/t"));
        hunter.add(new Slider("Tahmin \u00e7arpan\u0131", 5, 30,
                () -> (int) Math.round(HunterConfig.predictMultiplier * 10.0),
                v -> HunterConfig.predictMultiplier = v / 10.0,
                v -> String.format(Locale.ROOT, "%.1fx", v / 10.0)));
        hunter.add(new Slider("Uzak mesafe", HunterConfig.MIN_FAR, HunterConfig.MAX_FAR,
                () -> HunterConfig.farDistance, v -> HunterConfig.farDistance = v, v -> v + " blok"));
        hunter.add(new Slider("Uzak aral\u0131k", HunterConfig.MIN_INTERVAL, HunterConfig.MAX_INTERVAL,
                () -> HunterConfig.farInterval, v -> HunterConfig.farInterval = v, v -> v + " tick"));

        // ---------------------------------------------------------------- 3: GÖRSEL
        Module esp = new Module("Player ESP", "Oyuncular\u0131 kutu, \u00e7izgi ve isimle g\u00f6sterir.", 3,
                () -> HunterConfig.espEnabled, () -> HunterConfig.espEnabled = !HunterConfig.espEnabled);
        esp.add(new Switch("Kutu",
                () -> HunterConfig.espBox, () -> HunterConfig.espBox = !HunterConfig.espBox));
        esp.add(new Switch("\u00c7izgi",
                () -> HunterConfig.espTracers, () -> HunterConfig.espTracers = !HunterConfig.espTracers));
        esp.add(new Switch("\u0130sim",
                () -> HunterConfig.espNames, () -> HunterConfig.espNames = !HunterConfig.espNames));
        esp.add(new Slider("Menzil", 20, 200,
                () -> HunterConfig.espRange, v -> HunterConfig.espRange = v, v -> v + " blok"));

        Module holeEsp = new Module("Hole ESP", "G\u00fcvenli obsidyen/bedrock \u00e7ukurlar\u0131n\u0131 i\u015faretler.", 3,
                () -> HunterConfig.holeEspEnabled, () -> HunterConfig.holeEspEnabled = !HunterConfig.holeEspEnabled);
        holeEsp.add(new Slider("Menzil", 4, 24,
                () -> HunterConfig.holeEspRange, v -> HunterConfig.holeEspRange = v, v -> v + " blok"));

        Module storageEsp = new Module("Storage ESP", "Sand\u0131k, shulker ve ender sand\u0131klar\u0131n\u0131 g\u00f6sterir.", 3,
                () -> HunterConfig.storageEspEnabled, () -> HunterConfig.storageEspEnabled = !HunterConfig.storageEspEnabled);
        storageEsp.add(new Slider("Menzil", 16, 128,
                () -> HunterConfig.storageEspRange, v -> HunterConfig.storageEspRange = v, v -> v + " blok"));

        Module fullbright = new Module("Fullbright", "Karanl\u0131k alanlar\u0131 tamamen ayd\u0131nlat\u0131r.", 3,
                () -> HunterConfig.fullbrightEnabled, () -> HunterConfig.fullbrightEnabled = !HunterConfig.fullbrightEnabled);

        Module marker = new Module("Hedef i\u015fareti", "Kilitlenen hedef \u00fczerinde d\u00f6nen ni\u015fangah.", 3,
                () -> HunterConfig.showMarker, () -> HunterConfig.showMarker = !HunterConfig.showMarker);
        Module side = new Module("Yan sekme", "Sol kenarda aktif mod\u00fcl listesini g\u00f6sterir.", 3,
                () -> HunterConfig.showPanel, () -> HunterConfig.showPanel = !HunterConfig.showPanel);
        Module rgb = new Module("RGB", "Aray\u00fcz renklerini g\u00f6kku\u015fa\u011f\u0131 moduna al\u0131r.", 3,
                () -> HunterConfig.rgb, () -> HunterConfig.rgb = !HunterConfig.rgb);
        Module particles = new Module("Vuru\u015f Par\u00e7ac\u0131klar\u0131", "Vuru\u015flarda \u00f6zel par\u00e7ac\u0131k efekti \u00e7\u0131kar\u0131r.", 3,
                () -> HunterConfig.hitParticlesEnabled, () -> HunterConfig.hitParticlesEnabled = !HunterConfig.hitParticlesEnabled);
        particles.add(new Slider("Par\u00e7ac\u0131k say\u0131s\u0131", 2, 24,
                () -> HunterConfig.hitParticleCount, v -> HunterConfig.hitParticleCount = v, v -> Integer.toString(v)));

        // ---------------------------------------------------------------- 4: ANARŞİ
        Module autoXp = new Module("Auto XP", "Z\u0131rh tamiri i\u00e7in aya\u011f\u0131na h\u0131zl\u0131ca XP atar.", 4,
                () -> HunterConfig.autoXpEnabled, () -> HunterConfig.autoXpEnabled = !HunterConfig.autoXpEnabled);
        autoXp.add(new Slider("H\u0131z", 1, 20,
                () -> HunterConfig.autoXpSpeed, v -> HunterConfig.autoXpSpeed = v, Modules::perSec));

        Module antiAfk = new Module("AntiAFK", "AFK kick yememek i\u00e7in periyodik hareket eder.", 4,
                () -> HunterConfig.antiAfkEnabled, () -> HunterConfig.antiAfkEnabled = !HunterConfig.antiAfkEnabled);
        antiAfk.add(new Slider("Aral\u0131k", 5, 60,
                () -> HunterConfig.antiAfkInterval, v -> HunterConfig.antiAfkInterval = v, v -> v + " sn"));

        Module autoRespawn = new Module("AutoRespawn", "\u00d6ld\u00fc\u011f\u00fcnde otomatik yeniden do\u011far.", 4,
                () -> HunterConfig.autoRespawnEnabled, () -> HunterConfig.autoRespawnEnabled = !HunterConfig.autoRespawnEnabled);

        // ---------------------------------------------------------------- 5: BASE
        Module stashFinder = new Module("Stash Finder", "Sand\u0131k, shulker ve varil k\u00fcmelerini (stash) tespit eder.", 5,
                () -> HunterConfig.stashFinderEnabled, () -> HunterConfig.stashFinderEnabled = !HunterConfig.stashFinderEnabled);
        stashFinder.add(new Slider("Min blok", 2, 30,
                () -> HunterConfig.stashMinCount, v -> HunterConfig.stashMinCount = v, v -> v + " blok"));
        stashFinder.add(new Slider("Menzil", 24, 96,
                () -> HunterConfig.stashRange, v -> HunterConfig.stashRange = v, v -> v + " blok"));

        Module newChunks = new Module("NewChunks", "Yeni olu\u015fmu\u015f chunklar\u0131 ak\u0131\u015fkan s\u0131v\u0131lardan tespit eder.", 5,
                () -> HunterConfig.newChunksEnabled, () -> HunterConfig.newChunksEnabled = !HunterConfig.newChunksEnabled);
        newChunks.add(new Slider("Menzil", 24, 96,
                () -> HunterConfig.newChunksRange, v -> HunterConfig.newChunksRange = v, v -> v + " blok"));

        Module spawnerEsp = new Module("Spawner ESP", "Spawner ve Trial Spawner bloklar\u0131n\u0131 i\u015faretler.", 5,
                () -> HunterConfig.spawnerEspEnabled, () -> HunterConfig.spawnerEspEnabled = !HunterConfig.spawnerEspEnabled);
        spawnerEsp.add(new Slider("Menzil", 16, 96,
                () -> HunterConfig.spawnerEspRange, v -> HunterConfig.spawnerEspRange = v, v -> v + " blok"));

        Module portalEsp = new Module("Portal ESP", "Nether ve End portallar\u0131n\u0131 i\u015faretler.", 5,
                () -> HunterConfig.portalEspEnabled, () -> HunterConfig.portalEspEnabled = !HunterConfig.portalEspEnabled);
        portalEsp.add(new Slider("Menzil", 16, 96,
                () -> HunterConfig.portalEspRange, v -> HunterConfig.portalEspRange = v, v -> v + " blok"));

        Module baseRadar = new Module("Base Radar", "Yak\u0131na oyuncu girdi\u011finde uyar\u0131 verir.", 5,
                () -> HunterConfig.baseRadarEnabled, () -> HunterConfig.baseRadarEnabled = !HunterConfig.baseRadarEnabled);
        baseRadar.add(new Slider("Menzil", 32, 160,
                () -> HunterConfig.baseRadarRange, v -> HunterConfig.baseRadarRange = v, v -> v + " blok"));

        Module susChunk = new Module("Sus Chunk", "Oyuncu izi ta\u015f\u0131yan \u015f\u00fcpheli chunklar\u0131 bulur.", 5,
                () -> HunterConfig.susChunkEnabled, () -> HunterConfig.susChunkEnabled = !HunterConfig.susChunkEnabled);
        susChunk.add(new Slider("Min blok", 2, 20,
                () -> HunterConfig.susChunkMinBlocks, v -> HunterConfig.susChunkMinBlocks = v, v -> v + " blok"));
        susChunk.add(new Slider("Menzil", 24, 96,
                () -> HunterConfig.susChunkRange, v -> HunterConfig.susChunkRange = v, v -> v + " blok"));

        Module chunkScanner = new Module("Chunk Scanner", "Chunklarda \u00fcs bloklar\u0131, maden veya yap\u0131lar\u0131 tarar.", 5,
                () -> HunterConfig.chunkScannerEnabled, () -> HunterConfig.chunkScannerEnabled = !HunterConfig.chunkScannerEnabled);
        chunkScanner.add(new Cycle("Mod",
                () -> SCAN_MODES[HunterConfig.chunkScannerMode],
                () -> HunterConfig.chunkScannerMode = (HunterConfig.chunkScannerMode + 1) % SCAN_MODES.length));
        chunkScanner.add(new Slider("Menzil", 16, 96,
                () -> HunterConfig.chunkScannerRange, v -> HunterConfig.chunkScannerRange = v, v -> v + " blok"));

        Module freecam = new Module("Freecam", "Kameray\u0131 serbest u\u00e7urarak etraf\u0131 ve \u00fcsleri ke\u015ffeder.", 3,
                () -> HunterConfig.freecamEnabled, () -> HunterConfig.freecamEnabled = !HunterConfig.freecamEnabled);
        freecam.add(new Slider("H\u0131z", 1, 25,
                () -> HunterConfig.freecamSpeed, v -> HunterConfig.freecamSpeed = v, v -> String.format(Locale.ROOT, "%.1fx", v * 0.15)));

        for (Module m : new Module[]{
                anchor, crystal, totem, invTotem, kill, triggerBot, criticals, surround, autoMine, autoArmor, autoGapple,
                flight, noclip, boat, efly, speed, sprint, spider, jesus, scaffold, velocity, step, noFall, safeWalk,
                hunter,
                esp, holeEsp, storageEsp, freecam, fullbright, marker, side, rgb, particles,
                autoXp, antiAfk, autoRespawn,
                stashFinder, newChunks, susChunk, chunkScanner, spawnerEsp, portalEsp, baseRadar
        }) {
            ALL.add(m);
            if (m.category != 3) LISTED.add(m);
        }
        HunterConfig.applyBindsToModules();
    }
}
