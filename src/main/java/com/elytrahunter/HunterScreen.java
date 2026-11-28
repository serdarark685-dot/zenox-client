package com.elytrahunter;

import com.elytrahunter.Modules.Cycle;
import com.elytrahunter.Modules.Module;
import com.elytrahunter.Modules.Setting;
import com.elytrahunter.Modules.Slider;
import com.elytrahunter.Modules.Switch;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * ClickGUI (Right Shift): translucent rounded panels, drawn at real screen resolution (see Gfx).
 *
 *  - Modules tab: one panel per category. Drag a header to move a panel, click the chevron to fold it.
 *    Left click a module = on / off, right click = show / hide its settings. Mouse wheel scrolls tall panels.
 *  - Tema tab: accent colour (hue bar, presets, rainbow), panel opacity and UI scale.
 *  - The side tab on the left is clickable too.
 *
 * Mouse buttons and the cursor are polled with GLFW inside render(), so no vanilla widgets or input signatures
 * are needed. Everything is laid out in "virtual pixels" (1080p-equivalent), see Gfx.k().
 */
public class HunterScreen extends Screen {

    private static final int HEAD_H = 38;
    private static final int MOD_H = 30;
    private static final int SW_H = 28;
    private static final int SL_H = 38;
    private static final int GAP = 16;
    private static final int RAD = 12;
    private static final int PW_MIN = 210;
    private static final int BAR_W = 250;
    private static final int BAR_H = 44;

    private static final int TEXT = 0xFFDDE2F0;
    private static final int TEXT_DIM = 0xFF8A93A8;

    private static final int[] PRESET_HUE = {215, 265, 330, 0, 28, 130, 175, 0};
    private static final int[] PRESET_SAT = {80, 70, 70, 80, 85, 70, 75, 0};

    private int tab;   // 0 = modules, 1 = theme

    private final int count = Modules.CATEGORIES.length;
    private final int[] px = new int[count];
    private final int[] py = new int[count];
    private final int[] pw = new int[count];
    private final int[] scroll = new int[count];
    private final boolean[] collapsed = new boolean[count];
    private final List<Integer> order = new ArrayList<>();

    private boolean lastL;
    private boolean lastR;
    private boolean lastShift = true;   // the opening key press is still down
    private boolean closeRequested;
    private int dragPanel = -1;
    private int dragDX;
    private int dragDY;
    private Slider activeSlider;
    private int sliderX;
    private int sliderW;
    private boolean hueDrag;
    private int hueX;
    private int hueW;
    private int pendingUi;

    private int vw;
    private int vh;
    private TextRenderer tr;

    // theme page widgets
    private final Switch rainbowSwitch = new Switch("RGB (g\u00f6kku\u015fa\u011f\u0131)",
            () -> HunterConfig.rgb, () -> HunterConfig.rgb = !HunterConfig.rgb);
    private final Slider satSlider = new Slider("Doygunluk", 0, 100,
            () -> HunterConfig.themeSat, v -> HunterConfig.themeSat = v, v -> v + "%");
    private final Slider alphaSlider = new Slider("Panel \u015feffafl\u0131\u011f\u0131", 30, 100,
            () -> HunterConfig.panelAlpha, v -> HunterConfig.panelAlpha = v, v -> v + "%");
    private final Slider scaleSlider = new Slider("Aray\u00fcz \u00f6l\u00e7e\u011fi", 60, 160,
            () -> pendingUi, v -> pendingUi = v, v -> v + "%");

    public HunterScreen() {
        super(Text.literal("Zenox Client"));
    }

    // ------------------------------------------------------------------ layout
    @Override
    protected void init() {
        MinecraftClient mc = MinecraftClient.getInstance();
        tr = mc.textRenderer;
        pendingUi = HunterConfig.uiScale;
        vw = Gfx.virtualWidth(mc);
        vh = Gfx.virtualHeight(mc);
        order.clear();
        int total = (count - 1) * GAP;
        for (int i = 0; i < count; i++) {
            pw[i] = computeWidth(i);
            total += pw[i];
        }
        int startX = Math.max(300, vw / 2 - total / 2);   // stay clear of the side tab
        if (startX + total > vw - 8) {
            startX = Math.max(8, vw - total - 8);
        }
        int cursor = startX;
        for (int i = 0; i < count; i++) {
            order.add(i);
            px[i] = HunterConfig.panelX[i] >= 0 ? HunterConfig.panelX[i] : cursor;
            py[i] = HunterConfig.panelY[i] >= 0 ? HunterConfig.panelY[i] : 40;
            cursor += pw[i] + GAP;
            px[i] = Math.max(0, Math.min(px[i], Math.max(0, vw - pw[i])));
            py[i] = Math.max(0, Math.min(py[i], Math.max(0, vh - HEAD_H - 20)));
        }
    }

    /** Width a panel needs so that no name / value text of its rows can overlap. */
    private int computeWidth(int cat) {
        int w = PW_MIN;
        for (Module m : Modules.ALL) {
            if (m.category != cat) continue;
            w = Math.max(w, Gfx.width(tr, m.name, false) + 70);
            for (Setting s : m.settings) {
                int need = Gfx.width(tr, s.name, false) + 28 + 16 + 30;
                if (s instanceof Switch) {
                    need += 40;
                } else if (s instanceof Cycle) {
                    need += Math.max(70, Gfx.width(tr, ((Cycle) s).text.get(), false));
                } else if (s instanceof Slider) {
                    Slider sl = (Slider) s;
                    need += Math.max(Gfx.width(tr, sl.text.apply(sl.min), false), Gfx.width(tr, sl.text.apply(sl.max), false));
                }
                w = Math.max(w, need);
            }
        }
        return w;
    }

    private static int settingHeight(Setting s) {
        return s instanceof Slider ? SL_H : SW_H;
    }

    private int contentHeight(int cat) {
        int h = 0;
        for (Module m : Modules.ALL) {
            if (m.category != cat) continue;
            h += MOD_H;
            if (m.open) {
                for (Setting s : m.settings) h += settingHeight(s);
            }
        }
        return h;
    }

    private int panelHeight(int cat, int y) {
        if (collapsed[cat]) return HEAD_H;
        int full = HEAD_H + contentHeight(cat) + 12;
        int maxH = Math.max(HEAD_H + 150, vh - y - BAR_H - 40);
        return Math.min(full, maxH);
    }

    // ------------------------------------------------------------------ frame
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta); // vanilla dim / blur background
        MinecraftClient mc = MinecraftClient.getInstance();
        tr = mc.textRenderer;
        HunterHud.updateColors();
        vw = Gfx.virtualWidth(mc);
        vh = Gfx.virtualHeight(mc);

        // cursor in virtual pixels
        long win = mc.getWindow().getHandle();
        double[] cx = new double[1];
        double[] cy = new double[1];
        GLFW.glfwGetCursorPos(win, cx, cy);
        int[] ww = new int[1];
        int[] wh = new int[1];
        GLFW.glfwGetWindowSize(win, ww, wh);
        double k = Gfx.k(mc);
        int vmx = (int) (cx[0] * mc.getWindow().getWidth() / Math.max(1, ww[0]) / k);
        int vmy = (int) (cy[0] * mc.getWindow().getHeight() / Math.max(1, wh[0]) / k);

        boolean left = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean shift = GLFW.glfwGetKey(win, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        boolean lEdge = left && !lastL;
        boolean rEdge = right && !lastR;
        if (shift && !lastShift) closeRequested = true;
        lastL = left;
        lastR = right;
        lastShift = shift;

        // a slider / hue bar keeps following the cursor while the button is held
        if (activeSlider != null) {
            if (left) {
                applySlider(vmx);
            } else {
                if (activeSlider == scaleSlider) commitUiScale();
                activeSlider = null;
            }
        }
        if (hueDrag) {
            if (left) {
                setHue(vmx);
            } else {
                hueDrag = false;
            }
        }

        Gfx.begin(ctx, mc);
        try {
            int accent = HunterHud.NEON;
            boolean sideHit = false;
            if (HunterConfig.showPanel) {
                HunterHud.drawSideInner(ctx, mc, vmx, vmy, true);
                Module sm = HunterHud.sideModuleAt(vmx, vmy);
                sideHit = sm != null;
                if (lEdge && sm != null) sm.toggle.run();
            }

            int barX = vw / 2 - BAR_W / 2;
            int barY = vh - BAR_H - 26;
            boolean barHit = vmx >= barX && vmx < barX + BAR_W && vmy >= barY && vmy < barY + BAR_H;
            if (lEdge && barHit) {
                tab = vmx < barX + BAR_W / 2 ? 0 : 1;
            }

            if (tab == 0) {
                drawPanels(ctx, vmx, vmy, lEdge, rEdge, left, accent, sideHit || barHit);
            } else {
                drawTheme(ctx, vmx, vmy, lEdge, accent, barHit);
            }
            drawBar(ctx, barX, barY, accent);
        } finally {
            Gfx.end(ctx);
        }
    }

    @Override
    public void tick() {
        if (closeRequested) {
            closeRequested = false;
            this.close();
        }
    }

    private void applySlider(int vmx) {
        double f = Math.max(0.0, Math.min(1.0, (vmx - sliderX) / (double) sliderW));
        int v = activeSlider.min + (int) Math.round(f * (activeSlider.max - activeSlider.min));
        if (v != activeSlider.get.getAsInt()) {
            activeSlider.set.accept(v);
        }
    }

    private void commitUiScale() {
        for (int i = 0; i < count; i++) {
            HunterConfig.panelX[i] = -1;
            HunterConfig.panelY[i] = -1;
        }
        HunterConfig.uiScale = pendingUi;
        init();
    }

    private void setHue(int vmx) {
        double f = Math.max(0.0, Math.min(1.0, (vmx - hueX) / (double) hueW));
        HunterConfig.themeHue = (int) Math.round(f * 360.0);
        HunterConfig.rgb = false;
    }

    // ------------------------------------------------------------------ modules tab
    private void drawPanels(DrawContext ctx, int vmx, int vmy, boolean lEdge, boolean rEdge, boolean left,
                            int accent, boolean blocked) {
        // topmost panel under the cursor
        int hot = -1;
        for (int k = order.size() - 1; k >= 0; k--) {
            int i = order.get(k);
            int h = panelHeight(i, py[i]);
            if (vmx >= px[i] && vmx < px[i] + pw[i] && vmy >= py[i] && vmy < py[i] + h) {
                hot = i;
                break;
            }
        }

        // header: chevron folds, anywhere else drags
        if (lEdge && hot >= 0 && !blocked && vmy < py[hot] + HEAD_H) {
            if (vmx >= px[hot] + pw[hot] - 44) {
                collapsed[hot] = !collapsed[hot];
            } else {
                dragPanel = hot;
                dragDX = vmx - px[hot];
                dragDY = vmy - py[hot];
            }
            order.remove(Integer.valueOf(hot));
            order.add(hot);
        }
        if (dragPanel >= 0) {
            if (left) {
                px[dragPanel] = Math.max(0, Math.min(vmx - dragDX, Math.max(0, vw - pw[dragPanel])));
                py[dragPanel] = Math.max(0, Math.min(vmy - dragDY, Math.max(0, vh - HEAD_H - 20)));
            } else {
                HunterConfig.panelX[dragPanel] = px[dragPanel];
                HunterConfig.panelY[dragPanel] = py[dragPanel];
                dragPanel = -1;
            }
        }

        boolean allowClicks = dragPanel < 0 && !blocked;
        for (int k = 0; k < order.size(); k++) {
            int i = order.get(k);
            drawPanel(ctx, i, vmx, vmy, allowClicks && hot == i, lEdge, rEdge, accent);
        }
    }

    private void drawPanel(DrawContext ctx, int cat, int vmx, int vmy, boolean active,
                           boolean lEdge, boolean rEdge, int accent) {
        int x = px[cat];
        int y = py[cat];
        int w = pw[cat];
        int h = panelHeight(cat, y);
        int alpha = HunterConfig.panelAlpha * 255 / 100;

        Gfx.rrect(ctx, x - 1, y - 1, w + 2, h + 2, RAD + 1, 0x1EFFFFFF);
        Gfx.rrect(ctx, x, y, w, h, RAD, Gfx.withAlpha(0x10141E, alpha));
        Gfx.rrect(ctx, x + 12, y + 5, w - 24, 2, 1, Gfx.withAlpha(accent, 210));
        Gfx.rrect(ctx, x + 1, y + HEAD_H - 1, w - 2, 1, 0, 0x18FFFFFF);
        Gfx.text(ctx, tr, Modules.CATEGORIES[cat], true, x + 16, Gfx.textY(y, HEAD_H), 0xFFFFFFFF);
        drawChevron(ctx, x + w - 24, y + HEAD_H / 2, !collapsed[cat], TEXT_DIM);
        if (collapsed[cat]) return;

        int bodyTop = y + HEAD_H;
        int bodyBot = y + h - 8;
        int content = contentHeight(cat);
        int maxScroll = Math.max(0, content - (bodyBot - bodyTop));
        scroll[cat] = Math.max(0, Math.min(scroll[cat], maxScroll));
        boolean inBody = active && vmx >= x && vmx < x + w && vmy >= bodyTop && vmy < bodyBot;

        int yy = bodyTop - scroll[cat];
        for (Module m : Modules.ALL) {
            if (m.category != cat) continue;
            if (yy >= bodyTop && yy + MOD_H <= bodyBot) {
                boolean hover = inBody && vmy >= yy && vmy < yy + MOD_H;
                drawModuleRow(ctx, m, x, yy, w, hover, accent);
                if (hover) {
                    if (lEdge) {
                        m.toggle.run();
                    } else if (rEdge && !m.settings.isEmpty()) {
                        m.open = !m.open;
                    }
                }
            }
            yy += MOD_H;
            if (!m.open) continue;
            for (Setting s : m.settings) {
                int sh = settingHeight(s);
                if (yy >= bodyTop && yy + sh <= bodyBot) {
                    boolean hover = inBody && vmy >= yy && vmy < yy + sh;
                    drawSetting(ctx, s, x + 8, yy, w - 16, hover, lEdge, accent, vmx);
                }
                yy += sh;
            }
        }
        if (maxScroll > 0) {
            // slim scroll indicator
            int trackH = bodyBot - bodyTop;
            int barH = Math.max(24, trackH * trackH / (content + 1));
            int barY = bodyTop + (int) ((trackH - barH) * (scroll[cat] / (double) maxScroll));
            Gfx.rrect(ctx, x + w - 5, barY, 3, barH, 1, 0x40FFFFFF);
        }
    }

    private void drawModuleRow(DrawContext ctx, Module m, int x, int y, int w, boolean hover, int accent) {
        boolean on = m.on.getAsBoolean();
        int rx = x + 8;
        int rw = w - 16;
        int rh = MOD_H - 4;
        int fg = TEXT;
        if (on) {
            int fill = hover ? Gfx.withAlpha(Gfx.lighten(accent, 12), 0xA8) : 0x302B3442;
            Gfx.rrect(ctx, rx, y, rw, rh, 8, fill);
            Gfx.rrect(ctx, rx, y + 5, 3, rh - 10, 2, accent);
            fg = 0xFFFFFFFF;
        } else if (hover) {
            Gfx.rrect(ctx, rx, y, rw, rh, 8, 0x16FFFFFF);
        }
        Gfx.text(ctx, tr, m.name, false, rx + 14, Gfx.textY(y, rh), fg);
        int statusX = rx + rw - (m.settings.isEmpty() ? 15 : 30);
        Gfx.rrect(ctx, statusX, y + rh / 2 - 3, 6, 6, 3,
                on ? accent : 0x556B7282);
        if (!m.settings.isEmpty()) {
            drawChevron(ctx, rx + rw - 16, y + rh / 2, m.open, on ? fg : TEXT_DIM);
        }
    }

    /** One setting row (Switch / Cycle / Slider) inside the rectangle x, y, w. */
    private void drawSetting(DrawContext ctx, Setting s, int x, int y, int w, boolean hover,
                             boolean lEdge, int accent, int vmx) {
        int h = settingHeight(s);
        if (hover && !(s instanceof Slider)) {
            Gfx.rrect(ctx, x, y, w, h - 2, 7, 0x12FFFFFF);
        }
        if (s instanceof Switch) {
            Switch sw = (Switch) s;
            boolean on = sw.get.getAsBoolean();
            Gfx.text(ctx, tr, s.name, false, x + 14, Gfx.textY(y, h - 2), on ? 0xFFFFFFFF : TEXT);
            int pillW = 34;
            int pillH = 18;
            int pxl = x + w - 14 - pillW;
            int pyl = y + (h - 2 - pillH) / 2;
            Gfx.rrect(ctx, pxl, pyl, pillW, pillH, 9, on ? accent : 0x44FFFFFF);
            Gfx.rrect(ctx, on ? pxl + pillW - 16 : pxl + 2, pyl + 2, 14, 14, 7, 0xFFFFFFFF);
            if (hover && lEdge) sw.flip.run();
        } else if (s instanceof Cycle) {
            Cycle cy = (Cycle) s;
            Gfx.text(ctx, tr, s.name, false, x + 14, Gfx.textY(y, h - 2), TEXT);
            String v = cy.text.get();
            int vwid = Gfx.width(tr, v, false);
            Gfx.text(ctx, tr, v, false, x + w - 14 - vwid, Gfx.textY(y, h - 2), Gfx.lighten(accent, 45));
            if (hover && lEdge) cy.next.run();
        } else if (s instanceof Slider) {
            Slider sl = (Slider) s;
            int trackX = x + 14;
            int trackW = w - 28;
            int trackY = y + h - 13;
            Gfx.text(ctx, tr, s.name, false, x + 14, Gfx.textY(y, 22), TEXT);
            String v = sl.text.apply(sl.get.getAsInt());
            int vwid = Gfx.width(tr, v, false);
            Gfx.text(ctx, tr, v, false, x + w - 14 - vwid, Gfx.textY(y, 22), Gfx.lighten(accent, 45));
            Gfx.rrect(ctx, trackX, trackY, trackW, 5, 2, 0x2EFFFFFF);
            int fw = (int) Math.round(sl.fraction() * trackW);
            if (fw > 0) Gfx.rrect(ctx, trackX, trackY, Math.max(fw, 4), 5, 2, accent);
            boolean grabbed = activeSlider == sl || hover;
            Gfx.rrect(ctx, trackX + fw - 5, trackY - 3, 10, 11, 5, grabbed ? 0xFFFFFFFF : 0xFFE3E7F2);
            if (hover && lEdge) {
                activeSlider = sl;
                sliderX = trackX;
                sliderW = trackW;
                applySlider(vmx);
            }
        }
    }

    // ------------------------------------------------------------------ theme tab
    private void drawTheme(DrawContext ctx, int vmx, int vmy, boolean lEdge, int accent, boolean blocked) {
        int w = 480;
        int h = HEAD_H + 22 + 34 + SL_H + 22 + 48 + SW_H + SL_H + SL_H + 14;
        int x = vw / 2 - w / 2;
        int y = Math.max(20, (vh - BAR_H - 40 - h) / 2);
        int alpha = HunterConfig.panelAlpha * 255 / 100;
        boolean active = !blocked;

        Gfx.rrect(ctx, x - 1, y - 1, w + 2, h + 2, RAD + 1, 0x1EFFFFFF);
        Gfx.rrect(ctx, x, y, w, h, RAD, Gfx.withAlpha(0x10141E, alpha));
        Gfx.text(ctx, tr, "TEMA", true, x + 16, Gfx.textY(y, HEAD_H), 0xFFFFFFFF);

        int yy = y + HEAD_H;
        Gfx.text(ctx, tr, "Renk", false, x + 22, Gfx.textY(yy, 22), TEXT);
        yy += 22;

        // hue bar
        hueX = x + 22;
        hueW = w - 44;
        for (int i = 0; i < hueW; i++) {
            int c = 0xFF000000 | HunterHud.hsv(i / (float) hueW, Math.max(0.35f, HunterConfig.themeSat / 100f), 1.0f);
            ctx.fill(hueX + i, yy + 2, hueX + i + 1, yy + 20, c);
        }
        if (!HunterConfig.rgb) {
            int mxp = hueX + (int) Math.round(HunterConfig.themeHue / 360.0 * hueW);
            Gfx.rrect(ctx, mxp - 3, yy - 1, 6, 24, 3, 0xFFFFFFFF);
        }
        if (active && lEdge && vmx >= hueX && vmx < hueX + hueW && vmy >= yy && vmy < yy + 22) {
            hueDrag = true;
            setHue(vmx);
        }
        yy += 34;

        drawSetting(ctx, satSlider, x + 8, yy, w - 16, active && inRow(vmx, vmy, x + 8, yy, w - 16, SL_H), lEdge, accent, vmx);
        yy += SL_H;

        Gfx.text(ctx, tr, "Haz\u0131r renkler", false, x + 22, Gfx.textY(yy, 22), TEXT);
        yy += 22;
        int sx = x + 22;
        for (int i = 0; i < PRESET_HUE.length; i++) {
            int size = 34;
            int c = 0xFF000000 | HunterHud.hsv(PRESET_HUE[i] / 360f, PRESET_SAT[i] / 100f, 1.0f);
            boolean hover = active && inRow(vmx, vmy, sx, yy, size, size);
            Gfx.rrect(ctx, sx - 2, yy - 2, size + 4, size + 4, 10, hover ? 0x66FFFFFF : 0x00FFFFFF);
            Gfx.rrect(ctx, sx, yy, size, size, 9, c);
            if (hover && lEdge) {
                HunterConfig.themeHue = PRESET_HUE[i];
                HunterConfig.themeSat = PRESET_SAT[i];
                HunterConfig.rgb = false;
            }
            sx += size + 14;
        }
        yy += 48;

        drawSetting(ctx, rainbowSwitch, x + 8, yy, w - 16, active && inRow(vmx, vmy, x + 8, yy, w - 16, SW_H), lEdge, accent, vmx);
        yy += SW_H;
        drawSetting(ctx, alphaSlider, x + 8, yy, w - 16, active && inRow(vmx, vmy, x + 8, yy, w - 16, SL_H), lEdge, accent, vmx);
        yy += SL_H;
        drawSetting(ctx, scaleSlider, x + 8, yy, w - 16, active && inRow(vmx, vmy, x + 8, yy, w - 16, SL_H), lEdge, accent, vmx);
    }

    private static boolean inRow(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ------------------------------------------------------------------ bottom bar
    private void drawBar(DrawContext ctx, int x, int y, int accent) {
        int alpha = HunterConfig.panelAlpha * 255 / 100;
        Gfx.rrect(ctx, x - 1, y - 1, BAR_W + 2, BAR_H + 2, 23, 0x1EFFFFFF);
        Gfx.rrect(ctx, x, y, BAR_W, BAR_H, 22, Gfx.withAlpha(0x10141E, Math.max(alpha, 150)));
        int half = BAR_W / 2;
        String[] names = {"Mod\u00fcller", "Tema"};
        for (int i = 0; i < 2; i++) {
            int tx = x + i * half;
            boolean on = tab == i;
            if (on) Gfx.rrect(ctx, tx + 6, y + 6, half - 12, BAR_H - 12, 16, accent);
            int wid = Gfx.width(tr, names[i], on);
            Gfx.text(ctx, tr, names[i], on, tx + (half - wid) / 2, Gfx.textY(y, BAR_H), on ? onAccentText(accent) : TEXT);
        }
    }

    // ------------------------------------------------------------------ helpers
    private static int onAccentText(int accent) {
        int r = (accent >> 16) & 0xFF;
        int g = (accent >> 8) & 0xFF;
        int b = accent & 0xFF;
        double lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
        return lum > 0.78 ? 0xFF10141E : 0xFFFFFFFF;
    }

    /** Small chevron: down when open, right when closed (crisp, drawn with 2x2 virtual pixels). */
    private static void drawChevron(DrawContext ctx, int cx, int cy, boolean open, int color) {
        for (int i = 0; i < 6; i++) {
            if (open) {
                ctx.fill(cx - 6 + i, cy - 3 + i, cx - 4 + i, cy - 1 + i, color);
                ctx.fill(cx + 4 - i, cy - 3 + i, cx + 6 - i, cy - 1 + i, color);
            } else {
                ctx.fill(cx - 3 + i, cy - 6 + i, cx - 1 + i, cy - 4 + i, color);
                ctx.fill(cx - 3 + i, cy + 4 - i, cx - 1 + i, cy + 6 - i, color);
            }
        }
    }

    // ------------------------------------------------------------------ input / screen basics
    /** Mouse wheel scrolls the panel under the cursor (no @Override: ignored if the signature differs). */
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        MinecraftClient mc = MinecraftClient.getInstance();
        double f = mc.getWindow().getScaleFactor() / Gfx.k(mc);
        double vmx = mouseX * f;
        double vmy = mouseY * f;
        if (tab != 0) return false;
        for (int k = order.size() - 1; k >= 0; k--) {
            int i = order.get(k);
            int h = panelHeight(i, py[i]);
            if (vmx >= px[i] && vmx < px[i] + pw[i] && vmy >= py[i] && vmy < py[i] + h) {
                scroll[i] -= (int) Math.round(verticalAmount * 42.0);
                return true;
            }
        }
        return false;
    }

    @Override
    public void removed() {
        for (int i = 0; i < count; i++) {
            HunterConfig.panelX[i] = px[i];
            HunterConfig.panelY[i] = py[i];
        }
        HunterConfig.uiScale = pendingUi;
        HunterConfig.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
