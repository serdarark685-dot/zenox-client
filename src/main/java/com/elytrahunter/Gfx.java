package com.elytrahunter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

/**
 * Resolution-independent 2D drawing for the ClickGUI and side tab.
 *
 * The vanilla GUI is drawn in "GUI pixels" that are 2-4 screen pixels big, which is what makes shapes and text look
 * blocky. Between begin() and end() the matrix is scaled back so that 1 unit = 1 "virtual pixel" of a 1080p screen
 * (k real pixels), so rounded corners and the TTF text are rasterised at the real screen resolution.
 */
final class Gfx {

    private Gfx() {}

    /** Real pixels per virtual pixel: window height / 1080 times the user's UI scale. */
    static double k(MinecraftClient mc) {
        return Math.max(0.5, mc.getWindow().getFramebufferHeight() / 1080.0 * HunterConfig.uiScale / 100.0);
    }

    static int virtualWidth(MinecraftClient mc) {
        return (int) (mc.getWindow().getFramebufferWidth() / k(mc));
    }

    static int virtualHeight(MinecraftClient mc) {
        return (int) (mc.getWindow().getFramebufferHeight() / k(mc));
    }

    static void begin(DrawContext ctx, MinecraftClient mc) {
        float f = (float) (k(mc) / mc.getWindow().getScaleFactor());
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(f, f);
    }

    static void end(DrawContext ctx) {
        ctx.getMatrices().popMatrix();
    }

    // ------------------------------------------------------------------ colours
    static int withAlpha(int rgb, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0x00FFFFFF);
    }

    static int mulAlpha(int argb, double f) {
        int a = (int) Math.round((argb >>> 24) * f);
        return (Math.max(0, Math.min(255, a)) << 24) | (argb & 0x00FFFFFF);
    }

    static int lighten(int argb, int amount) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        r += (255 - r) * amount / 100;
        g += (255 - g) * amount / 100;
        b += (255 - b) * amount / 100;
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------------ shapes
    /** Filled rounded rectangle with anti-aliased corners. */
    static void rrect(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0 || (color >>> 24) == 0) {
            ctx.fill(x, y, x + w, y + h, color);
            return;
        }
        ctx.fill(x, y + r, x + w, y + h - r, color);
        int a = color >>> 24;
        int rgb = color & 0x00FFFFFF;
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            double inset = r - Math.sqrt(r * (double) r - dy * dy);
            int whole = (int) Math.floor(inset);
            double frac = inset - whole;
            int edge = ((int) Math.round(a * (1.0 - frac)) << 24) | rgb;
            int x1 = x + whole + 1;
            int x2 = x + w - whole - 1;
            int yTop = y + i;
            int yBot = y + h - 1 - i;
            if (x2 > x1) {
                ctx.fill(x1, yTop, x2, yTop + 1, color);
                ctx.fill(x1, yBot, x2, yBot + 1, color);
            }
            ctx.fill(x + whole, yTop, x + whole + 1, yTop + 1, edge);
            ctx.fill(x + w - whole - 1, yTop, x + w - whole, yTop + 1, edge);
            ctx.fill(x + whole, yBot, x + whole + 1, yBot + 1, edge);
            ctx.fill(x + w - whole - 1, yBot, x + w - whole, yBot + 1, edge);
        }
    }

    // ------------------------------------------------------------------ text
    static void text(DrawContext ctx, TextRenderer tr, String s, boolean bold, int x, int y, int color) {
        ctx.drawText(tr, bold ? Fx.hb(s) : Fx.h(s), x, y, color, false);
    }

    static int width(TextRenderer tr, String s, boolean bold) {
        return tr.getWidth(bold ? Fx.hb(s) : Fx.h(s));
    }

    /** Y to pass to text() so the text sits in the vertical middle of a row (the font baseline is fixed at y + 7). */
    static int textY(int rowTop, int rowH) {
        return rowTop + rowH / 2 - 2;
    }
}
