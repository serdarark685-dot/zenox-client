package com.elytrahunter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Anarchy visual modules:
 *  - Hole ESP: highlights 1x1 obsidian / bedrock crystal-safe holes.
 *  - Storage ESP: highlights chests, shulker boxes, ender chests, and barrels.
 */
final class AnarchyVisuals {

    private static final Direction[] HORIZONTAL = {
            Direction.NORTH, Direction.SOUTH,
            Direction.EAST, Direction.WEST
    };

    private static final class HoleEntry {
        final BlockPos pos;
        final boolean bedrock;

        HoleEntry(BlockPos pos, boolean bedrock) {
            this.pos = pos;
            this.bedrock = bedrock;
        }
    }

    private static final class StorageEntry {
        final BlockPos pos;
        final int color;
        final String label;

        StorageEntry(BlockPos pos, int color, String label) {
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

    static void draw(DrawContext ctx, MinecraftClient mc) {
        ClientPlayerEntity me = mc.player;
        if (me == null || mc.world == null) return;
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

        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        double fov = mc.options.getFov().getValue();
        double f = 1.0 / Math.tan(Math.toRadians(fov) / 2.0);
        double aspect = (double) sw / (double) sh;

        double yr = Math.toRadians(me.getYaw());
        double pr = Math.toRadians(me.getPitch());
        double fx = -Math.sin(yr) * Math.cos(pr);
        double fy = -Math.sin(pr);
        double fz = Math.cos(yr) * Math.cos(pr);
        double rx = -Math.cos(yr);
        double rz = -Math.sin(yr);
        double ux = -rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy;
        double ex = me.getX();
        double ey = me.getEyeY();
        double ez = me.getZ();

        if (HunterConfig.holeEspEnabled) {
            for (HoleEntry h : cachedHoles) {
                double dx = h.pos.getX() + 0.5 - ex;
                double dy = h.pos.getY() + 0.1 - ey;
                double dz = h.pos.getZ() + 0.5 - ez;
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
                double dx = s.pos.getX() + 0.5 - ex;
                double dy = s.pos.getY() + 0.5 - ey;
                double dz = s.pos.getZ() + 0.5 - ez;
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
                    int lw = mc.textRenderer.getWidth(t);
                    ctx.drawText(mc.textRenderer, t, (int) Math.round(sx) - lw / 2, Math.max(0, y1 - 10), s.color, true);
                }
            }
        }
    }

    private static void box(DrawContext ctx, int x1, int y1, int x2, int y2, int c) {
        ctx.fill(x1, y1, x2, y1 + 1, c);
        ctx.fill(x1, y2 - 1, x2, y2, c);
        ctx.fill(x1, y1, x1 + 1, y2, c);
        ctx.fill(x2 - 1, y1, x2, y2, c);
    }

    private static void scanHoles(MinecraftClient mc, ClientPlayerEntity me) {
        cachedHoles.clear();
        int r = Math.min(18, HunterConfig.holeEspRange);
        BlockPos base = BlockPos.ofFloored(me.getX(), me.getY(), me.getZ());
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos p = base.add(dx, dy, dz);
                    if (!mc.world.getBlockState(p).isAir()) continue;
                    if (!mc.world.getBlockState(p.up()).isAir()) continue;
                    BlockState floor = mc.world.getBlockState(p.down());
                    if (!isSafeBlock(floor)) continue;
                    boolean allBedrock = floor.isOf(Blocks.BEDROCK);
                    boolean ok = true;
                    for (Direction d : HORIZONTAL) {
                        BlockState side = mc.world.getBlockState(p.offset(d));
                        if (!isSafeBlock(side)) {
                            ok = false;
                            break;
                        }
                        if (!side.isOf(Blocks.BEDROCK)) allBedrock = false;
                    }
                    if (ok) {
                        cachedHoles.add(new HoleEntry(p, allBedrock));
                    }
                }
            }
        }
    }

    private static boolean isSafeBlock(BlockState st) {
        return st.isOf(Blocks.BEDROCK) || st.isOf(Blocks.OBSIDIAN);
    }

    private static void scanStorages(MinecraftClient mc, ClientPlayerEntity me) {
        cachedStorages.clear();
        int r = Math.min(32, HunterConfig.storageEspRange);
        BlockPos base = BlockPos.ofFloored(me.getX(), me.getY(), me.getZ());
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -12; dy <= 16; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos p = base.add(dx, dy, dz);
                    BlockState st = mc.world.getBlockState(p);
                    if (st.isAir()) continue;
                    String key = st.getBlock().getTranslationKey().toLowerCase(Locale.ROOT);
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
