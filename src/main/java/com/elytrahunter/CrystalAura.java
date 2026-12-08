package com.elytrahunter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1511;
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
import net.minecraft.class_3965;
import net.minecraft.class_640;
import net.minecraft.class_742;
import net.minecraft.class_746;

/**
 * Crystal Aura + Crystal Optimizer.
 *
 * Crystal Optimizer eliminates the ping bottleneck during crystal PvP:
 * when a crystal is attacked on the client, its entity ID is marked broken immediately
 * so placeCrystal() does not wait for the server's entity-destroy packet (1x RTT)
 * before placing the next crystal on the same obsidian/bedrock block.
 */
final class CrystalAura {

    private static final double BREAK_REACH = 3.9;
    private static final float POWER = 6.0f;

    private static double breakAcc;
    private static double placeAcc;
    private static final Map<Integer, Long> brokenCrystals = new HashMap<>();

    private CrystalAura() {}

    private static final class Cand {
        final class_2338 pos;
        final double cheap;

        Cand(class_2338 pos, double cheap) {
            this.pos = pos;
            this.cheap = cheap;
        }
    }

    private static long getPingMs(class_310 mc, class_746 p) {
        if (mc.method_1562() != null && p != null) {
            class_640 entry = mc.method_1562().method_2871(p.method_5667());
            if (entry != null && entry.method_2959() > 0) {
                return entry.method_2959();
            }
        }
        return 100L;
    }

    private static void pruneBroken(long now, long ttlMs) {
        Iterator<Map.Entry<Integer, Long>> it = brokenCrystals.entrySet().iterator();
        while (it.hasNext()) {
            if (now - it.next().getValue() > ttlMs) {
                it.remove();
            }
        }
    }

    private static boolean isBroken(int entityId) {
        return HunterConfig.crystalOptimizer && brokenCrystals.containsKey(entityId);
    }

    /** @return true when something was done this tick (so other logic leaves rotation / hotbar alone). */
    static boolean tick(class_310 mc) {
        class_746 p = mc.field_1724;
        if (!HunterConfig.crystalEnabled || p == null || mc.field_1687 == null
                || mc.field_1761 == null || mc.field_1755 != null) {
            breakAcc = 0.0;
            placeAcc = 0.0;
            brokenCrystals.clear();
            return false;
        }

        long now = System.currentTimeMillis();
        long pingMs = HunterConfig.crystalPingSync ? getPingMs(mc, p) : 100L;
        pruneBroken(now, Math.max(180L, pingMs + 90L));

        breakAcc = Math.min(breakAcc + HunterConfig.crystalBreakSpeed / 20.0, 1.0);
        placeAcc = Math.min(placeAcc + HunterConfig.crystalPlaceSpeed / 20.0, 1.0);

        class_742 target = CombatUtil.nearestTarget(mc, p, 14.0);
        if (target == null) return false;

        class_243 eye = CombatUtil.eye(p);
        boolean acted = false;

        if (HunterConfig.hitCrystal && swordHit(mc, p, target, eye)) {
            acted = true;
        }
        boolean brokeNow = false;
        if (breakAcc >= 1.0 && breakCrystal(mc, p, eye, now)) {
            breakAcc -= 1.0;
            acted = true;
            brokeNow = true;
        }
        // With Crystal Optimizer on, if we just broke a crystal and placeAcc is ready (or ping-sync boosts it), place immediately.
        if (HunterConfig.crystalOptimizer && brokeNow && placeAcc < 1.0 && HunterConfig.crystalPlaceSpeed >= 18) {
            placeAcc = 1.0;
        }
        if (placeAcc >= 1.0 && placeCrystal(mc, p, eye, target)) {
            placeAcc -= 1.0;
            acted = true;
        }
        return acted;
    }

    // ------------------------------------------------------------------ hit crystal
    private static boolean swordHit(class_310 mc, class_746 p, class_742 target, class_243 eye) {
        if (CombatUtil.reachDistance(eye, target.method_5829()) > 3.0) return false;
        if (p.method_7261(0.0f) < 0.9f) return false;
        class_1661 inv = p.method_31548();
        if (!p.method_6047().method_31573(class_3489.field_42611)) {
            int sw = -1;
            for (int i = 0; i < 9; i++) {
                if (inv.method_5438(i).method_31573(class_3489.field_42611)) {
                    sw = i;
                    break;
                }
            }
            if (sw < 0) return false;
            inv.method_61496(sw);
        }
        if (HunterConfig.crystalRotate) {
            CombatUtil.lookAt(p, new class_243(target.method_23317(), target.method_23318() + target.method_17682() * 0.5, target.method_23321()));
        }
        mc.field_1761.method_2918(p, target);
        p.method_6104(class_1268.field_5808);
        return true;
    }

    // ------------------------------------------------------------------ break
    private static boolean breakCrystal(class_310 mc, class_746 p, class_243 eye, long now) {
        class_238 area = new class_238(eye.field_1352 - 6.0, eye.field_1351 - 6.0, eye.field_1350 - 6.0, eye.field_1352 + 6.0, eye.field_1351 + 6.0, eye.field_1350 + 6.0);
        List<class_1511> crystals = mc.field_1687.method_8390(class_1511.class, area,
                c -> c.method_5805() && !c.method_31481() && !isBroken(c.method_5628()));
        if (crystals.isEmpty()) return false;

        float selfHp = p.method_6032() + p.method_6067();
        class_1511 best = null;
        float bestScore = -1.0E9f;
        for (class_1511 c : crystals) {
            if (CombatUtil.reachDistance(eye, c.method_5829()) > BREAK_REACH) continue;
            class_243 src = new class_243(c.method_23317(), c.method_23318(), c.method_23321());
            float self = CombatUtil.explosionDamage(mc, src, p, POWER);
            if (self >= selfHp - 1.0f) continue;
            if (self > HunterConfig.crystalMaxSelfDamage) continue;
            float tgt = bestTargetDamage(mc, p, src);
            if (tgt < HunterConfig.crystalMinDamage) continue;
            float score = tgt - self;
            if (score > bestScore) {
                bestScore = score;
                best = c;
            }
        }
        if (best == null) return false;

        if (HunterConfig.crystalRotate) {
            CombatUtil.lookAt(p, new class_243(best.method_23317(), best.method_23318() + 1.0, best.method_23321()));
        }
        mc.field_1761.method_2918(p, best);
        p.method_6104(class_1268.field_5808);
        if (HunterConfig.crystalOptimizer) {
            brokenCrystals.put(best.method_5628(), now);
        }
        return true;
    }

    private static float bestTargetDamage(class_310 mc, class_746 p, class_243 src) {
        float best = 0.0f;
        for (class_742 o : mc.field_1687.method_18456()) {
            if (o == p || !o.method_5805() || o.method_7325()) continue;
            if (CombatUtil.dist2(o, src) > 144.0) continue;
            best = Math.max(best, CombatUtil.explosionDamage(mc, src, o, POWER));
        }
        return best;
    }

    // ------------------------------------------------------------------ place
    private static boolean placeCrystal(class_310 mc, class_746 p, class_243 eye, class_742 target) {
        boolean offhand = p.method_6079().method_31574(class_1802.field_8301);
        int slot = offhand ? -1 : CombatUtil.findHotbar(p.method_31548(), class_1802.field_8301);
        if (!offhand && slot < 0) return false;

        int r = HunterConfig.crystalRange;
        double maxSq = (double) r * r;
        class_2338 base = class_2338.method_49637(eye.field_1352, eye.field_1351, eye.field_1350);
        List<Cand> cands = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    class_2338 pos = base.method_10069(dx, dy, dz);
                    double cx = pos.method_10263() + 0.5;
                    double cy = pos.method_10264() + 1.0;
                    double cz = pos.method_10260() + 0.5;
                    double ex = cx - eye.field_1352;
                    double ey = cy - eye.field_1351;
                    double ez = cz - eye.field_1350;
                    if (ex * ex + ey * ey + ez * ez > maxSq) continue;
                    class_2680 st = mc.field_1687.method_8320(pos);
                    if (!st.method_27852(class_2246.field_10540) && !st.method_27852(class_2246.field_9987)) continue;
                    if (!mc.field_1687.method_8320(pos.method_10084()).method_26215()) continue;
                    class_243 src = new class_243(cx, cy, cz);
                    double dist = Math.sqrt(CombatUtil.dist2(target, src));
                    if (dist > 12.0) continue;
                    float cheap = CombatUtil.cheapDamage(mc, dist, POWER);
                    if (cheap < HunterConfig.crystalMinDamage) continue;
                    cands.add(new Cand(pos, cheap));
                }
            }
        }
        if (cands.isEmpty()) return placeObsidian(mc, p, eye, target);
        cands.sort(Comparator.comparingDouble((Cand c) -> -c.cheap));

        float selfHp = p.method_6032() + p.method_6067();
        class_2338 bestPos = null;
        float bestScore = -1.0E9f;
        int limit = Math.min(cands.size(), 10);
        for (int i = 0; i < limit; i++) {
            class_2338 pos = cands.get(i).pos;
            class_238 spawn = new class_238(pos.method_10263(), pos.method_10264() + 1.0, pos.method_10260(), pos.method_10263() + 1.0, pos.method_10264() + 3.0, pos.method_10260() + 1.0);
            List<class_1297> blocking = mc.field_1687.method_8335(null, spawn);
            boolean blocked = false;
            for (class_1297 b : blocking) {
                if (b instanceof class_1511 && isBroken(b.method_5628())) {
                    continue;
                }
                blocked = true;
                break;
            }
            if (blocked) continue;
            class_243 src = new class_243(pos.method_10263() + 0.5, pos.method_10264() + 1.0, pos.method_10260() + 0.5);
            float self = CombatUtil.explosionDamage(mc, src, p, POWER);
            if (self >= selfHp - 1.0f || self > HunterConfig.crystalMaxSelfDamage) continue;
            float tgt = CombatUtil.explosionDamage(mc, src, target, POWER);
            if (tgt < HunterConfig.crystalMinDamage) continue;
            float score = tgt - self;
            if (score > bestScore) {
                bestScore = score;
                bestPos = pos;
            }
        }
        if (bestPos == null) return placeObsidian(mc, p, eye, target);

        class_243 hit = new class_243(bestPos.method_10263() + 0.5, bestPos.method_10264() + 1.0, bestPos.method_10260() + 0.5);
        class_1661 inv = p.method_31548();
        int previous = inv.method_67532();
        if (!offhand) inv.method_61496(slot);
        if (HunterConfig.crystalRotate) CombatUtil.lookAt(p, hit);
        class_1268 hand = offhand ? class_1268.field_5810 : class_1268.field_5808;
        mc.field_1761.method_2896(p, hand, new class_3965(hit, class_2350.field_11036, bestPos, false));
        p.method_6104(hand);
        if (!offhand) inv.method_61496(previous);
        return true;
    }

    // ------------------------------------------------------------------ obsidian
    private static boolean placeObsidian(class_310 mc, class_746 p, class_243 eye, class_742 target) {
        if (!HunterConfig.crystalObsidian) return false;
        int obs = CombatUtil.findHotbar(p.method_31548(), class_1802.field_8281);
        if (obs < 0) return false;

        int r = HunterConfig.crystalRange;
        double maxSq = (double) r * r;
        class_2338 base = class_2338.method_49637(eye.field_1352, eye.field_1351, eye.field_1350);
        List<Cand> cands = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    class_2338 pos = base.method_10069(dx, dy, dz);
                    double cx = pos.method_10263() + 0.5;
                    double cy = pos.method_10264() + 1.0;
                    double cz = pos.method_10260() + 0.5;
                    double ex = pos.method_10263() + 0.5 - eye.field_1352;
                    double ey = pos.method_10264() + 0.5 - eye.field_1351;
                    double ez = cz - eye.field_1350;
                    if (ex * ex + ey * ey + ez * ez > maxSq) continue;
                    class_2680 st = mc.field_1687.method_8320(pos);
                    if (!st.method_26215() && !st.method_45474()) continue;
                    if (!mc.field_1687.method_8320(pos.method_10084()).method_26215()) continue;
                    if (!hasSupport(mc, pos)) continue;
                    class_243 src = new class_243(cx, cy, cz);
                    double dist = Math.sqrt(CombatUtil.dist2(target, src));
                    if (dist > 12.0) continue;
                    float cheap = CombatUtil.cheapDamage(mc, dist, POWER);
                    if (cheap < HunterConfig.crystalMinDamage) continue;
                    cands.add(new Cand(pos, cheap));
                }
            }
        }
        if (cands.isEmpty()) return false;
        cands.sort(Comparator.comparingDouble((Cand c) -> -c.cheap));

        float selfHp = p.method_6032() + p.method_6067();
        class_2338 bestPos = null;
        float bestScore = -1.0E9f;
        int limit = Math.min(cands.size(), 10);
        for (int i = 0; i < limit; i++) {
            class_2338 pos = cands.get(i).pos;
            class_238 area = new class_238(pos.method_10263(), pos.method_10264(), pos.method_10260(), pos.method_10263() + 1.0, pos.method_10264() + 3.0, pos.method_10260() + 1.0);
            if (!mc.field_1687.method_8335(null, area).isEmpty()) continue;
            class_243 src = new class_243(pos.method_10263() + 0.5, pos.method_10264() + 1.0, pos.method_10260() + 0.5);
            float self = CombatUtil.explosionDamage(mc, src, p, POWER);
            if (self >= selfHp - 1.0f || self > HunterConfig.crystalMaxSelfDamage) continue;
            float tgt = CombatUtil.explosionDamage(mc, src, target, POWER);
            if (tgt < HunterConfig.crystalMinDamage) continue;
            float score = tgt - self;
            if (score > bestScore) {
                bestScore = score;
                bestPos = pos;
            }
        }
        if (bestPos == null) return false;
        return CombatUtil.placeBlock(mc, p, bestPos, obs, HunterConfig.crystalRotate);
    }

    private static boolean hasSupport(class_310 mc, class_2338 pos) {
        for (class_2350 d : class_2350.values()) {
            class_2680 ns = mc.field_1687.method_8320(pos.method_10093(d));
            if (!ns.method_26215() && !ns.method_45474()) return true;
        }
        return false;
    }
}
