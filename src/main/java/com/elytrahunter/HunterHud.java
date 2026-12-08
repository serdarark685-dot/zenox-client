package com.elytrahunter;

import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_327;
import net.minecraft.class_332;
import net.minecraft.class_3532;
import net.minecraft.class_742;


/** Neon HUD: always-visible side tab + Iron-Man style rotating square on the locked target. */
final class HunterHud {

    // colours are refreshed once per frame by updateColors() (blue neon or slow RGB cycle)
    static int NEON = 0xFF00C8FF;
    static int NEON_SOFT = 0xFF9BE8FF;
    static int CORE = 0xFFE9FBFF;
    static int GLOW = 0x4000C8FF;
    static int GLOW_FAINT = 0x2000C8FF;
    static int DIM = 0xFF5AA9CC;
    static final int BG = 0xB004101E;
    static final int BAD = 0xFFFF5577;

    private HunterHud() {}

    /** Slow rainbow (one full cycle = 18 s) or the fixed neon blue. */
    /** Current accent colour (0xRRGGBB): rainbow when RGB is on, otherwise the theme hue. */
    static int accentRgb() {
        if (HunterConfig.rgb) {
            float h = (System.currentTimeMillis() % 18000L) / 18000f;
            return hsv(h, Math.max(0.35f, HunterConfig.themeSat / 100f), 1.0f);
        }
        return hsv(HunterConfig.themeHue / 360f, HunterConfig.themeSat / 100f, 1.0f);
    }

    static void updateColors() {
        float h;
        float sat = HunterConfig.themeSat / 100f;
        if (HunterConfig.rgb) {
            h = (System.currentTimeMillis() % 18000L) / 18000f;
            sat = Math.max(0.35f, sat);
        } else {
            h = HunterConfig.themeHue / 360f;
        }
        int c = hsv(h, sat, 1.0f);
        NEON = 0xFF000000 | c;
        NEON_SOFT = 0xFF000000 | hsv(h, sat * 0.45f, 1.0f);
        CORE = 0xFF000000 | hsv(h, sat * 0.08f, 1.0f);
        GLOW = 0x40000000 | c;
        GLOW_FAINT = 0x20000000 | c;
        DIM = 0xFF000000 | hsv(h, sat * 0.5f, 0.72f);
    }

    static int hsv(float h, float s, float v) {
        float hh = (h - (float) Math.floor(h)) * 6.0f;
        int i = (int) hh;
        float f = hh - i;
        float p = v * (1.0f - s);
        float q = v * (1.0f - s * f);
        float t = v * (1.0f - s * (1.0f - f));
        float r;
        float g;
        float b;
        switch (i % 6) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        return ((int) (r * 255.0f + 0.5f) << 16) | ((int) (g * 255.0f + 0.5f) << 8) | (int) (b * 255.0f + 0.5f);
    }

    static void render(class_332 ctx, class_310 mc) {
        if (mc.field_1724 == null || mc.field_1687 == null || mc.field_1690.field_1842) return;
        updateColors();
        ElytraHunterClient e = ElytraHunterClient.instance();
        if (e == null) return;
        if (HunterConfig.showPanel) drawSide(ctx, mc);
        if (HunterConfig.showMarker) drawMarker(ctx, mc, e);
        Esp.draw(ctx, mc);
        AnarchyVisuals.draw(ctx, mc);
        BaseFinder.draw(ctx, mc);
        Freecam.drawHud(ctx, mc);
    }

    // ------------------------------------------------------------------ side tab
    private static final int ROW = 24;
    // geometry / rows of the last drawn side tab, in virtual pixels (used by the ClickGUI for hit-testing)
    private static int sideW;
    private static int sideRow0Y;
    private static java.util.List<Modules.Module> sideRows = new java.util.ArrayList<>();

    /** Module of the side-tab row under the mouse (virtual pixels), or null. */
    static Modules.Module sideModuleAt(int mx, int my) {
        if (mx < 0 || mx >= sideW) return null;
        int n = sideRows.size();
        if (my < sideRow0Y || my >= sideRow0Y + n * ROW) return null;
        return sideRows.get((my - sideRow0Y) / ROW);
    }

    /** HUD version: draws the side tab at real screen resolution. */
    static void drawSide(class_332 ctx, class_310 mc) {
        Gfx.begin(ctx, mc);
        try {
            drawSideInner(ctx, mc, -1, -1, false);
        } finally {
            Gfx.end(ctx);
        }
    }

    /**
     * Always-visible tab on the left edge: client name, the enabled modules, current target and key hints.
     * While the ClickGUI is open (interactive) every module is listed so it can be clicked on / off.
     * Expects Gfx.begin() to be active; mx / my are virtual pixels.
     */
    static void drawSideInner(class_332 ctx, class_310 mc, int mx, int my, boolean interactive) {
        class_327 tr = mc.field_1772;
        ElytraHunterClient e = ElytraHunterClient.instance();
        int accent = NEON;
        int alpha = HunterConfig.panelAlpha * 255 / 100;

        java.util.List<Modules.Module> mods = new java.util.ArrayList<>();
        for (Modules.Module m : Modules.LISTED) {
            if (interactive || m.on.getAsBoolean()) mods.add(m);
        }
        sideRows = mods;

        String title = "ZENOX CLIENT";
        class_742 t = e == null ? null : e.getTarget();
        boolean hunting = HunterConfig.enabled && e != null && e.isActive() && t != null;
        String target = hunting
                ? "Hedef: " + t.method_5477().getString() + "  " + (int) mc.field_1724.method_5739(t) + "m"
                : "Hedef: yok";
        String hint = "[" + Modules.keyName(HunterConfig.menuKey) + "] men\u00fc   [" + Modules.keyName(HunterConfig.toggleKey) + "] a\u00e7/kapa";

        int textW = Math.max(Gfx.width(tr, title, true), Math.max(Gfx.width(tr, target, false), Gfx.width(tr, hint, false)));
        for (Modules.Module m : mods) {
            textW = Math.max(textW, Gfx.width(tr, m.name, false) + 30);
        }
        int pad = 18;
        int w = textW + pad * 2;
        int n = mods.size();
        int headH = 38;
        int h = headH + n * ROW + (n > 0 ? 8 : 0) + ROW + ROW + 8;
        int vh = Gfx.virtualHeight(mc);
        int x = 0;
        int y = Math.max(16, Math.min(vh / 3, vh - h - 16));

        Gfx.rrect(ctx, x - 14, y - 1, w + 15, h + 2, 12, 0x14FFFFFF);
        Gfx.rrect(ctx, x - 14, y, w + 14, h, 11, Gfx.withAlpha(0x10141E, alpha));
        ctx.method_25294(x + w - 2, y + 14, x + w, y + h - 14, accent);

        Gfx.text(ctx, tr, title, true, x + pad, Gfx.textY(y, headH), accent);
        int ty = y + headH;
        ctx.method_25294(x + pad, ty - 4, x + w - pad, ty - 3, 0x22FFFFFF);

        sideW = w;
        sideRow0Y = ty;
        for (int i = 0; i < n; i++) {
            Modules.Module m = mods.get(i);
            boolean on = m.on.getAsBoolean();
            int ry = ty + i * ROW;
            if (interactive && mx >= 0 && mx < w && my >= ry && my < ry + ROW) {
                Gfx.rrect(ctx, x + 6, ry + 1, w - 14, ROW - 2, 6, 0x18FFFFFF);
            }
            int dot = 8;
            int dx = x + w - pad - dot;
            int dy = ry + (ROW - dot) / 2;
            Gfx.rrect(ctx, dx, dy, dot, dot, 4, on ? accent : 0x44FFFFFF);
            Gfx.text(ctx, tr, m.name, false, x + pad, Gfx.textY(ry, ROW), on ? 0xFFFFFFFF : 0xFF8A93A8);
        }
        ty += n * ROW + (n > 0 ? 8 : 0);
        if (n > 0) ctx.method_25294(x + pad, ty - 5, x + w - pad, ty - 4, 0x22FFFFFF);
        Gfx.text(ctx, tr, target, false, x + pad, Gfx.textY(ty, ROW), hunting ? Gfx.lighten(accent, 40) : 0xFF8A93A8);
        ty += ROW;
        Gfx.text(ctx, tr, hint, false, x + pad, Gfx.textY(ty, ROW), 0xFF6F7890);
    }

    // ------------------------------------------------------------------ target marker
    private static void drawMarker(class_332 ctx, class_310 mc, ElytraHunterClient e) {
        class_742 t = e.getTarget();
        if (!HunterConfig.enabled || !e.isActive() || t == null) return;
        if (e.curTarget == null || e.prevTarget == null || e.curEye == null || e.prevEye == null) return;

        // interpolate between the last two ticks (same idea as vanilla partial ticks)
        double a = class_3532.method_15350((System.nanoTime() - e.tickEndNanos) / 50_000_000.0, 0.0, 1.0);
        class_243 eye = lerp(e.prevEye, e.curEye, a);
        class_243 tp = lerp(e.prevTarget, e.curTarget, a);
        float yaw = e.prevYaw + class_3532.method_15393(e.curYaw - e.prevYaw) * (float) a;
        float pitch = e.prevPitch + (e.curPitch - e.prevPitch) * (float) a;

        // camera basis (Minecraft: yaw 0 = +Z, pitch > 0 = looking down)
        double yr = Math.toRadians(yaw);
        double pr = Math.toRadians(pitch);
        double fx = -Math.sin(yr) * Math.cos(pr);
        double fy = -Math.sin(pr);
        double fz = Math.cos(yr) * Math.cos(pr);
        double rx = -Math.cos(yr);
        double rz = -Math.sin(yr);
        // up = right x forward (right.y == 0)
        double ux = -rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy;

        double dx = tp.field_1352 - eye.field_1352;
        double dy = tp.field_1351 - eye.field_1351;
        double dz = tp.field_1350 - eye.field_1350;
        double zc = dx * fx + dy * fy + dz * fz;
        if (zc < 0.5) return; // behind the camera / too close to project
        double xc = dx * rx + dz * rz;
        double yc = dx * ux + dy * uy + dz * uz;

        int sw = mc.method_22683().method_4486();
        int sh = mc.method_22683().method_4502();
        double fov = mc.field_1690.method_41808().method_41753();
        double f = 1.0 / Math.tan(Math.toRadians(fov) / 2.0);
        double aspect = (double) sw / (double) sh;

        double sx = sw / 2.0 + (xc / zc) * f / aspect * (sw / 2.0);
        double sy = sh / 2.0 - (yc / zc) * f * (sh / 2.0);

        // square size follows the target's on-screen height
        double heightPx = (t.method_17682() / zc) * f * (sh / 2.0);
        double r = class_3532.method_15350(heightPx * 0.62, 11.0, 55.0);

        double ang = (System.currentTimeMillis() % 2400L) / 2400.0 * Math.PI * 2.0;
        double[] cx = new double[4];
        double[] cy = new double[4];
        for (int k = 0; k < 4; k++) {
            double ak = ang + Math.PI / 4.0 + k * Math.PI / 2.0;
            cx[k] = sx + Math.cos(ak) * r;
            cy[k] = sy + Math.sin(ak) * r;
        }
        for (int k = 0; k < 4; k++) {
            int n = (k + 1) % 4;
            line(ctx, cx[k], cy[k], cx[n], cy[n], GLOW, 1);   // glow
        }
        for (int k = 0; k < 4; k++) {
            int n = (k + 1) % 4;
            line(ctx, cx[k], cy[k], cx[n], cy[n], NEON, 0);   // core
        }

        // center dot
        int px = (int) Math.round(sx);
        int py = (int) Math.round(sy);
        ctx.method_25294(px - 3, py - 3, px + 4, py + 4, GLOW);
        ctx.method_25294(px - 1, py - 1, px + 2, py + 2, CORE);

        // small label under the square
        String label = t.method_5477().getString() + "  " + (int) mc.field_1724.method_5739(t) + "m";
        int lw = mc.field_1772.method_27525(Fx.t(label));
        ctx.method_51439(mc.field_1772, Fx.t(label), px - lw / 2, (int) (sy + r + 5), NEON_SOFT, true);
    }

    private static class_243 lerp(class_243 a, class_243 b, double t) {
        return new class_243(a.field_1352 + (b.field_1352 - a.field_1352) * t, a.field_1351 + (b.field_1351 - a.field_1351) * t, a.field_1350 + (b.field_1350 - a.field_1350) * t);
    }

    /** Pixel line built from small fills; half = 0 -> 1px, half = 1 -> 3px wide. */
    static void line(class_332 ctx, double x1, double y1, double x2, double y2, int color, int half) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        int n = (int) Math.max(1.0, Math.ceil(Math.max(Math.abs(dx), Math.abs(dy))));
        for (int i = 0; i <= n; i++) {
            int x = (int) Math.round(x1 + dx * i / n);
            int y = (int) Math.round(y1 + dy * i / n);
            ctx.method_25294(x - half, y - half, x + half + 1, y + half + 1, color);
        }
    }

    /** Hollow neon rectangle (glow + core). */
    static void frame(class_332 ctx, int x1, int y1, int x2, int y2) {
        ctx.method_25294(x1 - 2, y1 - 2, x2 + 2, y1 + 1, GLOW_FAINT);
        ctx.method_25294(x1 - 2, y2 - 1, x2 + 2, y2 + 2, GLOW_FAINT);
        ctx.method_25294(x1 - 2, y1 - 2, x1 + 1, y2 + 2, GLOW_FAINT);
        ctx.method_25294(x2 - 1, y1 - 2, x2 + 2, y2 + 2, GLOW_FAINT);
        ctx.method_25294(x1 - 1, y1 - 1, x2 + 1, y1 + 1, GLOW);
        ctx.method_25294(x1 - 1, y2 - 1, x2 + 1, y2 + 1, GLOW);
        ctx.method_25294(x1 - 1, y1 - 1, x1 + 1, y2 + 1, GLOW);
        ctx.method_25294(x2 - 1, y1 - 1, x2 + 1, y2 + 1, GLOW);
        ctx.method_25294(x1, y1, x2, y1 + 1, NEON);
        ctx.method_25294(x1, y2 - 1, x2, y2, NEON);
        ctx.method_25294(x1, y1, x1 + 1, y2, NEON);
        ctx.method_25294(x2 - 1, y1, x2, y2, NEON);
    }
}
