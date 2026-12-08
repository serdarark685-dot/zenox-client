package com.elytrahunter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_746;

/**
 * Anarchy visual modules:
 *  - Hole ESP: highlights 1x1 obsidian / bedrock crystal-safe holes.
 *  - Storage ESP: highlights chests, shulker boxes, ender chests, and barrels.
 */
final class AnarchyVisuals {

    private static final class_2350[] HORIZONTAL = {
            class_2350.field_11043, class_2350.field_11035,
            class_2350.field_11034, class_2350.field_11039
    };

    private static final class HoleEntry {
        final class_2338 pos;
        final boolean bedrock;

        HoleEntry(class_2338 pos, boolean bedrock) {
            this.pos = pos;
            this.bedrock = bedrock;
        }
    }

    private static final class StorageEntry {
        final class_2338 pos;
        final int color;
        final String label;

        StorageEntry(class_2338 pos, int color, String label) {
            this.pos = pos;
            this.color = color;
            this.label = label;
        }
    }

    private static final List<HoleEntry> cachedHoles = new ArrayList<>();
    private static final List<StorageEntry> cachedStorages = new ArrayList<>();
    private static long lastHoleScanMs;
    private static long lastStorageScanMs;

    private AnarchyVisuals() {}

    static void draw(class_332 ctx, class_310 mc) {
        class_746 me = mc.field_1724;
        if (me == null || mc.field_1687 == null) return;
        if (!HunterConfig.holeEspEnabled && !HunterConfig.storageEspEnabled) return;

        long now = System.currentTimeMillis();
        if (HunterConfig.holeEspEnabled && now - lastHoleScanMs > 250L) {
            lastHoleScanMs = now;
            scanHoles(mc, me);
        }
        if (HunterConfig.storageEspEnabled && now - lastStorageScanMs > 600L) {
            lastStorageScanMs = now;
            scanStorages(mc, me);
        }

        int sw = mc.method_22683().method_4486();
        int sh = mc.method_22683().method_4502();
        double fov = mc.field_1690.method_41808().method_41753();
        double f = 1.0 / Math.tan(Math.toRadians(fov) / 2.0);
        double aspect = (double) sw / (double) sh;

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

        if (HunterConfig.holeEspEnabled) {
            for (HoleEntry h : cachedHoles) {
                double dx = h.pos.method_10263() + 0.5 - ex;
                double dy = h.pos.method_10264() + 0.1 - ey;
                double dz = h.pos.method_10260() + 0.5 - ez;
                double zc = dx * fx + dy * fy + dz * fz;
                if (zc < 0.5) continue;
                double xc = dx * rx + dz * rz;
                double yc = dx * ux + dy * uy + dz * uz;
                double sx = sw / 2.0 + (xc / zc) * f / aspect * (sw / 2.0);
                double sy = sh / 2.0 - (yc / zc) * f * (sh / 2.0);
                double size = Math.max(6.0, Math.min(28.0, (0.8 / zc) * f * (sh / 2.0)));
                int x1 = (int) Math.round(sx - size);
                int y1 = (int) Math.round(sy - size * 0.45);
                int x2 = (int) Math.round(sx + size);
                int y2 = (int) Math.round(sy + size * 0.45);
                int c = h.bedrock ? 0xCC22FF88 : 0xCCFF44AA;
                box(ctx, x1, y1, x2, y2, c);
            }
        }

        if (HunterConfig.storageEspEnabled) {
            for (StorageEntry s : cachedStorages) {
                double dx = s.pos.method_10263() + 0.5 - ex;
                double dy = s.pos.method_10264() + 0.5 - ey;
                double dz = s.pos.method_10260() + 0.5 - ez;
                double zc = dx * fx + dy * fy + dz * fz;
                if (zc < 0.5) continue;
                double xc = dx * rx + dz * rz;
                double yc = dx * ux + dy * uy + dz * uz;
                double sx = sw / 2.0 + (xc / zc) * f / aspect * (sw / 2.0);
                double sy = sh / 2.0 - (yc / zc) * f * (sh / 2.0);
                double size = Math.max(5.0, Math.min(26.0, (0.75 / zc) * f * (sh / 2.0)));
                int x1 = (int) Math.round(sx - size);
                int y1 = (int) Math.round(sy - size);
                int x2 = (int) Math.round(sx + size);
                int y2 = (int) Math.round(sy + size);
                box(ctx, x1, y1, x2, y2, s.color);
                if (zc < 36.0) {
                    var t = Fx.t(s.label);
                    int lw = mc.field_1772.method_27525(t);
                    ctx.method_51439(mc.field_1772, t, (int) Math.round(sx) - lw / 2, Math.max(0, y1 - 10), s.color, true);
                }
            }
        }
    }

    private static void box(class_332 ctx, int x1, int y1, int x2, int y2, int c) {
        ctx.method_25294(x1, y1, x2, y1 + 1, c);
        ctx.method_25294(x1, y2 - 1, x2, y2, c);
        ctx.method_25294(x1, y1, x1 + 1, y2, c);
        ctx.method_25294(x2 - 1, y1, x2, y2, c);
    }

    private static void scanHoles(class_310 mc, class_746 me) {
        cachedHoles.clear();
        int r = Math.min(18, HunterConfig.holeEspRange);
        class_2338 base = class_2338.method_49637(me.method_23317(), me.method_23318(), me.method_23321());
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    class_2338 p = base.method_10069(dx, dy, dz);
                    if (!mc.field_1687.method_8320(p).method_26215()) continue;
                    if (!mc.field_1687.method_8320(p.method_10084()).method_26215()) continue;
                    class_2680 floor = mc.field_1687.method_8320(p.method_10074());
                    if (!isSafeBlock(floor)) continue;
                    boolean allBedrock = floor.method_27852(class_2246.field_9987);
                    boolean ok = true;
                    for (class_2350 d : HORIZONTAL) {
                        class_2680 side = mc.field_1687.method_8320(p.method_10093(d));
                        if (!isSafeBlock(side)) {
                            ok = false;
                            break;
                        }
                        if (!side.method_27852(class_2246.field_9987)) allBedrock = false;
                    }
                    if (ok) {
                        cachedHoles.add(new HoleEntry(p, allBedrock));
                    }
                }
            }
        }
    }

    private static boolean isSafeBlock(class_2680 st) {
        return st.method_27852(class_2246.field_9987) || st.method_27852(class_2246.field_10540);
    }

    private static void scanStorages(class_310 mc, class_746 me) {
        cachedStorages.clear();
        int r = Math.min(32, HunterConfig.storageEspRange);
        class_2338 base = class_2338.method_49637(me.method_23317(), me.method_23318(), me.method_23321());
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -12; dy <= 16; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    class_2338 p = base.method_10069(dx, dy, dz);
                    class_2680 st = mc.field_1687.method_8320(p);
                    if (st.method_26215()) continue;
                    String key = st.method_26204().method_9518().toLowerCase(Locale.ROOT);
                    if (key.contains("shulker_box")) {
                        cachedStorages.add(new StorageEntry(p, 0xFFFF55FF, "Shulker"));
                    } else if (key.contains("ender_chest")) {
                        cachedStorages.add(new StorageEntry(p, 0xFFAA55FF, "Ender"));
                    } else if (key.contains("chest")) {
                        cachedStorages.add(new StorageEntry(p, 0xFFFFBB33, "Chest"));
                    } else if (key.contains("barrel")) {
                        cachedStorages.add(new StorageEntry(p, 0xFFD09040, "Barrel"));
                    }
                }
            }
        }
    }
}
