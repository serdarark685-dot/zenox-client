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
import java.util.Locale;

/**
 * 67-style ClickGUI rendered via Gfx/DrawContext at 1080p virtual resolution:
 *  - Dark purple/charcoal rounded window with top navigation (MODULES, HUD, CONFIGS, SETTINGS)
 *  - Left category sidebar + 2-column module grid with search bar, keybind pills, settings drawer & toggle switches
 *  - Customizable client menu keybind + per-module keybinds
 */
public class HunterScreen extends Screen {

    private static final int WIN_W = 880;
    private static final int WIN_H = 520;
    private static final int TOP_H = 54;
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
    private int bindingSpecial = 0;

    private Slider activeSlider;
    private int sliderX;
    private int sliderW;
    private boolean hueDrag;
    private int hueX;
    private int hueW;
    private int pendingUi;
    private String configStatus = "";

    private boolean lastL;
    private boolean lastR;
    private boolean lastMenuKey = true;
    private boolean closeRequested;

    private final boolean[] keyWasDown = new boolean[512];
    private final boolean[] searchKeyWas = new boolean[350];

    private int vw;
    private int vh;
    private TextRenderer tr;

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
        tr = mc.textRenderer;
        pendingUi = HunterConfig.uiScale;
        vw = Gfx.virtualWidth(mc);
        vh = Gfx.virtualHeight(mc);
        if (winX < 0 || winY < 0) {
            winX = Math.max(12, (vw - WIN_W) / 2);
            winY = Math.max(12, (vh - WIN_H) / 2);
        }
        winX = Math.max(4, Math.min(winX, Math.max(4, vw - WIN_W - 4)));
        winY = Math.max(4, Math.min(winY, Math.max(4, vh - WIN_H - 4)));
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        MinecraftClient mc = MinecraftClient.getInstance();
        tr = mc.textRenderer;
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
        int vmx = (int) (cx[0] * mc.getWindow().getFramebufferWidth() / Math.max(1, ww[0]) / k);
        int vmy = (int) (cy[0] * mc.getWindow().getFramebufferHeight() / Math.max(1, wh[0]) / k);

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
                winX = Math.max(4, Math.min(vmx - dragDX, Math.max(4, vw - WIN_W - 4)));
                winY = Math.max(4, Math.min(vmy - dragDY, Math.max(4, vh - WIN_H - 4)));
            } else {
                draggingWin = false;
            }
        }

        Gfx.begin(ctx, mc);
        try {
            renderUi(ctx, vmx, vmy, lEdge, rEdge);
        } finally {
            Gfx.end(ctx);
        }
    }

    private void renderUi(DrawContext ctx, int mx, int my, boolean lEdge, boolean rEdge) {
        int accent = HunterHud.NEON;
        int accentSoft = Gfx.withAlpha(accent, 45);
        int accentBorder = Gfx.withAlpha(accent, 180);
        int bgAlpha = Math.max(215, HunterConfig.panelAlpha * 255 / 100);
        int winBg = Gfx.withAlpha(0x130E1A, bgAlpha);

        // Window shadow/glow + main rounded body
        Gfx.rrect(ctx, winX - 2, winY - 2, WIN_W + 4, WIN_H + 4, 16, Gfx.withAlpha(accent, 26));
        Gfx.rrectBorder(ctx, winX, winY, WIN_W, WIN_H, 14, 0x2AFFFFFF, winBg);

        // Top bar
        Gfx.rrect(ctx, winX, winY, WIN_W, TOP_H, 14, 0x551B1326);
        ctx.fill(winX + 1, winY + TOP_H - 1, winX + WIN_W - 1, winY + TOP_H, 0x22FFFFFF);

        // Brand logo
        Gfx.text(ctx, tr, "ZENOX", true, winX + 24, Gfx.textY(winY, TOP_H), accent);

        // Top tabs
        int tabX = winX + 124;
        for (int i = 0; i < TABS.length; i++) {
            int tw = Gfx.width(tr, TABS[i], true) + 28;
            int tx = tabX;
            int ty = winY + 12;
            int th = TOP_H - 24;
            boolean active = tab == i;
            boolean hover = inRect(mx, my, tx, ty, tw, th);
            if (active || hover) {
                Gfx.rrect(ctx, tx, ty, tw, th, 7, active ? 0x28FFFFFF : 0x14FFFFFF);
            }
            Gfx.textCenter(ctx, tr, TABS[i], true, tx + tw / 2, ty + th / 2, active ? 0xFFFFFFFF : 0xFF9BA0B5);
            if (active) {
                Gfx.rrect(ctx, tx + 8, winY + TOP_H - 3, tw - 16, 2, 1, accent);
            }
            if (lEdge && hover) {
                tab = i;
                settingsModule = null;
                searchFocused = false;
            }
            tabX += tw + 8;
        }

        // Right badge + Close button
        int badgeW = 92;
        int badgeX = winX + WIN_W - badgeW - 44;
        int badgeY = winY + 14;
        Gfx.rrectBorder(ctx, badgeX, badgeY, badgeW, 26, 7, 0x22FFFFFF, 0x44281E36);
        Gfx.textCenter(ctx, tr, "ZENOX 1.3", true, badgeX + badgeW / 2, badgeY + 13, 0xFFD4D8E8);

        int closeX = winX + WIN_W - 34;
        int closeY = winY + 14;
        boolean closeHover = inRect(mx, my, closeX, closeY, 24, 26);
        if (closeHover) Gfx.rrect(ctx, closeX, closeY, 24, 26, 6, 0x44FF4466);
        Gfx.textCenter(ctx, tr, "x", true, closeX + 12, closeY + 13, closeHover ? 0xFFFF6688 : 0xFF9BA0B5);
        if (lEdge && closeHover) {
            closeRequested = true;
            return;
        }

        // Drag window by top bar empty area
        if (lEdge && inRect(mx, my, winX, winY, WIN_W, TOP_H)
                && !closeHover && ((mx < badgeX && mx > tabX) || mx < winX + 116)) {
            draggingWin = true;
            dragDX = mx - winX;
            dragDY = my - winY;
        }

        if (tab == 0) {
            renderModulesTab(ctx, mx, my, lEdge, rEdge, accent, accentSoft, accentBorder);
        } else if (tab == 1) {
            renderHudTab(ctx, mx, my, lEdge, accent);
        } else if (tab == 2) {
            renderConfigsTab(ctx, mx, my, lEdge, accent);
        } else {
            renderSettingsTab(ctx, mx, my, lEdge, accent);
        }
    }

    // ------------------------------------------------------------------ MODULES TAB
    private void renderModulesTab(DrawContext ctx, int mx, int my, boolean lEdge, boolean rEdge,
                                  int accent, int accentSoft, int accentBorder) {
        int sideX = winX;
        int sideY = winY + TOP_H;
        int sideH = WIN_H - TOP_H;
        ctx.fill(sideX + 1, sideY, sideX + SIDE_W, sideY + sideH - 1, 0x400C0912);
        ctx.fill(sideX + SIDE_W, sideY, sideX + SIDE_W + 1, sideY + sideH - 1, 0x1EFFFFFF);

        int cy = sideY + 16;
        for (int i = 0; i < Modules.CATEGORIES.length; i++) {
            int bx = sideX + 14;
            int bw = SIDE_W - 28;
            int bh = 38;
            boolean active = activeCat == i && settingsModule == null;
            boolean hover = inRect(mx, my, bx, cy, bw, bh);
            if (active) {
                Gfx.rrectBorder(ctx, bx, cy, bw, bh, 8, accentBorder, accentSoft);
                Gfx.rrect(ctx, bx + 1, cy + 7, 3, bh - 14, 1, accent);
            } else if (hover) {
                Gfx.rrect(ctx, bx, cy, bw, bh, 8, 0x16FFFFFF);
            }
            Gfx.rrect(ctx, bx + 12, cy + bh / 2 - 4, 8, 8, 4, active ? accent : 0x558A93A8);
            Gfx.text(ctx, tr, Modules.CATEGORIES[i], true, bx + 28, Gfx.textY(cy, bh), active ? 0xFFFFFFFF : 0xFF9EA4B8);

            if (lEdge && hover) {
                activeCat = i;
                settingsModule = null;
                scrollY = 0;
            }
            cy += bh + 8;
        }

        // Bottom sidebar status pill
        int stX = sideX + 14;
        int stY = winY + WIN_H - 46;
        int stW = SIDE_W - 28;
        Gfx.rrectBorder(ctx, stX, stY, stW, 32, 8, 0x1EFFFFFF, 0x441B1426);
        Gfx.rrect(ctx, stX + 10, stY + 12, 7, 7, 3, 0xFF33EE88);
        Gfx.text(ctx, tr, "ANARCHY OK", true, stX + 24, Gfx.textY(stY, 32), 0xFF9EA4B8);

        // Main area
        int mainX = winX + SIDE_W + 18;
        int mainY = winY + TOP_H + 14;
        int mainW = WIN_W - SIDE_W - 36;
        int mainH = WIN_H - TOP_H - 28;

        if (settingsModule != null) {
            renderModuleSettingsDrawer(ctx, settingsModule, mainX, mainY, mainW, mainH, mx, my, lEdge, accent);
            return;
        }

        // Search bar
        int sbW = 280;
        int sbH = 28;
        boolean sbHover = inRect(mx, my, mainX, mainY, sbW, sbH);
        Gfx.rrectBorder(ctx, mainX, mainY, sbW, sbH, 8, searchFocused ? accentBorder : 0x24FFFFFF, 0x661B1426);
        String sbText = search.isEmpty() ? (searchFocused ? "|" : "Mod\u00fcl ara...") : (search + (searchFocused ? "|" : ""));
        Gfx.text(ctx, tr, sbText, false, mainX + 12, Gfx.textY(mainY, sbH), search.isEmpty() ? 0xFF7B8098 : 0xFFFFFFFF);
        if (lEdge) {
            searchFocused = sbHover;
        }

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

        String countStr = list.size() + " MODULES";
        int cw = Gfx.width(tr, countStr, true);
        Gfx.text(ctx, tr, countStr, true, mainX + mainW - cw, Gfx.textY(mainY, sbH), 0xFF8A90A6);

        int gridY = mainY + sbH + 12;
        int gridH = mainH - sbH - 12;
        int colW = (mainW - CARD_GAP) / 2;
        int rows = (list.size() + 1) / 2;
        int totalH = rows * (CARD_H + CARD_GAP);
        maxScrollY = Math.max(0, totalH - gridH);
        scrollY = Math.max(0, Math.min(scrollY, maxScrollY));

        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int col = i % 2;
            int row = i / 2;
            int cx = mainX + col * (colW + CARD_GAP);
            int cyCard = gridY + row * (CARD_H + CARD_GAP) - scrollY;
            if (cyCard < gridY || cyCard + CARD_H > gridY + gridH) continue;

            boolean on = m.on.getAsBoolean();
            boolean cardHover = inRect(mx, my, cx, cyCard, colW, CARD_H);

            int cardBg = on ? 0xCC21162E : (cardHover ? 0xCC1D1628 : 0xCC171220);
            int cardBorder = on ? accentBorder : (cardHover ? 0x36FFFFFF : 0x20FFFFFF);
            Gfx.rrectBorder(ctx, cx, cyCard, colW, CARD_H, 9, cardBorder, cardBg);
            if (on) {
                Gfx.rrect(ctx, cx + 1, cyCard + 10, 3, CARD_H - 20, 1, accent);
            }

            // Switch pill on far right
            int swW = 36;
            int swH = 18;
            int swX = cx + colW - swW - 12;
            int swY = cyCard + (CARD_H - swH) / 2;
            Gfx.rrect(ctx, swX, swY, swW, swH, 9, on ? accent : 0x38FFFFFF);
            Gfx.rrect(ctx, on ? (swX + swW - 16) : (swX + 2), swY + 2, 14, 14, 7, 0xFFFFFFFF);

            // Settings button
            int setX = swX - 24;
            int setY = cyCard + (CARD_H - 20) / 2;
            boolean hasSet = !m.settings.isEmpty();
            boolean setHover = hasSet && inRect(mx, my, setX, setY, 20, 20);
            if (hasSet) {
                Gfx.rrect(ctx, setX, setY, 20, 20, 5, setHover ? 0x33FFFFFF : 0x1AFFFFFF);
                Gfx.textCenter(ctx, tr, "...", true, setX + 10, setY + 9, setHover ? 0xFFFFFFFF : 0xFFA5AAC0);
            }

            // Keybind badge
            String keyLabel = bindingModule == m ? "[...]" : "[" + Modules.keyName(m.keybind) + "]";
            int kbW = Math.max(42, Gfx.width(tr, keyLabel, true) + 12);
            int kbX = (hasSet ? setX : swX) - kbW - 6;
            int kbY = cyCard + (CARD_H - 18) / 2;
            boolean kbHover = inRect(mx, my, kbX, kbY, kbW, 18);
            Gfx.rrectBorder(ctx, kbX, kbY, kbW, 18, 4,
                    bindingModule == m ? accent : 0x22FFFFFF,
                    bindingModule == m ? accentSoft : (kbHover ? 0x28FFFFFF : 0x16FFFFFF));
            Gfx.textCenter(ctx, tr, keyLabel, true, kbX + kbW / 2, kbY + 9, bindingModule == m ? accent : 0xFFB0B6CA);

            // Title & description
            int textMaxW = kbX - (cx + 14) - 8;
            String title = Gfx.trimToWidth(tr, m.name.toUpperCase(Locale.ROOT), textMaxW, true);
            String desc = Gfx.trimToWidth(tr, m.description, textMaxW, false);
            Gfx.text(ctx, tr, title, true, cx + 14, cyCard + 12, on ? 0xFFFFFFFF : 0xFFE2E5F2);
            Gfx.text(ctx, tr, desc, false, cx + 14, cyCard + 30, 0xFF7D839B);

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

        if (maxScrollY > 0) {
            int barH = Math.max(24, gridH * gridH / (totalH + 1));
            int barY = gridY + (int) ((gridH - barH) * (scrollY / (double) maxScrollY));
            Gfx.rrect(ctx, mainX + mainW + 4, barY, 3, barH, 1, 0x44FFFFFF);
        }
    }

    // ------------------------------------------------------------------ MODULE SETTINGS DRAWER
    private void renderModuleSettingsDrawer(DrawContext ctx, Module m, int x, int y, int w, int h,
                                            int mx, int my, boolean lEdge, int accent) {
        int backW = 72;
        boolean backHover = inRect(mx, my, x, y, backW, 28);
        Gfx.rrect(ctx, x, y, backW, 28, 7, backHover ? 0x28FFFFFF : 0x18FFFFFF);
        Gfx.textCenter(ctx, tr, "< GER\u0130", true, x + backW / 2, y + 14, 0xFFFFFFFF);
        if (lEdge && backHover) {
            settingsModule = null;
            return;
        }

        Gfx.text(ctx, tr, m.name.toUpperCase(Locale.ROOT), true, x + backW + 14, Gfx.textY(y, 28), 0xFFFFFFFF);

        boolean on = m.on.getAsBoolean();
        int swX = x + w - 42;
        int swY = y + 5;
        boolean swHover = inRect(mx, my, swX, swY, 38, 18);
        Gfx.rrect(ctx, swX, swY, 38, 18, 9, on ? accent : 0x38FFFFFF);
        Gfx.rrect(ctx, on ? (swX + 22) : (swX + 2), swY + 2, 14, 14, 7, 0xFFFFFFFF);
        if (lEdge && swHover) {
            m.toggle.run();
            HunterConfig.save();
        }

        int yy = y + 40;
        Gfx.rrectBorder(ctx, x, yy, w, h - 40, 10, 0x1EFFFFFF, 0x88161120);

        int rowX = x + 16;
        int rowW = w - 32;
        int rowY = yy + 14;

        boolean kbHover = inRect(mx, my, rowX, rowY, rowW, 32);
        Gfx.rrect(ctx, rowX, rowY, rowW, 32, 7, kbHover ? 0x18FFFFFF : 0x10FFFFFF);
        Gfx.text(ctx, tr, "Mod\u00fcl Tu\u015fu (Keybind)", false, rowX + 12, Gfx.textY(rowY, 32), 0xFFDDE2F0);
        String kStr = bindingModule == m ? "Tu\u015fa bas\u0131n (ESC = sil)" : Modules.keyName(m.keybind);
        int kw = Gfx.width(tr, kStr, true) + 18;
        Gfx.rrect(ctx, rowX + rowW - kw - 8, rowY + 5, kw, 22, 5, bindingModule == m ? Gfx.withAlpha(accent, 70) : 0x22FFFFFF);
        Gfx.textCenter(ctx, tr, kStr, true, rowX + rowW - kw / 2 - 8, rowY + 16, bindingModule == m ? accent : 0xFFFFFFFF);
        if (lEdge && kbHover) {
            bindingModule = (bindingModule == m) ? null : m;
            bindingSpecial = 0;
        }
        rowY += 38;

        for (Setting s : m.settings) {
            if (rowY + 38 > yy + h - 46) break;
            rowY = drawSettingRow(ctx, s, rowX, rowY, rowW, mx, my, lEdge, accent);
        }
    }

    private int drawSettingRow(DrawContext ctx, Setting s, int x, int y, int w, int mx, int my, boolean lEdge, int accent) {
        if (s instanceof Switch) {
            Switch sw = (Switch) s;
            boolean on = sw.get.getAsBoolean();
            boolean hover = inRect(mx, my, x, y, w, 32);
            Gfx.rrect(ctx, x, y, w, 32, 7, hover ? 0x18FFFFFF : 0x0CFFFFFF);
            Gfx.text(ctx, tr, s.name, false, x + 12, Gfx.textY(y, 32), on ? 0xFFFFFFFF : 0xFFB8BED4);
            int px = x + w - 46;
            int py = y + 7;
            Gfx.rrect(ctx, px, py, 34, 18, 9, on ? accent : 0x38FFFFFF);
            Gfx.rrect(ctx, on ? px + 18 : px + 2, py + 2, 14, 14, 7, 0xFFFFFFFF);
            if (hover && lEdge) {
                sw.flip.run();
                HunterConfig.save();
            }
            return y + 36;
        } else if (s instanceof Cycle) {
            Cycle cy = (Cycle) s;
            boolean hover = inRect(mx, my, x, y, w, 32);
            Gfx.rrect(ctx, x, y, w, 32, 7, hover ? 0x18FFFFFF : 0x0CFFFFFF);
            Gfx.text(ctx, tr, s.name, false, x + 12, Gfx.textY(y, 32), 0xFFB8BED4);
            String val = cy.text.get();
            int vwVal = Gfx.width(tr, val, true);
            Gfx.text(ctx, tr, val, true, x + w - 12 - vwVal, Gfx.textY(y, 32), Gfx.lighten(accent, 40));
            if (hover && lEdge) {
                cy.next.run();
                HunterConfig.save();
            }
            return y + 36;
        } else if (s instanceof Slider) {
            Slider sl = (Slider) s;
            boolean hover = inRect(mx, my, x, y, w, 40);
            Gfx.rrect(ctx, x, y, w, 40, 7, hover ? 0x14FFFFFF : 0x0CFFFFFF);
            Gfx.text(ctx, tr, s.name, false, x + 12, y + 7, 0xFFD0D5E6);
            String val = sl.text.apply(sl.get.getAsInt());
            int vwVal = Gfx.width(tr, val, true);
            Gfx.text(ctx, tr, val, true, x + w - 12 - vwVal, y + 7, Gfx.lighten(accent, 40));

            int tx = x + 12;
            int tw = w - 24;
            int ty = y + 27;
            Gfx.rrect(ctx, tx, ty, tw, 4, 2, 0x2EFFFFFF);
            int fw = (int) Math.round(sl.fraction() * tw);
            if (fw > 0) Gfx.rrect(ctx, tx, ty, Math.max(4, fw), 4, 2, accent);
            Gfx.rrect(ctx, tx + fw - 5, ty - 3, 10, 10, 5, 0xFFFFFFFF);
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
    private void renderHudTab(DrawContext ctx, int mx, int my, boolean lEdge, int accent) {
        int x = winX + 24;
        int y = winY + TOP_H + 22;
        int w = WIN_W - 48;
        Gfx.text(ctx, tr, "HUD & ARAY\u00dcZ ELEMANLARI", true, x, y, 0xFFFFFFFF);
        y += 24;
        y = drawSettingRow(ctx, new Switch("Yan sekme (Aktif mod\u00fcl listesi)", () -> HunterConfig.showPanel, () -> HunterConfig.showPanel = !HunterConfig.showPanel), x, y, w, mx, my, lEdge, accent);
        y = drawSettingRow(ctx, new Switch("Hedef i\u015fareti (Target Marker)", () -> HunterConfig.showMarker, () -> HunterConfig.showMarker = !HunterConfig.showMarker), x, y, w, mx, my, lEdge, accent);
        y = drawSettingRow(ctx, new Switch("Vuru\u015f Par\u00e7ac\u0131klar\u0131", () -> HunterConfig.hitParticlesEnabled, () -> HunterConfig.hitParticlesEnabled = !HunterConfig.hitParticlesEnabled), x, y, w, mx, my, lEdge, accent);
        drawSettingRow(ctx, rainbowSwitch, x, y, w, mx, my, lEdge, accent);
    }

    // ------------------------------------------------------------------ CONFIGS TAB
    private void renderConfigsTab(DrawContext ctx, int mx, int my, boolean lEdge, int accent) {
        int x = winX + 24;
        int y = winY + TOP_H + 22;
        int w = WIN_W - 48;
        Gfx.text(ctx, tr, "PROF\u0130L & AYAR Y\u00d6NET\u0130M\u0130", true, x, y, 0xFFFFFFFF);
        y += 28;

        String[] labels = {"Ayarlar\u0131 Kaydet (Save)", "Ayarlar\u0131 Y\u00fckle (Reload)", "Varsay\u0131lana S\u0131f\u0131rla (Reset)"};
        for (int i = 0; i < labels.length; i++) {
            boolean hover = inRect(mx, my, x, y, w, 40);
            Gfx.rrectBorder(ctx, x, y, w, 40, 8, hover ? Gfx.withAlpha(accent, 140) : 0x1AFFFFFF, hover ? 0x22FFFFFF : 0x12FFFFFF);
            Gfx.text(ctx, tr, labels[i], true, x + 16, Gfx.textY(y, 40), 0xFFFFFFFF);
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
            y += 50;
        }
        if (!configStatus.isEmpty()) {
            Gfx.text(ctx, tr, configStatus, true, x, y + 6, accent);
        }
    }

    // ------------------------------------------------------------------ SETTINGS TAB
    private void renderSettingsTab(DrawContext ctx, int mx, int my, boolean lEdge, int accent) {
        int x = winX + 24;
        int y = winY + TOP_H + 20;
        int w = WIN_W - 48;

        Gfx.text(ctx, tr, "TU\u015e ATAMALARI & TEMA", true, x, y, 0xFFFFFFFF);
        y += 24;

        y = drawSpecialBindRow(ctx, "Men\u00fc A\u00e7\u0131lma Tu\u015fu (ClickGUI)", HunterConfig.menuKey, 1, x, y, w, mx, my, lEdge, accent);
        y = drawSpecialBindRow(ctx, "Elytra Hunter A\u00e7/Kapa Tu\u015fu", HunterConfig.toggleKey, 2, x, y, w, mx, my, lEdge, accent);

        y += 6;
        Gfx.text(ctx, tr, "Tema Rengi", false, x + 4, y, 0xFFB8BED4);
        y += 18;

        hueX = x + 4;
        hueW = w - 8;
        for (int i = 0; i < hueW; i += 4) {
            int c = 0xFF000000 | HunterHud.hsv(i / (float) hueW, Math.max(0.35f, HunterConfig.themeSat / 100f), 1.0f);
            ctx.fill(hueX + i, y, Math.min(hueX + hueW, hueX + i + 4), y + 16, c);
        }
        if (!HunterConfig.rgb) {
            int mxp = hueX + (int) Math.round(HunterConfig.themeHue / 360.0 * hueW);
            Gfx.rrect(ctx, mxp - 3, y - 2, 6, 20, 3, 0xFFFFFFFF);
        }
        if (lEdge && inRect(mx, my, hueX, y - 2, hueW, 20)) {
            hueDrag = true;
            setHue(mx);
        }
        y += 26;

        int sx = x + 4;
        for (int i = 0; i < PRESET_HUE.length; i++) {
            int c = 0xFF000000 | HunterHud.hsv(PRESET_HUE[i] / 360f, PRESET_SAT[i] / 100f, 1.0f);
            boolean hover = inRect(mx, my, sx, y, 28, 28);
            if (hover) Gfx.rrect(ctx, sx - 2, y - 2, 32, 32, 9, 0x55FFFFFF);
            Gfx.rrect(ctx, sx, y, 28, 28, 7, c);
            if (hover && lEdge) {
                HunterConfig.themeHue = PRESET_HUE[i];
                HunterConfig.themeSat = PRESET_SAT[i];
                HunterConfig.rgb = false;
                HunterConfig.save();
            }
            sx += 38;
        }
        y += 38;

        y = drawSettingRow(ctx, rainbowSwitch, x, y, w, mx, my, lEdge, accent);
        y = drawSettingRow(ctx, satSlider, x, y, w, mx, my, lEdge, accent);
        y = drawSettingRow(ctx, alphaSlider, x, y, w, mx, my, lEdge, accent);
        drawSettingRow(ctx, scaleSlider, x, y, w, mx, my, lEdge, accent);
    }

    private int drawSpecialBindRow(DrawContext ctx, String label, int key, int specialId, int x, int y, int w,
                                   int mx, int my, boolean lEdge, int accent) {
        boolean hover = inRect(mx, my, x, y, w, 34);
        Gfx.rrect(ctx, x, y, w, 34, 7, hover ? 0x18FFFFFF : 0x0EFFFFFF);
        Gfx.text(ctx, tr, label, false, x + 12, Gfx.textY(y, 34), 0xFFDDE2F0);
        boolean listening = bindingSpecial == specialId;
        String kStr = listening ? "Tu\u015fa bas\u0131n..." : Modules.keyName(key);
        int kw = Math.max(82, Gfx.width(tr, kStr, true) + 20);
        Gfx.rrect(ctx, x + w - kw - 8, y + 6, kw, 22, 5, listening ? Gfx.withAlpha(accent, 75) : 0x24FFFFFF);
        Gfx.textCenter(ctx, tr, kStr, true, x + w - kw / 2 - 8, y + 17, listening ? accent : 0xFFFFFFFF);
        if (hover && lEdge) {
            bindingSpecial = listening ? 0 : specialId;
            bindingModule = null;
            searchFocused = false;
        }
        return y + 38;
    }

    // ------------------------------------------------------------------ INPUT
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

    private void applySlider(int vmx) {
        double f = Math.max(0.0, Math.min(1.0, (vmx - sliderX) / (double) sliderW));
        int v = activeSlider.min + (int) Math.round(f * (activeSlider.max - activeSlider.min));
        if (v != activeSlider.get.getAsInt()) {
            activeSlider.set.accept(v);
        }
    }

    private void setHue(int vmx) {
        double f = Math.max(0.0, Math.min(1.0, (vmx - hueX) / (double) hueW));
        HunterConfig.themeHue = (int) Math.round(f * 360.0);
        HunterConfig.rgb = false;
    }

    private static boolean inRect(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
