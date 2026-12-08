package com.elytrahunter;

import net.minecraft.class_1268;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_746;

/**
 * Anarchy movement & utility modules:
 * Velocity, Step, NoFall, SafeWalk, AntiAFK, AutoRespawn.
 */
final class AnarchyMovement {

    private static int lastHurtTime;
    private static int afkTicks;
    private static boolean safeSneaking;

    private AnarchyMovement() {}

    static void tick(class_310 mc) {
        class_746 p = mc.field_1724;
        if (p == null || mc.field_1687 == null) {
            lastHurtTime = 0;
            afkTicks = 0;
            safeSneaking = false;
            return;
        }

        autoRespawn(mc, p);
        if (mc.field_1755 != null) return;

        velocity(p);
        step(mc, p);
        noFall(p);
        safeWalk(mc, p);
        antiAfk(mc, p);
    }

    // ------------------------------------------------------------------ Velocity
    private static void velocity(class_746 p) {
        int ht = p.field_6235;
        if (HunterConfig.velocityEnabled && ht > 0 && ht > lastHurtTime) {
            class_243 v = p.method_18798();
            double h = HunterConfig.velocityHorizontal / 100.0;
            double vert = HunterConfig.velocityVertical / 100.0;
            p.method_18800(v.field_1352 * h, v.field_1351 * vert, v.field_1350 * h);
        }
        lastHurtTime = ht;
    }

    // ------------------------------------------------------------------ Step
    private static void step(class_310 mc, class_746 p) {
        if (!HunterConfig.stepEnabled || !p.field_5976 || !p.method_24828()) return;
        if (p.method_5799() || p.method_5771() || p.method_6128()) return;

        class_243 v = p.method_18798();
        if (v.field_1352 * v.field_1352 + v.field_1350 * v.field_1350 < 1.0E-5) return;

        double yBoost = 0.42 + (HunterConfig.stepHeight - 1) * 0.12;
        class_2338 above = class_2338.method_49637(p.method_23317(), p.method_23318() + HunterConfig.stepHeight + 1.0, p.method_23321());
        if (mc.field_1687.method_8320(above).method_26215()) {
            p.method_18800(v.field_1352, yBoost, v.field_1350);
        }
    }

    // ------------------------------------------------------------------ NoFall
    private static void noFall(class_746 p) {
        if (!HunterConfig.noFallEnabled || p.method_6128()) return;
        if (p.field_6017 > 2.5f) {
            p.field_6017 = 0.0f;
            class_243 v = p.method_18798();
            if (v.field_1351 < -0.45) {
                p.method_18800(v.field_1352, -0.1, v.field_1350);
            }
        }
    }

    // ------------------------------------------------------------------ SafeWalk
    private static void safeWalk(class_310 mc, class_746 p) {
        if (!HunterConfig.safeWalkEnabled || !p.method_24828() || p.method_6128()) {
            if (safeSneaking) {
                mc.field_1690.field_1832.method_23481(false);
                safeSneaking = false;
            }
            return;
        }
        class_243 v = p.method_18798();
        class_2338 nextBelow = class_2338.method_49637(
                p.method_23317() + v.field_1352 * 2.0,
                p.method_23318() - 0.6,
                p.method_23321() + v.field_1350 * 2.0
        );
        class_2680 st = mc.field_1687.method_8320(nextBelow);
        boolean edge = st.method_26215() || st.method_45474();
        if (edge) {
            mc.field_1690.field_1832.method_23481(true);
            safeSneaking = true;
        } else if (safeSneaking) {
            mc.field_1690.field_1832.method_23481(false);
            safeSneaking = false;
        }
    }

    // ------------------------------------------------------------------ AntiAFK
    private static void antiAfk(class_310 mc, class_746 p) {
        if (!HunterConfig.antiAfkEnabled) {
            afkTicks = 0;
            return;
        }
        afkTicks++;
        int intervalTicks = Math.max(20, HunterConfig.antiAfkInterval * 20);
        if (afkTicks >= intervalTicks) {
            afkTicks = 0;
            p.method_36456(p.method_36454() + 1.5f);
            p.method_6104(class_1268.field_5808);
            if (p.method_24828()) {
                p.method_6043();
            }
        }
    }

    // ------------------------------------------------------------------ AutoRespawn
    private static void autoRespawn(class_310 mc, class_746 p) {
        if (!HunterConfig.autoRespawnEnabled) return;
        if (p.method_29504()) {
            p.method_7331();
            if (mc.field_1755 != null) {
                mc.method_1507(null);
            }
        }
    }
}
