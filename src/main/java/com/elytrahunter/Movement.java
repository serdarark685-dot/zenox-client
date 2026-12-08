package com.elytrahunter;

import net.minecraft.class_1293;
import net.minecraft.class_1294;
import net.minecraft.class_1297;
import net.minecraft.class_1656;
import net.minecraft.class_1661;
import net.minecraft.class_1747;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_746;

/**
 * Movement / world / render-helper modules, all driven from one client tick:
 * Flight, NoClip, Boat Fly, Elytra Fly, Speed, Auto Sprint, Spider, Jesus, Scaffold, Fullbright.
 */
final class Movement {

    private static int ticks;
    private static boolean flyTouched;
    private static boolean nightVisionAdded;
    private static class_1297 boatTouched;

    private Movement() {}

    static void tick(class_310 mc) {
        class_746 p = mc.field_1724;
        if (p == null || mc.field_1687 == null) {
            flyTouched = false;
            nightVisionAdded = false;
            boatTouched = null;
            return;
        }
        ticks++;

        // ---- input (ignored while a screen is open)
        boolean free = mc.field_1755 == null;
        boolean fwd = free && mc.field_1690.field_1894.method_1434();
        boolean back = free && mc.field_1690.field_1881.method_1434();
        boolean left = free && mc.field_1690.field_1913.method_1434();
        boolean right = free && mc.field_1690.field_1849.method_1434();
        boolean jump = free && mc.field_1690.field_1903.method_1434();
        boolean sneak = free && mc.field_1690.field_1832.method_1434();

        double f = (fwd ? 1.0 : 0.0) - (back ? 1.0 : 0.0);
        double s = (left ? 1.0 : 0.0) - (right ? 1.0 : 0.0);
        double yaw = Math.toRadians(p.method_36454());
        double dx = -Math.sin(yaw) * f + Math.cos(yaw) * s;
        double dz = Math.cos(yaw) * f + Math.sin(yaw) * s;
        double len = Math.sqrt(dx * dx + dz * dz);
        boolean moving = len > 1.0E-6;
        if (moving) {
            dx /= len;
            dz /= len;
        }

        flight(p);
        boatFly(p, moving, dx, dz, jump, sneak);
        elytraFly(p, fwd, moving, dx, dz, jump, sneak);

        class_1656 ab = p.method_31549();
        boolean flying = ab.field_7479;

        // Speed (ground / air strafe boost)
        if (HunterConfig.speedEnabled && moving && !flying && !p.method_6128() && !p.method_5765() && !p.method_5799()) {
            double sp = 0.2 * HunterConfig.speedMult / 10.0;
            class_243 v = p.method_18798();
            p.method_18800(dx * sp, v.field_1351, dz * sp);
        }

        // Auto Sprint
        if (HunterConfig.autoSprintEnabled && fwd && !sneak && !p.method_5624() && !p.field_5976) {
            p.method_5728(true);
        }

        // Spider: climb walls you are pushing against
        if (HunterConfig.spiderEnabled && moving && p.field_5976 && !flying) {
            class_243 v = p.method_18798();
            p.method_18800(v.field_1352, 0.04 * HunterConfig.spiderSpeed, v.field_1350);
        }

        // Jesus: float up out of water / lava (hold sneak to sink)
        if (HunterConfig.jesusEnabled && !sneak && !flying && (p.method_5799() || p.method_5771())) {
            class_243 v = p.method_18798();
            p.method_18800(v.field_1352, Math.max(v.field_1351, 0.12), v.field_1350);
        }

        scaffold(mc, p);
        fullbright(p);
    }

    // ------------------------------------------------------------------ flight / noclip
    private static void flight(class_746 p) {
        boolean fly = HunterConfig.flightEnabled;
        boolean noclip = HunterConfig.noclipEnabled;
        class_1656 ab = p.method_31549();
        if (fly || noclip) {
            int sp = Math.max(fly ? HunterConfig.flightSpeed : 0, noclip ? HunterConfig.noclipSpeed : 0);
            ab.field_7478 = true;
            ab.field_7479 = true;
            ab.method_7248(sp * 0.02f);
            flyTouched = true;
            // anti-kick: a small dip now and then so the server does not see "floating" for 80 ticks
            if (fly && !noclip && HunterConfig.flightAntiKick && ticks % 30 == 0) {
                class_243 v = p.method_18798();
                p.method_18800(v.field_1352, -0.06, v.field_1350);
            }
        } else if (flyTouched) {
            flyTouched = false;
            ab.method_7248(0.05f);
            if (!p.method_68878() && !p.method_7325()) {
                ab.field_7478 = false;
                ab.field_7479 = false;
            }
        }
    }

    // ------------------------------------------------------------------ boat fly
    private static boolean isBoat(class_1297 e) {
        String key = e.method_5864().method_5882();
        return key.contains("boat") || key.contains("raft");
    }

    private static void boatFly(class_746 p, boolean moving, double dx, double dz, boolean jump, boolean sneak) {
        class_1297 v = p.method_5854();
        if (HunterConfig.boatFlyEnabled && v != null && isBoat(v)) {
            double hs = HunterConfig.boatSpeed * 0.1;
            double vs = HunterConfig.boatVSpeed * 0.05;
            double vy = jump ? vs : (sneak ? -vs : 0.0);
            v.method_5875(true);
            v.method_36456(p.method_36454());
            v.method_18800(moving ? dx * hs : 0.0, vy, moving ? dz * hs : 0.0);
            boatTouched = v;
        } else if (boatTouched != null) {
            boatTouched.method_5875(false);
            boatTouched = null;
        }
    }

    // ------------------------------------------------------------------ elytra fly
    private static void elytraFly(class_746 p, boolean fwd, boolean moving, double dx, double dz,
                                  boolean jump, boolean sneak) {
        if (!HunterConfig.elytraFlyEnabled || !p.method_6128()) return;
        double sp = HunterConfig.elytraFlySpeed * 0.1;
        double yawR = Math.toRadians(p.method_36454());
        double pitchR = Math.toRadians(p.method_36455());
        if (fwd) {
            // fly exactly where you look
            p.method_18800(-Math.sin(yawR) * Math.cos(pitchR) * sp, -Math.sin(pitchR) * sp, Math.cos(yawR) * Math.cos(pitchR) * sp);
            return;
        }
        double vy = 0.07;   // roughly cancels the glide sink so you hover
        if (jump) vy = sp * 0.6;
        if (sneak) vy = -sp * 0.6;
        p.method_18800(moving ? dx * sp : 0.0, vy, moving ? dz * sp : 0.0);
    }

    // ------------------------------------------------------------------ scaffold
    private static int blockSlot(class_1661 inv) {
        int selected = inv.method_67532();
        if (usable(inv.method_5438(selected))) return selected;
        for (int i = 0; i < 9; i++) {
            if (usable(inv.method_5438(i))) return i;
        }
        return -1;
    }

    private static boolean usable(class_1799 st) {
        if (st.method_7960() || !(st.method_7909() instanceof class_1747)) return false;
        return !st.method_31574(class_1802.field_8626) && !st.method_31574(class_1802.field_23141) && !st.method_31574(class_1802.field_8801);
    }

    private static void scaffold(class_310 mc, class_746 p) {
        if (!HunterConfig.scaffoldEnabled || mc.field_1755 != null || mc.field_1761 == null) return;
        int slot = blockSlot(p.method_31548());
        if (slot < 0) return;
        class_2338 below = class_2338.method_49637(p.method_23317(), p.method_23318() - 1.0, p.method_23321());
        class_2680 st = mc.field_1687.method_8320(below);
        if (st.method_26215() || st.method_45474()) {
            CombatUtil.placeBlock(mc, p, below, slot, HunterConfig.scaffoldRotate);
        }
    }

    // ------------------------------------------------------------------ fullbright
    private static void fullbright(class_746 p) {
        if (HunterConfig.fullbrightEnabled) {
            class_1293 cur = p.method_6112(class_1294.field_5925);
            if (cur == null || cur.method_5584() < 300) {
                p.method_6092(new class_1293(class_1294.field_5925, 1000, 0, false, false));
                nightVisionAdded = true;
            }
        } else if (nightVisionAdded) {
            nightVisionAdded = false;
            p.method_6016(class_1294.field_5925);
        }
    }
}
