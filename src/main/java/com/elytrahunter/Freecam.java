package com.elytrahunter;

import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_746;

/**
 * Freecam: lets you fly freely through blocks (noClip + noGravity) to scout bases/caves
 * and snaps you back to your starting position when toggled off.
 */
final class Freecam {

    private static boolean wasEnabled;
    private static double anchorX, anchorY, anchorZ;
    private static float anchorYaw, anchorPitch;

    private Freecam() {}

    static void tick(class_310 mc) {
        class_746 p = mc.field_1724;
        if (p == null || mc.field_1687 == null) {
            wasEnabled = false;
            return;
        }

        if (HunterConfig.freecamEnabled) {
            if (!wasEnabled) {
                wasEnabled = true;
                anchorX = p.method_23317();
                anchorY = p.method_23318();
                anchorZ = p.method_23321();
                anchorYaw = p.method_36454();
                anchorPitch = p.method_36455();
            }
            p.method_5875(true);
            p.field_5960 = true;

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
            double sp = HunterConfig.freecamSpeed * 0.15;
            double vx = len > 1.0E-6 ? (dx / len) * sp : 0.0;
            double vz = len > 1.0E-6 ? (dz / len) * sp : 0.0;
            double vy = jump ? sp : (sneak ? -sp : 0.0);
            p.method_18800(vx, vy, vz);
        } else if (wasEnabled) {
            wasEnabled = false;
            p.method_5875(false);
            p.method_18800(0.0, 0.0, 0.0);
            p.method_23322(anchorX, anchorY, anchorZ);
            p.method_36456(anchorYaw);
            p.method_36457(anchorPitch);
        }
    }

    static void drawHud(class_332 ctx, class_310 mc) {
        if (!HunterConfig.freecamEnabled || mc.field_1724 == null) return;
        int sw = mc.method_22683().method_4486();
        var t = Fx.b("FREECAM AKT\u0130F");
        int tw = mc.field_1772.method_27525(t);
        int x = sw / 2 - tw / 2 - 10;
        int y = HunterConfig.baseRadarEnabled ? 36 : 12;
        ctx.method_25294(x, y, x + tw + 20, y + 18, 0xBB1A1228);
        ctx.method_51439(mc.field_1772, t, sw / 2 - tw / 2, y + 5, HunterHud.NEON, true);
    }
}
