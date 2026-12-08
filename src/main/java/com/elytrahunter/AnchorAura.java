package com.elytrahunter;

import java.util.List;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1661;
import net.minecraft.class_1802;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_3489;
import net.minecraft.class_4969;
import net.minecraft.class_742;
import net.minecraft.class_746;

/**
 * Anchor Aura ("safe anchor" + "shieldless / kalkansız mod").
 *
 * Normal mode: glowstone shield (1 or 2 high) + respawn anchor + charge + explode.
 * Shieldless mode (anchorNoShield): skips glowstone shield completely, places respawn anchor directly near target, charges & explodes.
 */
final class AnchorAura {

    private enum Step { IDLE, SHIELD_LOW, SHIELD_HIGH, ANCHOR, CHARGE, EXPLODE }

    private enum Result { ADVANCE, ACTED, FAIL }

    private static final class_2350[] HORIZONTAL = {class_2350.field_11043, class_2350.field_11035, class_2350.field_11034, class_2350.field_11039};

    private static Step step = Step.IDLE;
    private static class_2338 low;
    private static class_2338 high;
    private static class_2338 anchor;
    private static double acc;
    private static int fails;
    private static int cooldown;

    private AnchorAura() {}

    private static void reset() {
        step = Step.IDLE;
        acc = 0.0;
        fails = 0;
    }

    /** @return true when a click was sent this tick. */
    static boolean tick(class_310 mc) {
        class_746 p = mc.field_1724;
        if (!HunterConfig.anchorEnabled || p == null || mc.field_1687 == null
                || mc.field_1761 == null || mc.field_1755 != null) {
            reset();
            cooldown = 0;
            return false;
        }
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        class_1661 inv = p.method_31548();
        int glow = CombatUtil.findHotbar(inv, class_1802.field_8801);
        int anchorSlot = CombatUtil.findHotbar(inv, class_1802.field_23141);
        if (glow < 0 || anchorSlot < 0) {
            reset();
            return false;
        }

        acc = Math.min(acc + HunterConfig.anchorSpeed / 20.0, 1.0);
        if (acc < 1.0) return false;

        if (step == Step.IDLE) {
            class_742 target = CombatUtil.nearestTarget(mc, p, HunterConfig.anchorRange);
            if (target == null) return false;
            if (HunterConfig.anchorNoShield) {
                if (!pickNoShieldLayout(mc, p, target)) return false;
                step = Step.ANCHOR;
            } else {
                if (!pickLayout(mc, p, target)) return false;
                step = Step.SHIELD_LOW;
            }
            fails = 0;
        }

        for (int guard = 0; guard < 8; guard++) {
            Result r = stepOnce(mc, p, inv, glow, anchorSlot);
            if (r == Result.ADVANCE) continue;
            if (r == Result.ACTED) {
                acc -= 1.0;
                return true;
            }
            return false;
        }
        return false;
    }

    /** Shieldless mode: picks the best unobstructed anchor spot closest to the target within reach. */
    private static boolean pickNoShieldLayout(class_310 mc, class_746 p, class_742 target) {
        class_243 eye = CombatUtil.eye(p);
        class_2338 tFeet = class_2338.method_49637(target.method_23317(), target.method_23318(), target.method_23321());
        class_2338 best = null;
        double bestDist2 = 1.0E9;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    class_2338 cand = tFeet.method_10069(dx, dy, dz);
                    if (!freeOr(mc, cand, class_2246.field_23152)) continue;
                    if (blockedByEntity(mc, cand)) continue;
                    double cx = cand.method_10263() + 0.5;
                    double cy = cand.method_10264() + 0.5;
                    double cz = cand.method_10260() + 0.5;
                    double reachSq = (cx - eye.field_1352) * (cx - eye.field_1352)
                            + (cy - eye.field_1351) * (cy - eye.field_1351)
                            + (cz - eye.field_1350) * (cz - eye.field_1350);
                    if (reachSq > CombatUtil.PLACE_REACH * CombatUtil.PLACE_REACH) continue;
                    if (!mc.field_1687.method_8320(cand).method_27852(class_2246.field_23152) && !hasSupport(mc, cand)) continue;
                    double d2 = target.method_5707(new class_243(cx, cy, cz));
                    if (d2 < bestDist2) {
                        bestDist2 = d2;
                        best = cand;
                    }
                }
            }
        }
        if (best == null) return false;
        anchor = best;
        low = null;
        high = null;
        return true;
    }

    private static boolean hasSupport(class_310 mc, class_2338 pos) {
        for (class_2350 d : class_2350.values()) {
            class_2680 ns = mc.field_1687.method_8320(pos.method_10093(d));
            if (!ns.method_26215() && !ns.method_45474()) return true;
        }
        return false;
    }

    /** Picks the horizontal direction closest to the target where the shield and the anchor fit. */
    private static boolean pickLayout(class_310 mc, class_746 p, class_742 target) {
        class_2338 feet = class_2338.method_49637(p.method_23317(), p.method_23318(), p.method_23321());
        double tx = target.method_23317() - p.method_23317();
        double tz = target.method_23321() - p.method_23321();
        class_2350 best = null;
        double bestScore = -1.0E9;
        for (class_2350 d : HORIZONTAL) {
            class_2338 l = feet.method_10093(d);
            class_2338 a = feet.method_10079(d, 2);
            if (!freeOr(mc, l, class_2246.field_10171) || !freeOr(mc, a, class_2246.field_23152)) continue;
            if (blockedByEntity(mc, l) || blockedByEntity(mc, a)) continue;
            double score = tx * d.method_10148() + tz * d.method_10165();
            if (score > bestScore) {
                bestScore = score;
                best = d;
            }
        }
        if (best == null) return false;
        low = feet.method_10093(best);
        high = low.method_10084();
        anchor = feet.method_10079(best, 2);
        return true;
    }

    private static boolean freeOr(class_310 mc, class_2338 pos, net.minecraft.class_2248 already) {
        class_2680 st = mc.field_1687.method_8320(pos);
        return st.method_26215() || st.method_45474() || st.method_27852(already);
    }

    private static boolean blockedByEntity(class_310 mc, class_2338 pos) {
        List<class_1297> list = mc.field_1687.method_8333(null, new class_238(pos), e -> e instanceof class_1309 && e.method_5805());
        return !list.isEmpty();
    }

    private static Result stepOnce(class_310 mc, class_746 p, class_1661 inv, int glow, int anchorSlot) {
        boolean rot = HunterConfig.anchorRotate;
        switch (step) {
            case SHIELD_LOW: {
                if (HunterConfig.anchorNoShield || low == null) {
                    step = Step.ANCHOR;
                    return Result.ADVANCE;
                }
                if (mc.field_1687.method_8320(low).method_27852(class_2246.field_10171)) {
                    step = HunterConfig.anchorDoubleShield ? Step.SHIELD_HIGH : Step.ANCHOR;
                    return Result.ADVANCE;
                }
                if (CombatUtil.placeBlock(mc, p, low, glow, rot)) {
                    fails = 0;
                    return Result.ACTED;
                }
                return fail();
            }
            case SHIELD_HIGH: {
                if (HunterConfig.anchorNoShield || high == null) {
                    step = Step.ANCHOR;
                    return Result.ADVANCE;
                }
                if (mc.field_1687.method_8320(high).method_27852(class_2246.field_10171)) {
                    step = Step.ANCHOR;
                    return Result.ADVANCE;
                }
                if (CombatUtil.placeBlock(mc, p, high, glow, rot)) {
                    fails = 0;
                    return Result.ACTED;
                }
                return fail();
            }
            case ANCHOR: {
                class_2680 st = mc.field_1687.method_8320(anchor);
                if (st.method_27852(class_2246.field_23152)) {
                    step = Step.CHARGE;
                    return Result.ADVANCE;
                }
                if (CombatUtil.placeBlock(mc, p, anchor, anchorSlot, rot)) {
                    fails = 0;
                    return Result.ACTED;
                }
                return fail();
            }
            case CHARGE: {
                class_2680 st = mc.field_1687.method_8320(anchor);
                if (!st.method_27852(class_2246.field_23152)) {
                    step = Step.ANCHOR;
                    return fail();
                }
                if (st.method_11654(class_4969.field_23153) >= 1) {
                    step = Step.EXPLODE;
                    return Result.ADVANCE;
                }
                CombatUtil.useOnBlock(mc, p, anchor, class_2350.field_11036, glow, rot);
                return Result.ACTED;
            }
            case EXPLODE: {
                class_2680 st = mc.field_1687.method_8320(anchor);
                if (!st.method_27852(class_2246.field_23152)) {
                    reset();
                    return Result.FAIL;
                }
                int use = nonGlowstoneSlot(inv);
                CombatUtil.useOnBlock(mc, p, anchor, class_2350.field_11036, use, rot);
                reset();
                cooldown = HunterConfig.anchorNoShield ? 5 : 8;
                return Result.ACTED;
            }
            default:
                reset();
                return Result.FAIL;
        }
    }

    private static Result fail() {
        if (++fails > 6) reset();
        return Result.FAIL;
    }

    private static int nonGlowstoneSlot(class_1661 inv) {
        int sword = -1;
        int other = -1;
        for (int i = 0; i < 9; i++) {
            if (inv.method_5438(i).method_31574(class_1802.field_8801)) continue;
            if (inv.method_5438(i).method_7960()) return i;
            if (sword < 0 && inv.method_5438(i).method_31573(class_3489.field_42611)) sword = i;
            if (other < 0) other = i;
        }
        if (sword >= 0) return sword;
        return other >= 0 ? other : inv.method_67532();
    }
}
