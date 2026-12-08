package com.elytrahunter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.class_2338;
import net.minecraft.class_2561;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_742;
import net.minecraft.class_746;

/**
 * Base Finding modules:
 *  - Stash Finder: clusters storage blocks (chests, barrels, shulkers, hoppers, ender chests) and alerts when >= minCount.
 *  - NewChunks: detects freshly generated chunks via flowing surface/cave liquid blocks.
 *  - Spawner ESP: highlights Monster Spawners & Trial Spawners.
 *  - Portal ESP: highlights Nether & End Portals.
 *  - Base Radar: alerts on HUD & chat when another player enters range.
 */
final class BaseFinder {

    private static final class StashCluster {
        final int cx, cy, cz;
        int count;

        StashCluster(int cx, int cy, int cz, int count) {
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
            this.count = count;
        }
    }

    private static final class Marker {
        final class_2338 pos;
        final int color;
        final String label;

        Marker(class_2338 pos, int color, String label) {
            this.pos = pos;
            this.color = color;
            this.label = label;
        }
    }

    private static final List<StashCluster> stashes = new ArrayList<>();
    private static final List<Marker> spawners = new ArrayList<>();
    private static final List<Marker> portals = new ArrayList<>();
    private static final List<class_2338> newChunkMarkers = new ArrayList<>();
    private static final List<Marker> susChunks = new ArrayList<>();
    private static final List<Marker> scannedTargets = new ArrayList<>();

    private static final Set<Long> alertedStashes = new HashSet<>();
    private static final Set<Long> alertedSusChunks = new HashSet<>();
    private static final Set<String> alertedPlayers = new HashSet<>();

    private static long lastScanMs;

    private BaseFinder() {}

    static void tick(class_310 mc) {
        class_746 me = mc.field_1724;
        if (me == null || mc.field_1687 == null) {
            alertedPlayers.clear();
            return;
        }
        if (HunterConfig.baseRadarEnabled) {
            Set<String> present = new HashSet<>();
            for (class_742 o : mc.field_1687.method_18456()) {
                if (o == me || !o.method_5805() || o.method_7325()) continue;
                double d = me.method_5739(o);
                if (d <= HunterConfig.baseRadarRange) {
                    String name = o.method_5477().getString();
                    present.add(name);
                    if (alertedPlayers.add(name)) {
                        me.method_7353(class_2561.method_43470("\u00a7c[Base Radar] \u00a7f" + name + " menzile girdi (" + (int) d + "m)!"), false);
                    }
                }
            }
            alertedPlayers.retainAll(present);
        } else {
            alertedPlayers.clear();
        }
    }

    static void draw(class_332 ctx, class_310 mc) {
        class_746 me = mc.field_1724;
        if (me == null || mc.field_1687 == null) return;

        boolean anyWorld = HunterConfig.stashFinderEnabled || HunterConfig.newChunksEnabled
                || HunterConfig.spawnerEspEnabled || HunterConfig.portalEspEnabled
                || HunterConfig.susChunkEnabled || HunterConfig.chunkScannerEnabled;

        long now = System.currentTimeMillis();
        if (anyWorld && now - lastScanMs > 750L) {
            lastScanMs = now;
            scanWorld(mc, me);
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

        if (HunterConfig.stashFinderEnabled) {
            for (StashCluster sc : stashes) {
                drawPoint(ctx, mc, sc.cx + 0.5, sc.cy + 0.5, sc.cz + 0.5,
                        ex, ey, ez, fx, fy, fz, rx, rz, ux, uy, uz, sw, sh, f, aspect,
                        0xFFFFAA22, "STASH (" + sc.count + ") " + (int) Math.sqrt((sc.cx - ex) * (sc.cx - ex) + (sc.cz - ez) * (sc.cz - ez)) + "m");
            }
        }
        if (HunterConfig.spawnerEspEnabled) {
            for (Marker m : spawners) {
                int dist = (int) Math.sqrt(me.method_5707(new net.minecraft.class_243(m.pos.method_10263() + 0.5, m.pos.method_10264() + 0.5, m.pos.method_10260() + 0.5)));
                drawPoint(ctx, mc, m.pos.method_10263() + 0.5, m.pos.method_10264() + 0.5, m.pos.method_10260() + 0.5,
                        ex, ey, ez, fx, fy, fz, rx, rz, ux, uy, uz, sw, sh, f, aspect,
                        m.color, m.label + " " + dist + "m");
            }
        }
        if (HunterConfig.portalEspEnabled) {
            for (Marker m : portals) {
                int dist = (int) Math.sqrt(me.method_5707(new net.minecraft.class_243(m.pos.method_10263() + 0.5, m.pos.method_10264() + 0.5, m.pos.method_10260() + 0.5)));
                drawPoint(ctx, mc, m.pos.method_10263() + 0.5, m.pos.method_10264() + 0.5, m.pos.method_10260() + 0.5,
                        ex, ey, ez, fx, fy, fz, rx, rz, ux, uy, uz, sw, sh, f, aspect,
                        m.color, m.label + " " + dist + "m");
            }
        }
        if (HunterConfig.newChunksEnabled) {
            for (class_2338 cpos : newChunkMarkers) {
                drawPoint(ctx, mc, cpos.method_10263() + 8.0, me.method_23318(), cpos.method_10260() + 8.0,
                        ex, ey, ez, fx, fy, fz, rx, rz, ux, uy, uz, sw, sh, f, aspect,
                        0xCC33DDFF, "NEW CHUNK");
            }
        }
        if (HunterConfig.susChunkEnabled) {
            for (Marker m : susChunks) {
                int dist = (int) Math.sqrt((m.pos.method_10263() - ex) * (m.pos.method_10263() - ex) + (m.pos.method_10260() - ez) * (m.pos.method_10260() - ez));
                drawPoint(ctx, mc, m.pos.method_10263() + 8.0, m.pos.method_10264(), m.pos.method_10260() + 8.0,
                        ex, ey, ez, fx, fy, fz, rx, rz, ux, uy, uz, sw, sh, f, aspect,
                        m.color, m.label + " " + dist + "m");
            }
        }
        if (HunterConfig.chunkScannerEnabled) {
            for (Marker m : scannedTargets) {
                int dist = (int) Math.sqrt((m.pos.method_10263() - ex) * (m.pos.method_10263() - ex) + (m.pos.method_10260() - ez) * (m.pos.method_10260() - ez));
                drawPoint(ctx, mc, m.pos.method_10263() + 0.5, m.pos.method_10264() + 0.5, m.pos.method_10260() + 0.5,
                        ex, ey, ez, fx, fy, fz, rx, rz, ux, uy, uz, sw, sh, f, aspect,
                        m.color, m.label + " " + dist + "m");
            }
        }

        if (HunterConfig.baseRadarEnabled) {
            class_742 nearest = CombatUtil.nearestTarget(mc, me, HunterConfig.baseRadarRange);
            if (nearest != null) {
                int d = (int) me.method_5739(nearest);
                String warn = "BASE RADAR: " + nearest.method_5477().getString() + " (" + d + "m)";
                var txt = Fx.b(warn);
                int tw = mc.field_1772.method_27525(txt);
                int bx = sw / 2 - tw / 2 - 10;
                ctx.method_25294(bx, 12, bx + tw + 20, 30, 0xCC991122);
                ctx.method_51439(mc.field_1772, txt, sw / 2 - tw / 2, 17, 0xFFFFFFFF, true);
            }
        }
    }

    private static void drawPoint(class_332 ctx, class_310 mc, double wx, double wy, double wz,
                                  double ex, double ey, double ez,
                                  double fx, double fy, double fz,
                                  double rx, double rz,
                                  double ux, double uy, double uz,
                                  int sw, int sh, double f, double aspect,
                                  int color, String label) {
        double dx = wx - ex;
        double dy = wy - ey;
        double dz = wz - ez;
        double zc = dx * fx + dy * fy + dz * fz;
        if (zc < 0.5) return;
        double xc = dx * rx + dz * rz;
        double yc = dx * ux + dy * uy + dz * uz;
        double sx = sw / 2.0 + (xc / zc) * f / aspect * (sw / 2.0);
        double sy = sh / 2.0 - (yc / zc) * f * (sh / 2.0);
        double size = Math.max(6.0, Math.min(26.0, (0.85 / zc) * f * (sh / 2.0)));
        int x1 = (int) Math.round(sx - size);
        int y1 = (int) Math.round(sy - size);
        int x2 = (int) Math.round(sx + size);
        int y2 = (int) Math.round(sy + size);

        ctx.method_25294(x1, y1, x2, y1 + 1, color);
        ctx.method_25294(x1, y2 - 1, x2, y2, color);
        ctx.method_25294(x1, y1, x1 + 1, y2, color);
        ctx.method_25294(x2 - 1, y1, x2, y2, color);

        var t = Fx.t(label);
        int lw = mc.field_1772.method_27525(t);
        ctx.method_51439(mc.field_1772, t, (int) Math.round(sx) - lw / 2, Math.max(0, y1 - 11), color, true);
    }

    private static void scanWorld(class_310 mc, class_746 me) {
        stashes.clear();
        spawners.clear();
        portals.clear();
        newChunkMarkers.clear();
        susChunks.clear();
        scannedTargets.clear();

        int maxR = 28;
        if (HunterConfig.stashFinderEnabled) maxR = Math.max(maxR, Math.min(44, HunterConfig.stashRange));
        if (HunterConfig.spawnerEspEnabled) maxR = Math.max(maxR, Math.min(44, HunterConfig.spawnerEspRange));
        if (HunterConfig.portalEspEnabled) maxR = Math.max(maxR, Math.min(44, HunterConfig.portalEspRange));
        if (HunterConfig.susChunkEnabled) maxR = Math.max(maxR, Math.min(44, HunterConfig.susChunkRange));
        if (HunterConfig.chunkScannerEnabled) maxR = Math.max(maxR, Math.min(44, HunterConfig.chunkScannerRange));

        class_2338 base = class_2338.method_49637(me.method_23317(), me.method_23318(), me.method_23321());
        List<class_2338> storageBlocks = new ArrayList<>();
        Set<Long> seenNewChunks = new HashSet<>();
        Map<Long, Integer> susCounts = new HashMap<>();
        Map<Long, class_2338> susSample = new HashMap<>();

        int step = 1;
        for (int dx = -maxR; dx <= maxR; dx += step) {
            for (int dy = -20; dy <= 24; dy += step) {
                for (int dz = -maxR; dz <= maxR; dz += step) {
                    class_2338 p = base.method_10069(dx, dy, dz);
                    class_2680 st = mc.field_1687.method_8320(p);
                    if (st.method_26215()) continue;
                    String key = st.method_26204().method_9518().toLowerCase(Locale.ROOT);

                    if (HunterConfig.stashFinderEnabled && isStashBlock(key)) {
                        storageBlocks.add(p);
                    }
                    if (HunterConfig.spawnerEspEnabled && key.contains("spawner")) {
                        spawners.add(new Marker(p, 0xFFFF3355, "Spawner"));
                    }
                    if (HunterConfig.portalEspEnabled && (key.contains("nether_portal") || key.contains("end_portal"))) {
                        portals.add(new Marker(p, 0xFFDD33FF, "Portal"));
                    }
                    if (HunterConfig.newChunksEnabled && (key.contains("water") || key.contains("lava")) && !st.method_26227().method_15771()) {
                        long chunkKey = (((long) (p.method_10263() >> 4)) << 32) | ((p.method_10260() >> 4) & 0xFFFFFFFFL);
                        if (seenNewChunks.add(chunkKey)) {
                            newChunkMarkers.add(new class_2338((p.method_10263() >> 4) << 4, p.method_10264(), (p.method_10260() >> 4) << 4));
                        }
                    }
                    if (HunterConfig.susChunkEnabled && isSusBlock(key, p.method_10264())) {
                        long chunkKey = (((long) (p.method_10263() >> 4)) << 32) | ((p.method_10260() >> 4) & 0xFFFFFFFFL);
                        susCounts.put(chunkKey, susCounts.getOrDefault(chunkKey, 0) + 1);
                        susSample.putIfAbsent(chunkKey, new class_2338((p.method_10263() >> 4) << 4, p.method_10264(), (p.method_10260() >> 4) << 4));
                    }
                    if (HunterConfig.chunkScannerEnabled && scannedTargets.size() < 40) {
                        String scanLbl = matchScanner(key);
                        if (scanLbl != null) {
                            scannedTargets.add(new Marker(p, 0xFF44FFBB, scanLbl));
                        }
                    }
                }
            }
        }

        if (HunterConfig.stashFinderEnabled && !storageBlocks.isEmpty()) {
            for (class_2338 sb : storageBlocks) {
                boolean added = false;
                for (StashCluster sc : stashes) {
                    int ddx = sb.method_10263() - sc.cx;
                    int ddy = sb.method_10264() - sc.cy;
                    int ddz = sb.method_10260() - sc.cz;
                    if (ddx * ddx + ddy * ddy + ddz * ddz <= 144) {
                        sc.count++;
                        added = true;
                        break;
                    }
                }
                if (!added) {
                    stashes.add(new StashCluster(sb.method_10263(), sb.method_10264(), sb.method_10260(), 1));
                }
            }
            stashes.removeIf(sc -> sc.count < HunterConfig.stashMinCount);
            for (StashCluster sc : stashes) {
                long key = (((long) (sc.cx >> 4)) << 32) | ((sc.cz >> 4) & 0xFFFFFFFFL);
                if (alertedStashes.add(key)) {
                    me.method_7353(class_2561.method_43470("\u00a76[Stash Finder] \u00a7f" + sc.count + " depolama blo\u011fu bulundu: " + sc.cx + ", " + sc.cy + ", " + sc.cz), false);
                }
            }
        }
        if (HunterConfig.susChunkEnabled) {
            for (Map.Entry<Long, Integer> e : susCounts.entrySet()) {
                if (e.getValue() >= HunterConfig.susChunkMinBlocks) {
                    class_2338 pos = susSample.get(e.getKey());
                    susChunks.add(new Marker(pos, 0xFFFF6622, "SUS CHUNK (" + e.getValue() + ")"));
                    if (alertedSusChunks.add(e.getKey())) {
                        me.method_7353(class_2561.method_43470("\u00a7e[Sus Chunk] \u00a7f" + e.getValue() + " \u015f\u00fcpheli blok: " + pos.method_10263() + ", " + pos.method_10260()), false);
                    }
                }
            }
        }
    }

    private static boolean isSusBlock(String key, int y) {
        if (key.contains("torch") || key.contains("crafting_table") || key.contains("furnace")
                || key.contains("anvil") || key.contains("enchanting_table") || key.contains("beacon")
                || key.contains("ender_chest") || key.contains("shulker_box") || key.contains("deepslate_bricks")) {
            return true;
        }
        return y < 56 && (key.contains("cobblestone") || key.contains("planks"));
    }

    private static String matchScanner(String key) {
        if (HunterConfig.chunkScannerMode == 0) {
            if (key.contains("beacon")) return "Beacon";
            if (key.contains("enchanting_table")) return "Enchant";
            if (key.contains("anvil")) return "Anvil";
            if (key.contains("respawn_anchor")) return "Anchor";
            if (key.contains("hopper")) return "Hopper";
            return null;
        }
        if (HunterConfig.chunkScannerMode == 1) {
            if (key.contains("ancient_debris")) return "Debris";
            if (key.contains("netherite_block")) return "Netherite";
            if (key.contains("diamond_ore")) return "Diamond";
            if (key.contains("diamond_block")) return "DiaBlock";
            if (key.contains("emerald")) return "Emerald";
            return null;
        }
        if (key.contains("obsidian") || key.contains("rail") || key.contains("ladder")) {
            return "Yapi";
        }
        return null;
    }

    private static boolean isStashBlock(String key) {
        return key.contains("chest") || key.contains("barrel") || key.contains("shulker_box")
                || key.contains("hopper") || key.contains("dispenser") || key.contains("dropper");
    }
}
