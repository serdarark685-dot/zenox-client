package com.elytrahunter;

import com.elytrahunter.Modules.Cycle;
import com.elytrahunter.Modules.Module;
import com.elytrahunter.Modules.Setting;
import com.elytrahunter.Modules.Slider;
import com.elytrahunter.Modules.Switch;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 67-style NanoVG ClickGUI:
 *  - Dark purple/charcoal rounded window with top navigation (MODULES, HUD, CONFIGS, SETTINGS)
 *  - Left category sidebar + 2-column module grid with search bar, keybind pills, settings drawer & toggle switches
 *  - Customizable client menu keybind + per-module keybinds
 */
public class HunterScreen extends Screen {

    private static final int WIN_W = 880;
    private static final int WIN_H = 520;
    private static final int TOP_H = 56;
    private static final int SIDE_W = 176;
    private static final int CARD_H = 54;
    private static final int CARD_GAP = 12;

    private static final int[] PRESET_HUE = {328, 270, 215, 175, 130, 28, 0, 0};
    private static final int[] PRESET_SAT = {78, 72, 80, 75, 70, 85, 80, 0};

    private static final String[] TABS = {"MODULES", "HUD", "CONFIGS", "SETTINGS"};

    private int tab = 0;
    private int activeCat = 0;
    private String search = "";
    private boolean searchFocused = false;
    private int scrollY = 0;
    private int maxScrollY = 0;

    private int winX = -1;
    private int winY = -1;
    private boolean draggingWin;
    private int dragDX;
    private int dragDY;

    private Module settingsModule = null;
    private Module bindingModule = null;
    private int bindingSpecial = 0; // 0 = none, 1 = menuKey, 2 = toggleKey

    private Slider activeSlider;
    private float sliderX;
    private float sliderW;
    private boolean hueDrag;
    private float hueX;
    private float hueW;
    private int pendingUi;
    private String configStatus = "";

    private boolean lastL;
    private boolean lastR;
    private boolean lastMenuKey = true;
    private boolean closeRequested;

    private final boolean[] keyWasDown = new boolean[512];

    private int vw;
    private int vh;

    private final Switch rainbowSwitch = new Switch("RGB (G\u00f6kku\u015fa\u011f\u0131)",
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

    @Override
    protected void init() {
        MinecraftClient mc = MinecraftClient.getInstance();
        pendingUi = HunterConfig.uiScale;
        vw = Gfx.virtualWidth(mc);
        vh = Gfx.virtualHeight(mc);
        if (winX < 0 || winY < 0) {
            winX = Math.max(12, (vw - WIN_W) / 2);
            winY = Math.max(12, (vh - WIN_H) / 2);
        }
        winX = Math.max(4, Math.min(winX, Math.max(4, vw - WIN_W - 4)));
        winY = Math.max(4, Math.min(winY, Math.max(4, vh - WIN_H - 4)));
        Nvg.init();
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        MinecraftClient mc = MinecraftClient.getInstance();
        HunterHud.updateColors();
        vw = Gfx.virtualWidth(mc);
        vh = Gfx.virtualHeight(mc);

        long win = mc.getWindow().getHandle();
        double[] cx = new double[1];
        double[] cy = new double[1];
        GLFW.glfwGetCursorPos(win, cx, cy);
        int[] ww = new int[1];
        int[] wh = new int[1];
        GLFW.glfwGetWindowSize(win, ww, wh);
        double k = Gfx.k(mc);
        float vmx = (float) (cx[0] * mc.getWindow().getFramebufferWidth() / Math.max(1, ww[0]) / k);
        float vmy = (float) (cy[0] * mc.getWindow().getFramebufferHeight() / Math.max(1, wh[0]) / k);

        boolean left = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean lEdge = left && !lastL;
        boolean rEdge = right && !lastR;
        lastL = left;
        lastR = right;

        pollKeyListening(win);
        pollSearchKeys(win);

        if (bindingModule == null && bindingSpecial == 0 && !searchFocused && HunterConfig.menuKey >= 0) {
            boolean menuDown = GLFW.glfwGetKey(win, HunterConfig.menuKey) == GLFW.GLFW_PRESS;
            if (menuDown && !lastMenuKey) closeRequested = true;
            lastMenuKey = menuDown;
        }

        if (activeSlider != null) {
            if (left) {
                applySlider(vmx);
            } else {
                if (activeSlider == scaleSlider) {
                    HunterConfig.uiScale = pendingUi;
                    init();
                }
                activeSlider = null;
            }
        }
        if (hueDrag) {
            if (left) setHue(vmx);
            else hueDrag = false;
        }

        if (draggingWin) {
            if (left) {
                winX = Math.max(4, Math.min((int) vmx - dragDX, Math.max(4, vw - WIN_W - 4)));
                winY = Math.max(4, Math.min((int) vmy - dragDY, Math.max(4, vh - WIN_H - 4)));
            } else {
                draggingWin = false;
            }
        }

        if (!Nvg.init()) {
            drawFallbackText(ctx, mc);
            return;
        }

        float fbW = mc.getWindow().getFramebufferWidth();
        float fbH = mc.getWindow().getFramebufferHeight();
        float ratio = (float) k;
        Nvg.beginFrame(fbW / ratio, fbH / ratio, ratio);
        try {
            renderNvg(vmx, vmy, lEdge, rEdge);
        } finally {
            Nvg.endFrame();
        }
    }

    private void drawFallbackText(DrawContext ctx, MinecraftClient mc) {
        Gfx.begin(ctx, mc);
        try {
            Gfx.rrect(ctx, winX, winY, WIN_W, WIN_H, 14, 0xE6120E18);
            Gfx.text(ctx, mc.textRenderer, "NanoVG yuklenemedi - LWJGL NanoVG eksik", true, winX + 30, winY + 30, 0xFFFF5588);
        } finally {
            Gfx.end(ctx);
        }
    }

    private void renderNvg(float mx, float my, boolean lEdge, boolean rEdge) {
        int accent = HunterHud.NEON;
        int accentSoft = Gfx.withAlpha(accent, 42);
        int accentBorder = Gfx.withAlpha(accent, 175);
        int bgAlpha = HunterConfig.panelAlpha * 255 / 100;
        int winBg = Gfx.withAlpha(0x130E1A, Math.max(210, bgAlpha));

        // Window body & subtle glow border
        Nvg.rrect(winX - 2, winY - 2, WIN_W + 4, WIN_H + 4, 16, Gfx.withAlpha(accent, 24));
        Nvg.rrect(winX, winY, WIN_W, WIN_H, 14, winBg);
        Nvg.rrectStroke(winX, winY, WIN_W, WIN_H, 14, 1.2f, 0x24FFFFFF);

        // Faint watermark in bottom-right
        Nvg.scissor(winX, winY, WIN_W, WIN_H);
        Nvg.text("ZENOX", winX + WIN_W - 290, winY + WIN_H - 72, 92, true, 0x09FFFFFF);
        Nvg.resetScissor();

        // Top bar
        Nvg.rrect(winX, winY, WIN_W, TOP_H, 14, 0x441B1326);
        Nvg.line(winX + 1, winY + TOP_H, winX + WIN_W - 1, winY + TOP_H, 1.0f, 0x1EFFFFFF);

        // Brand logo ("ZENOX")
        Nvg.text("ZENOX", winX + 22, winY + TOP_H / 2f, 22, true, accent);

        // Top navigation tabs
        float tabX = winX + 124;
        for (int i = 0; i < TABS.length; i++) {
            float tw = Nvg.textWidth(TABS[i], 13, true) + 26;
            float tx = tabX;
            float ty = winY + 12;
            float th = TOP_H - 24;
            boolean active = tab == i;
            boolean hover = inRect(mx, my, tx, ty, tw, th);
            if (active || hover) {
                Nvg.rrect(tx, ty, tw, th, 7, active ? 0x26FFFFFF : 0x14FFFFFF);
            }
            Nvg.textCenter(TABS[i], tx + tw / 2f, ty + th / 2f, 12.5f, true, active ? 0xFFFFFFFF : 0xFF9BA0B5);
            if (active) {
                Nvg.rrect(tx + 8, winY + TOP_H - 3, tw - 16, 2.5f, 1.2f, accent);
            }
            if (lEdge && hover) {
                tab = i;
                settingsModule = null;
                searchFocused = false;
            }
            tabX += tw + 8;
        }

        // Right side: NANOVG badge + Close button
        float badgeW = 94;
        float badgeX = winX + WIN_W - badgeW - 44;
        float badgeY = winY + 14;
        Nvg.rrect(badgeX, badgeY, badgeW, 28, 7, 0x33281E36);
        Nvg.rrectStroke(badgeX, badgeY, badgeW, 28, 7, 1f, 0x22FFFFFF);
        Nvg.textCenter("NANOVG", badgeX + badgeW / 2f, badgeY + 14, 11.5f, true, 0xFFD4D8E8);

        float closeX = winX + WIN_W - 34;
        float closeY = winY + 14;
        boolean closeHover = inRect(mx, my, closeX, closeY, 24, 28);
        if (closeHover) Nvg.rrect(closeX, closeY, 24, 28, 6, 0x33FF4466);
        Nvg.textCenter("x", closeX + 12, closeY + 13.5f, 15, true, closeHover ? 0xFFFF6688 : 0xFF9BA0B5);
        if (lEdge && closeHover) {
            closeRequested = true;
            return;
        }

        // Drag window by empty top bar space
        if (lEdge && inRect(mx, my, winX, winY, WIN_W, TOP_H)
                && !closeHover && mx < badgeX && mx > tabX) {
            draggingWin = true;
            dragDX = (int) (mx - winX);
            dragDY = (int) (my - winY);
        } else if (lEdge && inRect(mx, my, winX, winY, 116, TOP_H)) {
            draggingWin = true;
            dragDX = (int) (mx - winX);
            dragDY = (int) (my - winY);
        }

        if (tab == 0) {
            renderModulesTab(mx, my, lEdge, rEdge, accent, accentSoft, accentBorder);
        } else if (tab == 1) {
            renderHudTab(mx, my, lEdge, accent);
        } else if (tab == 2) {
            renderConfigsTab(mx, my, lEdge, accent);
        } else {
            renderSettingsTab(mx, my, lEdge, accent);
        }
    }

    // ------------------------------------------------------------------ MODULES TAB
    private void renderModulesTab(float mx, float my, boolean lEdge, boolean rEdge,
                                  int accent, int accentSoft, int accentBorder) {
        // Left sidebar
        float sideX = winX;
        float sideY = winY + TOP_H;
        float sideH = WIN_H - TOP_H;
        Nvg.rrect(sideX, sideY, SIDE_W, sideH, 0, 0x320C0912);
        Nvg.line(sideX + SIDE_W, sideY, sideX + SIDE_W, sideY + sideH, 1f, 0x18FFFFFF);

        float cy = sideY + 16;
        for (int i = 0; i < Modules.CATEGORIES.length; i++) {
            float bx = sideX + 14;
            float bw = SIDE_W - 28;
            float bh = 40;
            boolean active = activeCat == i && settingsModule == null;
            boolean hover = inRect(mx, my, bx, cy, bw, bh);
            if (active) {
                Nvg.rrectHGrad(bx, cy, bw, bh, 8, accentSoft, 0x10181222);
                Nvg.rrectStroke(bx, cy, bw, bh, 8, 1.1f, accentBorder);
                Nvg.rrect(bx, cy + 8, 3, bh - 16, 1.5f, accent);
            } else if (hover) {
                Nvg.rrect(bx, cy, bw, bh, 8, 0x14FFFFFF);
            }
            // Category icon circle
            Nvg.circle(bx + 18, cy + bh / 2f, 5f, active ? accent : 0x558A93A8);
            Nvg.text(Modules.CATEGORIES[i], bx + 32, cy + bh / 2f, 12.5f, true, active ? 0xFFFFFFFF : 0xFF9EA4B8);

            if (lEdge && hover) {
                activeCat = i;
                settingsModule = null;
                scrollY = 0;
            }
            cy += bh + 8;
        }

        // Bottom sidebar status pill
        float stX = sideX + 14;
        float stY = winY + WIN_H - 50;
        float stW = SIDE_W - 28;
        Nvg.rrect(stX, stY, stW, 34, 8, 0x331B1426);
        Nvg.rrectStroke(stX, stY, stW, 34, 8, 1f, 0x1AFFFFFF);
        Nvg.circle(stX + 14, stY + 17, 3.5f, 0xFF33EE88);
        Nvg.text("ZENOX 1.3  OK", stX + 24, stY + 17, 11.5f, true, 0xFF9EA4B8);

        // Main area
        float mainX = winX + SIDE_W + 18;
        float mainY = winY + TOP_H + 14;
        float mainW = WIN_W - SIDE_W - 36;
        float mainH = WIN_H - TOP_H - 28;

        if (settingsModule != null) {
            renderModuleSettingsDrawer(settingsModule, mainX, mainY, mainW, mainH, mx, my, lEdge, accent);
            return;
        }

        // Search bar
        float sbW = 280;
        float sbH = 30;
        boolean sbHover = inRect(mx, my, mainX, mainY, sbW, sbH);
        Nvg.rrect(mainX, mainY, sbW, sbH, 8, 0x551B1426);
        Nvg.rrectStroke(mainX, mainY, sbW, sbH, 8, 1f, searchFocused ? accentBorder : 0x22FFFFFF);
        String sbText = search.isEmpty() ? (searchFocused ? "|" : "Mod\u00fcl ara...") : (search + (searchFocused ? "|" : ""));
        Nvg.text(sbText, mainX + 12, mainY + sbH / 2f, 12.5f, false, search.isEmpty() ? 0xFF7B8098 : 0xFFFFFFFF);
        if (lEdge) {
            searchFocused = sbHover;
        }

        // Filtered module list
        List<Module> list = new ArrayList<>();
        String q = search.trim().toLowerCase(Locale.ROOT);
        for (Module m : Modules.ALL) {
            if (q.isEmpty()) {
                if (m.category == activeCat) list.add(m);
            } else if (m.name.toLowerCase(Locale.ROOT).contains(q)
                    || m.description.toLowerCase(Locale.ROOT).contains(q)) {
                list.add(m);
            }
        }

        // Module counter on top-right
        String countStr = list.size() + " MODULES";
        float cw = Nvg.textWidth(countStr, 11.5f, true);
        Nvg.text(countStr, mainX + mainW - cw, mainY + sbH / 2f, 11.5f, true, 0xFF8A90A6);

        // 2-column grid
        float gridY = mainY + sbH + 14;
        float gridH = mainH - sbH - 14;
        float colW = (mainW - CARD_GAP) / 2f;
        int rows = (list.size() + 1) / 2;
        int totalH = rows * (CARD_H + CARD_GAP);
        maxScrollY = Math.max(0, totalH - (int) gridH);
        scrollY = Math.max(0, Math.min(scrollY, maxScrollY));

        Nvg.scissor(mainX - 2, gridY, mainW + 4, gridH);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int col = i % 2;
            int row = i / 2;
            float cx = mainX + col * (colW + CARD_GAP);
            float cyCard = gridY + row * (CARD_H + CARD_GAP) - scrollY;
            if (cyCard + CARD_H < gridY || cyCard > gridY + gridH) continue;

            boolean on = m.on.getAsBoolean();
            boolean cardHover = inRect(mx, my, cx, cyCard, colW, CARD_H) && inRect(mx, my, mainX, gridY, mainW, gridH);

            int cardBg = on ? 0xAA21162E : (cardHover ? 0xAA1D1628 : 0xAA171220);
            int cardBorder = on ? accentBorder : (cardHover ? 0x33FFFFFF : 0x1CFFFFFF);
            Nvg.rrect(cx, cyCard, colW, CARD_H, 9, cardBg);
            Nvg.rrectStroke(cx, cyCard, colW, CARD_H, 9, 1f, cardBorder);
            if (on) {
                Nvg.rrect(cx + 1, cyCard + 10, 3, CARD_H - 20, 1.5f, accent);
            }

            // Switch pill on far right
            float swW = 36;
            float swH = 18;
            float swX = cx + colW - swW - 12;
            float swY = cyCard + (CARD_H - swH) / 2f;
            Nvg.rrect(swX, swY, swW, swH, 9, on ? accent : 0x38FFFFFF);
            Nvg.circle(on ? (swX + swW - 9) : (swX + 9), swY + swH / 2f, 6.5f, 0xFFFFFFFF);

            // Settings button (left of switch)
            float setX = swX - 24;
            float setY = cyCard + (CARD_H - 20) / 2f;
            boolean hasSet = !m.settings.isEmpty();
            boolean setHover = hasSet && inRect(mx, my, setX, setY, 20, 20);
            if (hasSet) {
                Nvg.rrect(setX, setY, 20, 20, 5, setHover ? 0x33FFFFFF : 0x18FFFFFF);
                Nvg.textCenter("...", setX + 10, setY + 8.5f, 12, true, setHover ? 0xFFFFFFFF : 0xFFA5AAC0);
            }

            // Keybind badge (left of settings)
            String keyLabel = bindingModule == m ? "[...]" : "[" + Modules.keyName(m.keybind) + "]";
            float kbW = Math.max(38, Nvg.textWidth(keyLabel, 10f, true) + 10);
            float kbX = (hasSet ? setX : swX) - kbW - 6;
            float kbY = cyCard + (CARD_H - 18) / 2f;
            boolean kbHover = inRect(mx, my, kbX, kbY, kbW, 18);
            Nvg.rrect(kbX, kbY, kbW, 18, 4, bindingModule == m ? accentSoft : (kbHover ? 0x28FFFFFF : 0x16FFFFFF));
            Nvg.rrectStroke(kbX, kbY, kbW, 18, 4, 0.8f, bindingModule == m ? accent : 0x22FFFFFF);
            Nvg.textCenter(keyLabel, kbX + kbW / 2f, kbY + 9, 10f, true, bindingModule == m ? accent : 0xFFB0B6CA);

            // Title & description
            float textMaxW = kbX - (cx + 14) - 8;
            String title = Nvg.trimToWidth(m.name.toUpperCase(Locale.ROOT), textMaxW, 13f, true);
            String desc = Nvg.trimToWidth(m.description, textMaxW, 10.5f, false);
            Nvg.text(title, cx + 14, cyCard + 19, 13f, true, on ? 0xFFFFFFFF : 0xFFE2E5F2);
            Nvg.text(desc, cx + 14, cyCard + 37, 10.5f, false, 0xFF7D839B);

            // Interactions
            if (cardHover && lEdge) {
                if (kbHover) {
                    bindingModule = (bindingModule == m) ? null : m;
                    bindingSpecial = 0;
                    searchFocused = false;
                } else if (setHover) {
                    settingsModule = m;
                    searchFocused = false;
                } else {
                    m.toggle.run();
                    HunterConfig.save();
                }
            } else if (cardHover && rEdge && hasSet) {
                settingsModule = m;
                searchFocused = false;
            }
        }
        Nvg.resetScissor();

        if (maxScrollY > 0) {
            float barH = Math.max(24, gridH * gridH / (totalH + 1f));
            float barY = gridY + (gridH - barH) * (scrollY / (float) maxScrollY);
            Nvg.rrect(mainX + mainW + 4, barY, 3, barH, 1.5f, 0x44FFFFFF);
        }
    }

    // ------------------------------------------------------------------ MODULE SETTINGS DRAWER
    private void renderModuleSettingsDrawer(Module m, float x, float y, float w, float h,
                                            float mx, float my, boolean lEdge, int accent) {
        // Header with Back button
        float backW = 72;
        boolean backHover = inRect(mx, my, x, y, backW, 28);
        Nvg.rrect(x, y, backW, 28, 7, backHover ? 0x28FFFFFF : 0x18FFFFFF);
        Nvg.textCenter("< GER\u0130", x + backW / 2f, y + 14, 11.5f, true, 0xFFFFFFFF);
        if (lEdge && backHover) {
            settingsModule = null;
            return;
        }

        Nvg.text(m.name.toUpperCase(Locale.ROOT), x + backW + 14, y + 14, 15, true, 0xFFFFFFFF);

        // Toggle on top right
        boolean on = m.on.getAsBoolean();
        float swX = x + w - 42;
        float swY = y + 5;
        boolean swHover = inRect(mx, my, swX, swY, 38, 18);
        Nvg.rrect(swX, swY, 38, 18, 9, on ? accent : 0x38FFFFFF);
        Nvg.circle(on ? (swX + 29) : (swX + 9), swY + 9, 6.5f, 0xFFFFFFFF);
        if (lEdge && swHover) {
            m.toggle.run();
            HunterConfig.save();
        }

        float yy = y + 42;
        Nvg.rrect(x, yy, w, h - 42, 10, 0x66161120);
        Nvg.rrectStroke(x, yy, w, h - 42, 10, 1f, 0x1EFFFFFF);

        float rowX = x + 16;
        float rowW = w - 32;
        float rowY = yy + 14;

        // Keybind row inside settings
        boolean kbHover = inRect(mx, my, rowX, rowY, rowW, 32);
        Nvg.rrect(rowX, rowY, rowW, 32, 7, kbHover ? 0x18FFFFFF : 0x10FFFFFF);
        Nvg.text("Mod\u00fcl Tu\u015fu (Keybind)", rowX + 12, rowY + 16, 12.5f, false, 0xFFDDE2F0);
        String kStr = bindingModule == m ? "Tu\u015fa bas\u0131n (ESC = sil)" : Modules.keyName(m.keybind);
        float kw = Nvg.textWidth(kStr, 12f, true) + 18;
        Nvg.rrect(rowX + rowW - kw - 8, rowY + 5, kw, 22, 5, bindingModule == m ? Gfx.withAlpha(accent, 70) : 0x22FFFFFF);
        Nvg.textCenter(kStr, rowX + rowW - kw / 2f - 8, rowY + 16, 11.5f, true, bindingModule == m ? accent : 0xFFFFFFFF);
        if (lEdge && kbHover) {
            bindingModule = (bindingModule == m) ? null : m;
            bindingSpecial = 0;
        }
        rowY += 38;

        for (Setting s : m.settings) {
            if (rowY + 38 > yy + h - 46) break;
            rowY = drawNvgSetting(s, rowX, rowY, rowW, mx, my, lEdge, accent);
        }
    }

    private float drawNvgSetting(Setting s, float x, float y, float w, float mx, float my, boolean lEdge, int accent) {
        if (s instanceof Switch) {
            Switch sw = (Switch) s;
            boolean on = sw.get.getAsBoolean();
            boolean hover = inRect(mx, my, x, y, w, 32);
            Nvg.rrect(x, y, w, 32, 7, hover ? 0x18FFFFFF : 0x0CFFFFFF);
            Nvg.text(s.name, x + 12, y + 16, 12.5f, false, on ? 0xFFFFFFFF : 0xFFB8BED4);
            float px = x + w - 46;
            float py = y + 7;
            Nvg.rrect(px, py, 34, 18, 9, on ? accent : 0x38FFFFFF);
            Nvg.circle(on ? px + 25 : px + 9, py + 9, 6.5f, 0xFFFFFFFF);
            if (hover && lEdge) {
                sw.flip.run();
                HunterConfig.save();
            }
            return y + 36;
        } else if (s instanceof Cycle) {
            Cycle cy = (Cycle) s;
            boolean hover = inRect(mx, my, x, y, w, 32);
            Nvg.rrect(x, y, w, 32, 7, hover ? 0x18FFFFFF : 0x0CFFFFFF);
            Nvg.text(s.name, x + 12, y + 16, 12.5f, false, 0xFFB8BED4);
            String val = cy.text.get();
            float vwVal = Nvg.textWidth(val, 12, true);
            Nvg.text(val, x + w - 12 - vwVal, y + 16, 12, true, Gfx.lighten(accent, 40));
            if (hover && lEdge) {
                cy.next.run();
                HunterConfig.save();
            }
            return y + 36;
        } else if (s instanceof Slider) {
            Slider sl = (Slider) s;
            boolean hover = inRect(mx, my, x, y, w, 40);
            Nvg.rrect(x, y, w, 40, 7, hover ? 0x14FFFFFF : 0x0CFFFFFF);
            Nvg.text(s.name, x + 12, y + 13, 12, false, 0xFFD0D5E6);
            String val = sl.text.apply(sl.get.getAsInt());
            float vwVal = Nvg.textWidth(val, 12, true);
            Nvg.text(val, x + w - 12 - vwVal, y + 13, 12, true, Gfx.lighten(accent, 40));

            float tx = x + 12;
            float tw = w - 24;
            float ty = y + 29;
            Nvg.rrect(tx, ty, tw, 4, 2, 0x2EFFFFFF);
            float fw = (float) (sl.fraction() * tw);
            if (fw > 0) Nvg.rrect(tx, ty, Math.max(4, fw), 4, 2, accent);
            Nvg.circle(tx + fw, ty + 2, (activeSlider == sl || hover) ? 6f : 5f, 0xFFFFFFFF);
            if (hover && lEdge) {
                activeSlider = sl;
                sliderX = tx;
                sliderW = tw;
                applySlider(mx);
            }
            return y + 44;
        }
        return y + 34;
    }

    // ------------------------------------------------------------------ HUD TAB
    private void renderHudTab(float mx, float my, boolean lEdge, int accent) {
        float x = winX + 24;
        float y = winY + TOP_H + 22;
        float w = WIN_W - 48;
        Nvg.text("HUD & ARAY\u00dcZ ELEMANLARI", x, y + 10, 14, true, 0xFFFFFFFF);
        y += 28;
        y = drawNvgSetting(new Switch("Yan sekme (Aktif mod\u00fcl listesi)", () -> HunterConfig.showPanel, () -> HunterConfig.showPanel = !HunterConfig.showPanel), x, y, w, mx, my, lEdge, accent);
        y = drawNvgSetting(new Switch("Hedef i\u015fareti (Target Marker)", () -> HunterConfig.showMarker, () -> HunterConfig.showMarker = !HunterConfig.showMarker), x, y, w, mx, my, lEdge, accent);
        y = drawNvgSetting(new Switch("Vuru\u015f Par\u00e7ac\u0131klar\u0131", () -> HunterConfig.hitParticlesEnabled, () -> HunterConfig.hitParticlesEnabled = !HunterConfig.hitParticlesEnabled), x, y, w, mx, my, lEdge, accent);
        drawNvgSetting(rainbowSwitch, x, y, w, mx, my, lEdge, accent);
    }

    // ------------------------------------------------------------------ CONFIGS TAB
    private void renderConfigsTab(float mx, float my, boolean lEdge, int accent) {
        float x = winX + 24;
        float y = winY + TOP_H + 22;
        float w = WIN_W - 48;
        Nvg.text("PROF\u0130L & AYAR Y\u00d6NET\u0130M\u0130", x, y + 10, 14, true, 0xFFFFFFFF);
        y += 32;

        String[] labels = {"Ayarlar\u0131 Kaydet (Save)", "Ayarlar\u0131 Y\u00fckle (Reload)", "Varsay\u0131lana S\u0131f\u0131rla (Reset)"};
        for (int i = 0; i < labels.length; i++) {
            boolean hover = inRect(mx, my, x, y, w, 42);
            Nvg.rrect(x, y, w, 42, 8, hover ? 0x22FFFFFF : 0x12FFFFFF);
            Nvg.rrectStroke(x, y, w, 42, 8, 1f, hover ? Gfx.withAlpha(accent, 140) : 0x1AFFFFFF);
            Nvg.text(labels[i], x + 16, y + 21, 13, true, 0xFFFFFFFF);
            if (hover && lEdge) {
                if (i == 0) {
                    HunterConfig.save();
                    configStatus = "Ayarlar kaydedildi.";
                } else if (i == 1) {
                    HunterConfig.load();
                    configStatus = "Ayarlar yeniden y\u00fcklendi.";
                } else {
                    HunterConfig.resetDefaults();
                    configStatus = "Varsay\u0131lan ayarlar y\u00fcklendi.";
                }
            }
            y += 52;
        }
        if (!configStatus.isEmpty()) {
            Nvg.text(configStatus, x, y + 12, 12.5f, true, accent);
        }
    }

    // ------------------------------------------------------------------ SETTINGS TAB
    private void renderSettingsTab(float mx, float my, boolean lEdge, int accent) {
        float x = winX + 24;
        float y = winY + TOP_H + 20;
        float w = WIN_W - 48;

        Nvg.text("TU\u015e ATAMALARI & TEMA", x, y + 10, 14, true, 0xFFFFFFFF);
        y += 28;

        // Menu keybind button
        y = drawSpecialBindRow("Men\u00fc A\u00e7\u0131lma Tu\u015fu (ClickGUI)", HunterConfig.menuKey, 1, x, y, w, mx, my, lEdge, accent);
        y = drawSpecialBindRow("Elytra Hunter A\u00e7/Kapa Tu\u015fu", HunterConfig.toggleKey, 2, x, y, w, mx, my, lEdge, accent);

        y += 6;
        Nvg.text("Tema Rengi", x + 4, y + 10, 12, false, 0xFFB8BED4);
        y += 22;

        hueX = x + 4;
        hueW = w - 8;
        int segs = 48;
        float swSeg = hueW / segs;
        for (int i = 0; i < segs; i++) {
            int c = 0xFF000000 | HunterHud.hsv(i / (float) segs, Math.max(0.35f, HunterConfig.themeSat / 100f), 1.0f);
            Nvg.rrect(hueX + i * swSeg, y, swSeg + 1, 16, 2, c);
        }
        if (!HunterConfig.rgb) {
            float mxp = hueX + (HunterConfig.themeHue / 360.0f) * hueW;
            Nvg.rrect(mxp - 3, y - 2, 6, 20, 3, 0xFFFFFFFF);
        }
        if (lEdge && inRect(mx, my, hueX, y - 2, hueW, 20)) {
            hueDrag = true;
            setHue(mx);
        }
        y += 28;

        // Presets
        float sx = x + 4;
        for (int i = 0; i < PRESET_HUE.length; i++) {
            int c = 0xFF000000 | HunterHud.hsv(PRESET_HUE[i] / 360f, PRESET_SAT[i] / 100f, 1.0f);
            boolean hover = inRect(mx, my, sx, y, 28, 28);
            if (hover) Nvg.rrect(sx - 2, y - 2, 32, 32, 9, 0x55FFFFFF);
            Nvg.rrect(sx, y, 28, 28, 7, c);
            if (hover && lEdge) {
                HunterConfig.themeHue = PRESET_HUE[i];
                HunterConfig.themeSat = PRESET_SAT[i];
                HunterConfig.rgb = false;
                HunterConfig.save();
            }
            sx += 38;
        }
        y += 38;

        y = drawNvgSetting(rainbowSwitch, x, y, w, mx, my, lEdge, accent);
        y = drawNvgSetting(satSlider, x, y, w, mx, my, lEdge, accent);
        y = drawNvgSetting(alphaSlider, x, y, w, mx, my, lEdge, accent);
        drawNvgSetting(scaleSlider, x, y, w, mx, my, lEdge, accent);
    }

    private float drawSpecialBindRow(String label, int key, int specialId, float x, float y, float w,
                                     float mx, float my, boolean lEdge, int accent) {
        boolean hover = inRect(mx, my, x, y, w, 34);
        Nvg.rrect(x, y, w, 34, 7, hover ? 0x18FFFFFF : 0x0EFFFFFF);
        Nvg.text(label, x + 12, y + 17, 12.5f, false, 0xFFDDE2F0);
        boolean listening = bindingSpecial == specialId;
        String kStr = listening ? "Tu\u015fa bas\u0131n..." : Modules.keyName(key);
        float kw = Math.max(82, Nvg.textWidth(kStr, 12, true) + 20);
        Nvg.rrect(x + w - kw - 8, y + 6, kw, 22, 5, listening ? Gfx.withAlpha(accent, 75) : 0x24FFFFFF);
        Nvg.textCenter(kStr, x + w - kw / 2f - 8, y + 17, 11.5f, true, listening ? accent : 0xFFFFFFFF);
        if (hover && lEdge) {
            bindingSpecial = listening ? 0 : specialId;
            bindingModule = null;
            searchFocused = false;
        }
        return y + 38;
    }

    // ------------------------------------------------------------------ INPUT & KEYBINDING
    private void pollKeyListening(long win) {
        if (bindingModule == null && bindingSpecial == 0) {
            for (int k = 32; k < 349; k++) {
                keyWasDown[k] = GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS;
            }
            return;
        }
        for (int k = 32; k < 349; k++) {
            boolean down = GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS;
            if (down && !keyWasDown[k]) {
                keyWasDown[k] = true;
                if (bindingModule != null) {
                    if (k == GLFW.GLFW_KEY_ESCAPE || k == GLFW.GLFW_KEY_DELETE) {
                        bindingModule.keybind = GLFW.GLFW_KEY_UNKNOWN;
                        HunterConfig.moduleBinds.remove(bindingModule.name);
                    } else {
                        bindingModule.keybind = k;
                    }
                    bindingModule = null;
                    HunterConfig.save();
                } else if (bindingSpecial == 1) {
                    if (k != GLFW.GLFW_KEY_ESCAPE) {
                        HunterConfig.menuKey = k;
                        lastMenuKey = true;
                        HunterConfig.save();
                    }
                    bindingSpecial = 0;
                } else if (bindingSpecial == 2) {
                    if (k != GLFW.GLFW_KEY_ESCAPE) {
                        HunterConfig.toggleKey = k;
                        HunterConfig.save();
                    }
                    bindingSpecial = 0;
                }
                return;
            }
            keyWasDown[k] = down;
        }
    }

    private final boolean[] searchKeyWas = new boolean[350];

    private void pollSearchKeys(long win) {
        if (!searchFocused || tab != 0 || settingsModule != null || bindingModule != null || bindingSpecial != 0) {
            for (int k = 32; k < 349; k++) {
                searchKeyWas[k] = GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS;
            }
            return;
        }
        for (int k = 32; k < 349; k++) {
            boolean down = GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS;
            if (down && !searchKeyWas[k]) {
                if (k == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
                    search = search.substring(0, search.length() - 1);
                    scrollY = 0;
                } else if (k == GLFW.GLFW_KEY_ESCAPE || k == GLFW.GLFW_KEY_ENTER) {
                    searchFocused = false;
                } else if (k == GLFW.GLFW_KEY_SPACE && search.length() < 24) {
                    search += ' ';
                    scrollY = 0;
                } else if (k >= GLFW.GLFW_KEY_A && k <= GLFW.GLFW_KEY_Z && search.length() < 24) {
                    search += (char) ('a' + (k - GLFW.GLFW_KEY_A));
                    scrollY = 0;
                } else if (k >= GLFW.GLFW_KEY_0 && k <= GLFW.GLFW_KEY_9 && search.length() < 24) {
                    search += (char) ('0' + (k - GLFW.GLFW_KEY_0));
                    scrollY = 0;
                }
            }
            searchKeyWas[k] = down;
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (tab == 0 && settingsModule == null) {
            scrollY = Math.max(0, Math.min(maxScrollY, scrollY - (int) Math.round(verticalAmount * 36.0)));
            return true;
        }
        return false;
    }

    @Override
    public void tick() {
        if (closeRequested) {
            closeRequested = false;
            this.close();
        }
    }

    @Override
    public void removed() {
        HunterConfig.uiScale = pendingUi;
        HunterConfig.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private void applySlider(float vmx) {
        double f = Math.max(0.0, Math.min(1.0, (vmx - sliderX) / sliderW));
        int v = activeSlider.min + (int) Math.round(f * (activeSlider.max - activeSlider.min));
        if (v != activeSlider.get.getAsInt()) {
            activeSlider.set.accept(v);
        }
    }

    private void setHue(float vmx) {
        double f = Math.max(0.0, Math.min(1.0, (vmx - hueX) / hueW));
        HunterConfig.themeHue = (int) Math.round(f * 360.0);
        HunterConfig.rgb = false;
    }

    private static boolean inRect(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
