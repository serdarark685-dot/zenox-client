package com.elytrahunter;

import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;

/**
 * LWJGL NanoVG renderer for the 67-style ClickGUI.
 * Loads the bundled Outfit TTF fonts directly into NanoVG and preserves OpenGL state around frames.
 */
final class Nvg {

    private static long vg;
    private static boolean initAttempted;
    private static ByteBuffer regularFontBuf;
    private static ByteBuffer boldFontBuf;
    private static int fontRegular = -1;
    private static int fontBold = -1;

    private static final NVGColor C1 = NVGColor.create();
    private static final NVGColor C2 = NVGColor.create();
    private static final NVGPaint PAINT = NVGPaint.create();

    // Saved GL state
    private static int savedProgram;
    private static int savedVao;
    private static int savedArrayBuf;
    private static int savedElementBuf;
    private static int savedActiveTex;
    private static boolean savedBlend;
    private static boolean savedCull;
    private static boolean savedDepth;
    private static boolean savedScissor;

    private Nvg() {}

    static boolean init() {
        if (vg != 0L) return true;
        if (initAttempted) return false;
        initAttempted = true;
        try {
            vg = NanoVGGL3.nvgCreate(NanoVGGL3.NVG_ANTIALIAS | NanoVGGL3.NVG_STENCIL_STROKES);
            if (vg == 0L) return false;
            regularFontBuf = loadResource("/assets/elytrahunter/font/outfit_regular.ttf");
            boldFontBuf = loadResource("/assets/elytrahunter/font/outfit_bold.ttf");
            if (regularFontBuf != null) {
                fontRegular = NanoVG.nvgCreateFontMem(vg, "regular", regularFontBuf, false);
            }
            if (boldFontBuf != null) {
                fontBold = NanoVG.nvgCreateFontMem(vg, "bold", boldFontBuf, false);
            }
            return true;
        } catch (Throwable t) {
            vg = 0L;
            return false;
        }
    }

    private static ByteBuffer loadResource(String path) {
        try (InputStream in = Nvg.class.getResourceAsStream(path)) {
            if (in == null) return null;
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) >= 0) {
                out.write(buf, 0, n);
            }
            byte[] bytes = out.toByteArray();
            ByteBuffer bb = MemoryUtil.memAlloc(bytes.length);
            bb.put(bytes).flip();
            return bb;
        } catch (Throwable t) {
            return null;
        }
    }

    static void beginFrame(float width, float height, float pixelRatio) {
        if (vg == 0L) return;
        saveGlState();
        NanoVG.nvgBeginFrame(vg, width, height, pixelRatio);
    }

    static void endFrame() {
        if (vg == 0L) return;
        NanoVG.nvgEndFrame(vg);
        restoreGlState();
    }

    private static void saveGlState() {
        savedProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        savedVao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        savedArrayBuf = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        savedElementBuf = GL11.glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING);
        savedActiveTex = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        savedBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        savedCull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        savedDepth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        savedScissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
    }

    private static void restoreGlState() {
        GL20.glUseProgram(savedProgram);
        GL30.glBindVertexArray(savedVao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, savedArrayBuf);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, savedElementBuf);
        GL13.glActiveTexture(savedActiveTex);
        setCap(GL11.GL_BLEND, savedBlend);
        setCap(GL11.GL_CULL_FACE, savedCull);
        setCap(GL11.GL_DEPTH_TEST, savedDepth);
        setCap(GL11.GL_SCISSOR_TEST, savedScissor);
    }

    private static void setCap(int cap, boolean on) {
        if (on) GL11.glEnable(cap);
        else GL11.glDisable(cap);
    }

    static NVGColor color(int argb, NVGColor dst) {
        float a = ((argb >>> 24) & 0xFF) / 255.0f;
        float r = ((argb >>> 16) & 0xFF) / 255.0f;
        float g = ((argb >>> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        return NanoVG.nvgRGBAf(r, g, b, a, dst);
    }

    static void rrect(float x, float y, float w, float h, float r, int argb) {
        if (vg == 0L || (argb >>> 24) == 0) return;
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, x, y, w, h, r);
        NanoVG.nvgFillColor(vg, color(argb, C1));
        NanoVG.nvgFill(vg);
    }

    static void rrectStroke(float x, float y, float w, float h, float r, float strokeW, int argb) {
        if (vg == 0L || (argb >>> 24) == 0) return;
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, x, y, w, h, r);
        NanoVG.nvgStrokeWidth(vg, strokeW);
        NanoVG.nvgStrokeColor(vg, color(argb, C1));
        NanoVG.nvgStroke(vg);
    }

    static void rrectHGrad(float x, float y, float w, float h, float r, int leftArgb, int rightArgb) {
        if (vg == 0L) return;
        NanoVG.nvgLinearGradient(vg, x, y, x + w, y, color(leftArgb, C1), color(rightArgb, C2), PAINT);
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, x, y, w, h, r);
        NanoVG.nvgFillPaint(vg, PAINT);
        NanoVG.nvgFill(vg);
    }

    static void circle(float cx, float cy, float r, int argb) {
        if (vg == 0L) return;
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgCircle(vg, cx, cy, r);
        NanoVG.nvgFillColor(vg, color(argb, C1));
        NanoVG.nvgFill(vg);
    }

    static void line(float x1, float y1, float x2, float y2, float w, int argb) {
        if (vg == 0L) return;
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgMoveTo(vg, x1, y1);
        NanoVG.nvgLineTo(vg, x2, y2);
        NanoVG.nvgStrokeWidth(vg, w);
        NanoVG.nvgStrokeColor(vg, color(argb, C1));
        NanoVG.nvgStroke(vg);
    }

    static void scissor(float x, float y, float w, float h) {
        if (vg == 0L) return;
        NanoVG.nvgScissor(vg, x, y, w, h);
    }

    static void resetScissor() {
        if (vg == 0L) return;
        NanoVG.nvgResetScissor(vg);
    }

    static void text(String s, float x, float y, float size, boolean bold, int argb) {
        if (vg == 0L || s == null || s.isEmpty()) return;
        int f = (bold && fontBold >= 0) ? fontBold : fontRegular;
        if (f >= 0) NanoVG.nvgFontFaceId(vg, f);
        NanoVG.nvgFontSize(vg, size);
        NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
        NanoVG.nvgFillColor(vg, color(argb, C1));
        NanoVG.nvgText(vg, x, y, s);
    }

    static void textCenter(String s, float cx, float cy, float size, boolean bold, int argb) {
        if (vg == 0L || s == null || s.isEmpty()) return;
        int f = (bold && fontBold >= 0) ? fontBold : fontRegular;
        if (f >= 0) NanoVG.nvgFontFaceId(vg, f);
        NanoVG.nvgFontSize(vg, size);
        NanoVG.nvgTextAlign(vg, NanoVG.NVG_ALIGN_CENTER | NanoVG.NVG_ALIGN_MIDDLE);
        NanoVG.nvgFillColor(vg, color(argb, C1));
        NanoVG.nvgText(vg, cx, cy, s);
    }

    static float textWidth(String s, float size, boolean bold) {
        if (vg == 0L || s == null || s.isEmpty()) return 0f;
        int f = (bold && fontBold >= 0) ? fontBold : fontRegular;
        if (f >= 0) NanoVG.nvgFontFaceId(vg, f);
        NanoVG.nvgFontSize(vg, size);
        float[] bounds = new float[4];
        return NanoVG.nvgTextBounds(vg, 0, 0, s, bounds);
    }

    static String trimToWidth(String s, float maxW, float size, boolean bold) {
        if (s == null || s.isEmpty()) return "";
        if (textWidth(s, size, bold) <= maxW) return s;
        String ell = "..";
        int hi = s.length();
        while (hi > 0 && textWidth(s.substring(0, hi) + ell, size, bold) > maxW) {
            hi--;
        }
        return hi <= 0 ? "" : s.substring(0, hi) + ell;
    }
}
