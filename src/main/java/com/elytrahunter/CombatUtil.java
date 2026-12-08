package com.elytrahunter;

import net.minecraft.class_1267;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_3532;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_742;
import net.minecraft.class_746;

/** Shared helpers for Anchor Aura / Crystal Aura / Auto Totem. */
final class CombatUtil {

    /** Block interaction distance the server accepts is about 4.5 (+1 slack); stay inside it. */
    static final double PLACE_REACH = 4.5;

    private CombatUtil() {}

    static class_243 eye(class_1297 e) {
        return new class_243(e.method_23317(), e.method_23320(), e.method_23321());
    }

    static double dist2(class_1297 e, class_243 v) {
        double dx = e.method_23317() - v.field_1352;
        double dy = e.method_23318() - v.field_1351;
        double dz = e.method_23321() - v.field_1350;
        return dx * dx + dy * dy + dz * dz;
    }

    static int findHotbar(class_1661 inv, class_1792 item) {
        for (int i = 0; i < 9; i++) {
            if (inv.method_5438(i).method_31574(item)) return i;
        }
        return -1;
    }

    static class_742 nearestTarget(class_310 mc, class_746 p, double range) {
        class_742 best = null;
        double bestDist = range;
        for (class_742 other : mc.field_1687.method_18456()) {
            if (other == p) continue;
            if (!other.method_5805() || other.method_7325()) continue;
            double d = p.method_5739(other);
            if (d < bestDist) {
                bestDist = d;
                best = other;
            }
        }
        return best;
    }

    /** Distance from a point to the closest point of a hitbox. */
    static double reachDistance(class_243 from, class_238 box) {
        double x = class_3532.method_15350(from.field_1352, box.field_1323, box.field_1320);
        double y = class_3532.method_15350(from.field_1351, box.field_1322, box.field_1325);
        double z = class_3532.method_15350(from.field_1350, box.field_1321, box.field_1324);
        return from.method_1022(new class_243(x, y, z));
    }

    private static boolean hasSilentRot;
    private static float savedYaw;
    private static float savedPitch;
    private static float savedPrevYaw;
    private static float savedPrevPitch;

    /**
     * Silent server-side rotation: sets player yaw/pitch for the current tick's movement packet,
     * then restoreSilentRotation() restores the camera angles in END_CLIENT_TICK before rendering.
     */
    static void lookAt(class_746 p, class_243 to) {
        if (!hasSilentRot) {
            savedYaw = p.method_36454();
            savedPitch = p.method_36455();
            savedPrevYaw = p.field_5982;
            savedPrevPitch = p.field_6004;
            hasSilentRot = true;
        }
        class_243 from = eye(p);
        double dx = to.field_1352 - from.field_1352;
        double dy = to.field_1351 - from.field_1351;
        double dz = to.field_1350 - from.field_1350;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (class_3532.method_15349(dz, dx) * 180.0 / Math.PI) - 90.0f;
        float pitch = class_3532.method_15363((float) (-(class_3532.method_15349(dy, horizontal) * 180.0 / Math.PI)), -90.0f, 90.0f);
        p.method_36456(yaw);
        p.method_36457(pitch);
    }

    static void restoreSilentRotation(class_746 p) {
        if (!hasSilentRot) return;
        hasSilentRot = false;
        if (p == null) return;
        p.method_36456(savedYaw);
        p.method_36457(savedPitch);
        p.field_5982 = savedPrevYaw;
        p.field_6004 = savedPrevPitch;
    }

    /**
     * Places the item in the given hotbar slot at pos by clicking an adjacent solid block.
     * Switches to the slot, clicks, switches back. Returns true when a click was sent.
     */
    static boolean placeBlock(class_310 mc, class_746 p, class_2338 pos, int slot, boolean rotate) {
        class_2680 st = mc.field_1687.method_8320(pos);
        if (!st.method_26215() && !st.method_45474()) return false;
        class_243 eye = eye(p);
        for (class_2350 d : class_2350.values()) {
            class_2338 nb = pos.method_10093(d);
            class_2680 ns = mc.field_1687.method_8320(nb);
            if (ns.method_26215() || ns.method_45474()) continue;
            class_2350 face = d.method_10153();
            class_243 hit = new class_243(nb.method_10263() + 0.5 + face.method_10148() * 0.5,
                    nb.method_10264() + 0.5 + face.method_10164() * 0.5,
                    nb.method_10260() + 0.5 + face.method_10165() * 0.5);
            if (eye.method_1022(hit) > PLACE_REACH) continue;
            class_1661 inv = p.method_31548();
            int previous = inv.method_67532();
            inv.method_61496(slot);
            if (rotate) lookAt(p, hit);
            mc.field_1761.method_2896(p, class_1268.field_5808, new class_3965(hit, face, nb, false));
            p.method_6104(class_1268.field_5808);
            inv.method_61496(previous);
            return true;
        }
        return false;
    }

    /** Right-click a specific face of an existing block with the item in the given hotbar slot. */
    static void useOnBlock(class_310 mc, class_746 p, class_2338 block, class_2350 face, int slot, boolean rotate) {
        class_243 hit = new class_243(block.method_10263() + 0.5 + face.method_10148() * 0.5,
                block.method_10264() + 0.5 + face.method_10164() * 0.5,
                block.method_10260() + 0.5 + face.method_10165() * 0.5);
        class_1661 inv = p.method_31548();
        int previous = inv.method_67532();
        inv.method_61496(slot);
        if (rotate) lookAt(p, hit);
        mc.field_1761.method_2896(p, class_1268.field_5808, new class_3965(hit, face, block, false));
        p.method_6104(class_1268.field_5808);
        inv.method_61496(previous);
    }

    // ------------------------------------------------------------------ explosion damage estimate
    /**
     * Fraction (0..1) of the target's hitbox that an explosion at src can "see".
     * Same sampling grid as vanilla; any block in between blocks that ray.
     */
    static float exposure(class_310 mc, class_243 src, class_1297 e) {
        class_238 box = e.method_5829();
        double dx = 1.0 / ((box.field_1320 - box.field_1323) * 2.0 + 1.0);
        double dy = 1.0 / ((box.field_1325 - box.field_1322) * 2.0 + 1.0);
        double dz = 1.0 / ((box.field_1324 - box.field_1321) * 2.0 + 1.0);
        double ox = (1.0 - Math.floor(1.0 / dx) * dx) / 2.0;
        double oz = (1.0 - Math.floor(1.0 / dz) * dz) / 2.0;
        int seen = 0;
        int total = 0;
        for (double u = 0.0; u <= 1.0; u += dx) {
            for (double v = 0.0; v <= 1.0; v += dy) {
                for (double w = 0.0; w <= 1.0; w += dz) {
                    class_243 point = new class_243(
                            class_3532.method_16436(u, box.field_1323, box.field_1320) + ox,
                            class_3532.method_16436(v, box.field_1322, box.field_1325),
                            class_3532.method_16436(w, box.field_1321, box.field_1324) + oz);
                    class_3965 r = mc.field_1687.method_17742(new class_3959(point, src,
                            class_3959.class_3960.field_17558, class_3959.class_242.field_1348, e));
                    if (r.method_17783() == class_239.class_240.field_1333) seen++;
                    total++;
                }
            }
        }
        return total == 0 ? 0.0f : (float) seen / (float) total;
    }

    /**
     * Estimated damage an explosion of the given power at src does to e
     * (distance + exposure + difficulty + armor; enchantments / effects are ignored).
     * End crystal = power 6, respawn anchor = power 5.
     */
    static float explosionDamage(class_310 mc, class_243 src, class_1309 e, float power) {
        double d = Math.sqrt(dist2(e, src)) / (power * 2.0);
        if (d > 1.0) return 0.0f;
        double impact = (1.0 - d) * exposure(mc, src, e);
        float dmg = (float) ((impact * impact + impact) / 2.0 * 7.0 * power * 2.0 + 1.0);
        dmg = scale(mc, dmg);
        float armor = e.method_6096();
        dmg = dmg * (1.0f - class_3532.method_15363(Math.max(armor / 5.0f, armor - dmg / 2.0f), 0.0f, 20.0f) / 25.0f);
        return Math.max(0.0f, dmg);
    }

    /** Upper bound without exposure / armor (used to throw away hopeless candidates cheaply). */
    static float cheapDamage(class_310 mc, double dist, float power) {
        double d = dist / (power * 2.0);
        if (d > 1.0) return 0.0f;
        double impact = 1.0 - d;
        float dmg = (float) ((impact * impact + impact) / 2.0 * 7.0 * power * 2.0 + 1.0);
        return scale(mc, dmg);
    }

    private static float scale(class_310 mc, float dmg) {
        class_1267 diff = mc.field_1687.method_8407();
        if (diff == class_1267.field_5801) return 0.0f;
        if (diff == class_1267.field_5805) return Math.min(dmg / 2.0f + 1.0f, dmg);
        if (diff == class_1267.field_5807) return dmg * 1.5f;
        return dmg;
    }
}
