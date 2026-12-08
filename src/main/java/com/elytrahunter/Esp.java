package com.elytrahunter;

import net.minecraft.class_2561;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_3532;
import net.minecraft.class_742;
import net.minecraft.class_746;

/**
 * 2D player ESP drawn on the HUD: neon box, name / health / distance and a tracer line from the bottom centre.
 * Uses the same camera projection as the target marker (first person; positions update every tick).
 */
final class Esp {

    private Esp() {}

    static void draw(class_332 ctx, class_310 mc) {
        class_746 me = mc.field_1724;
        if (!HunterConfig.espEnabled || me == null || mc.field_1687 == null) return;

        int sw = mc.method_22683().method_4486();
        int sh = mc.method_22683().method_4502();
        double fov = mc.field_1690.method_41808().method_41753();
        double f = 1.0 / Math.tan(Math.toRadians(fov) / 2.0);
        double aspect = (double) sw / (double) sh;

        // camera basis (Minecraft: yaw 0 = +Z, pitch > 0 = looking down)
        double yr = Math.toRadians(me.method_36454());
        double pr = Math.toRadians(me.method_36455());
        double fx = -Math.sin(yr) * Math.cos(pr);
        double fy = -Math.sin(pr);
        double fz = Math.cos(yr) * Math.cos(pr);
        double rx = -Math.cos(yr);
        double rz = -Math.sin(yr);
        double ux = -rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy;
        double ex = me.method_23317();
        double ey = me.method_23320();
        double ez = me.method_23321();

        for (class_742 o : mc.field_1687.method_18456()) {
            if (o == me || !o.method_5805() || o.method_7325()) continue;
            double dist = me.method_5739(o);
            if (dist > HunterConfig.espRange) continue;

            double dx = o.method_23317() - ex;
            double dy = o.method_23318() + o.method_17682() * 0.5 - ey;
            double dz = o.method_23321() - ez;
            double zc = dx * fx + dy * fy + dz * fz;
            if (zc < 0.5) continue;
            double xc = dx * rx + dz * rz;
            double yc = dx * ux + dy * uy + dz * uz;
            double sx = sw / 2.0 + (xc / zc) * f / aspect * (sw / 2.0);
            double sy = sh / 2.0 - (yc / zc) * f * (sh / 2.0);

            double hpx = (o.method_17682() / zc) * f * (sh / 2.0);
            double wpx = hpx * 0.45;
            int x1 = (int) Math.round(sx - wpx / 2.0);
            int x2 = (int) Math.round(sx + wpx / 2.0);
            int y1 = (int) Math.round(sy - hpx / 2.0);
            int y2 = (int) Math.round(sy + hpx / 2.0);

            if (HunterConfig.espTracers) {
                HunterHud.line(ctx, sw / 2.0, sh - 2.0, sx, y2, HunterHud.GLOW, 0);
            }
            if (HunterConfig.espBox) {
                HunterHud.frame(ctx, x1, y1, Math.max(x2, x1 + 3), Math.max(y2, y1 + 3));
            }
            if (HunterConfig.espNames) {
                String label = o.method_5477().getString() + "  " + Math.round(o.method_6032() + o.method_6067())
                        + "hp  " + (int) dist + "m";
                class_2561 t = Fx.t(label);
                int lw = mc.field_1772.method_27525(t);
                int ly = class_3532.method_15340(y1 - 11, 0, sh - 10);
                ctx.method_51439(mc.field_1772, t, (int) Math.round(sx) - lw / 2, ly, HunterHud.NEON_SOFT, true);
            }
        }
    }
}
