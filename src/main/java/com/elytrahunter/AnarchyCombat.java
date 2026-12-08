package com.elytrahunter;

import net.minecraft.class_1268;
import net.minecraft.class_1297;
import net.minecraft.class_1304;
import net.minecraft.class_1661;
import net.minecraft.class_1713;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_2680;
import net.minecraft.class_310;
import net.minecraft.class_3966;
import net.minecraft.class_742;
import net.minecraft.class_746;

import java.util.Locale;

/**
 * Anarchy combat modules:
 * Surround, AutoMine, AutoArmor, Criticals, TriggerBot, AutoGapple, AutoXP.
 */
final class AnarchyCombat {

    private static final class_2350[] HORIZONTAL = {
            class_2350.field_11043, class_2350.field_11035,
            class_2350.field_11034, class_2350.field_11039
    };

    private static int armorCooldown;
    private static double xpAcc;

    private AnarchyCombat() {}

    static void tick(class_310 mc) {
        class_746 p = mc.field_1724;
        if (p == null || mc.field_1687 == null || mc.field_1761 == null) return;
        if (mc.field_1755 != null) return;

        surround(mc, p);
        autoMine(mc, p);
        autoArmor(mc, p);
        triggerBot(mc, p);
        autoGapple(mc, p);
        autoXp(mc, p);
    }

    /** Called by KillAura / TriggerBot right before attacking. */
    static void applyCriticals(class_746 p) {
        if (!HunterConfig.criticalsEnabled || p == null) return;
        if (p.method_24828() && !p.method_5799() && !p.method_5771() && !p.method_6128()) {
            class_243 v = p.method_18798();
            p.method_18800(v.field_1352, 0.10, v.field_1350);
        }
    }

    // ------------------------------------------------------------------ 1. Surround
    private static void surround(class_310 mc, class_746 p) {
        if (!HunterConfig.surroundEnabled) return;
        if (HunterConfig.surroundOnlyGround && !p.method_24828()) return;
        int obs = CombatUtil.findHotbar(p.method_31548(), class_1802.field_8281);
        if (obs < 0) return;

        class_2338 feet = class_2338.method_49637(p.method_23317(), p.method_23318(), p.method_23321());
        for (class_2350 d : HORIZONTAL) {
            class_2338 pos = feet.method_10093(d);
            class_2680 st = mc.field_1687.method_8320(pos);
            if (st.method_26215() || st.method_45474()) {
                if (CombatUtil.placeBlock(mc, p, pos, obs, HunterConfig.surroundRotate)) {
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ 2. Auto Mine
    private static void autoMine(class_310 mc, class_746 p) {
        if (!HunterConfig.autoMineEnabled) return;
        class_742 target = CombatUtil.nearestTarget(mc, p, HunterConfig.autoMineRange + 2.0);
        if (target == null) return;

        int pickSlot = findBestPickaxe(p.method_31548());
        if (pickSlot < 0) return;

        class_2338 tFeet = class_2338.method_49637(target.method_23317(), target.method_23318(), target.method_23321());
        class_243 eye = CombatUtil.eye(p);
        class_2338 bestBlock = null;
        double bestDist = HunterConfig.autoMineRange * HunterConfig.autoMineRange;

        for (class_2350 d : HORIZONTAL) {
            class_2338 cand = tFeet.method_10093(d);
            class_2680 st = mc.field_1687.method_8320(cand);
            if (!st.method_27852(class_2246.field_10540) && !st.method_27852(class_2246.field_23152)) continue;
            double dx = cand.method_10263() + 0.5 - eye.field_1352;
            double dy = cand.method_10264() + 0.5 - eye.field_1351;
            double dz = cand.method_10260() + 0.5 - eye.field_1350;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 <= bestDist) {
                bestDist = d2;
                bestBlock = cand;
            }
        }
        if (bestBlock == null) return;

        p.method_31548().method_61496(pickSlot);
        if (HunterConfig.autoMineRotate) {
            CombatUtil.lookAt(p, new class_243(bestBlock.method_10263() + 0.5, bestBlock.method_10264() + 0.5, bestBlock.method_10260() + 0.5));
        }
        mc.field_1761.method_2902(bestBlock, class_2350.field_11036);
        p.method_6104(class_1268.field_5808);
    }

    private static int findBestPickaxe(class_1661 inv) {
        int best = -1;
        int bestScore = 0;
        for (int i = 0; i < 9; i++) {
            String key = inv.method_5438(i).method_7909().method_7876().toLowerCase(Locale.ROOT);
            if (!key.contains("pickaxe")) continue;
            int score = materialScore(key);
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    private static int materialScore(String key) {
        if (key.contains("netherite")) return 6;
        if (key.contains("diamond")) return 5;
        if (key.contains("iron")) return 4;
        if (key.contains("golden") || key.contains("gold")) return 3;
        if (key.contains("stone")) return 2;
        return 1;
    }

    // ------------------------------------------------------------------ 3. Auto Armor
    private static void autoArmor(class_310 mc, class_746 p) {
        if (!HunterConfig.autoArmorEnabled || p.field_7512 != p.field_7498) return;
        if (armorCooldown > 0) {
            armorCooldown--;
            return;
        }

        class_1304[] slots = {
                class_1304.field_6169, // HEAD
                class_1304.field_6174, // CHEST
                class_1304.field_6172, // LEGS
                class_1304.field_6166  // FEET
        };
        String[] types = {"helmet", "chestplate", "leggings", "boots"};

        class_1661 inv = p.method_31548();
        for (int a = 0; a < 4; a++) {
            class_1799 equipped = p.method_6118(slots[a]);
            int curScore = equipped.method_7960() ? 0 : materialScore(equipped.method_7909().method_7876().toLowerCase(Locale.ROOT));
            if (a == 1 && equipped.method_31574(class_1802.field_8833)) continue; // keep elytra if worn

            int bestSlot = -1;
            int bestScore = curScore;
            for (int i = 9; i < 36; i++) {
                String k = inv.method_5438(i).method_7909().method_7876().toLowerCase(Locale.ROOT);
                if (!k.contains(types[a])) continue;
                int s = materialScore(k);
                if (s > bestScore) {
                    bestScore = s;
                    bestSlot = i;
                }
            }
            for (int i = 0; i < 9; i++) {
                String k = inv.method_5438(i).method_7909().method_7876().toLowerCase(Locale.ROOT);
                if (!k.contains(types[a])) continue;
                int s = materialScore(k);
                if (s > bestScore) {
                    bestScore = s;
                    bestSlot = 36 + i;
                }
            }
            if (bestSlot >= 0) {
                mc.field_1761.method_2906(p.field_7498.field_7763, bestSlot, 0, class_1713.field_7794, p);
                armorCooldown = HunterConfig.autoArmorDelay;
                return;
            }
        }
    }

    // ------------------------------------------------------------------ 4. TriggerBot
    private static void triggerBot(class_310 mc, class_746 p) {
        if (!HunterConfig.triggerBotEnabled) return;
        if (mc.field_1765 == null || mc.field_1765.method_17783() != class_239.class_240.field_1331) return;
        class_1297 target = ((class_3966) mc.field_1765).method_17782();
        if (target == null || target == p || !target.method_5805()) return;
        if (p.method_5739(target) > HunterConfig.triggerBotRange) return;
        if (HunterConfig.triggerBotCooldown && p.method_7261(0.0f) < 0.9f) return;

        applyCriticals(p);
        mc.field_1761.method_2918(p, target);
        p.method_6104(class_1268.field_5808);
    }

    // ------------------------------------------------------------------ 5. Auto Gapple
    private static void autoGapple(class_310 mc, class_746 p) {
        if (!HunterConfig.autoGappleEnabled || p.field_7512 != p.field_7498) return;
        float hp = p.method_6032() + p.method_6067();
        if (hp > HunterConfig.autoGappleHealth) return;
        if (HunterConfig.totemEnabled && hp <= 6.0f) return; // prioritize totem when critically low

        class_1799 off = p.method_6079();
        if (off.method_31574(class_1802.field_8463) || off.method_31574(class_1802.field_8367)) return;

        int slot = findGappleSlot(p.method_31548());
        if (slot >= 0) {
            mc.field_1761.method_2906(p.field_7498.field_7763, slot, 40, class_1713.field_7791, p);
        }
    }

    private static int findGappleSlot(class_1661 inv) {
        for (int i = 9; i < 36; i++) {
            class_1799 s = inv.method_5438(i);
            if (s.method_31574(class_1802.field_8367) || s.method_31574(class_1802.field_8463)) return i;
        }
        for (int i = 0; i < 9; i++) {
            class_1799 s = inv.method_5438(i);
            if (s.method_31574(class_1802.field_8367) || s.method_31574(class_1802.field_8463)) return 36 + i;
        }
        return -1;
    }

    // ------------------------------------------------------------------ 6. Auto XP
    private static void autoXp(class_310 mc, class_746 p) {
        if (!HunterConfig.autoXpEnabled) {
            xpAcc = 0.0;
            return;
        }
        int xpSlot = CombatUtil.findHotbar(p.method_31548(), class_1802.field_8287);
        if (xpSlot < 0) return;

        xpAcc = Math.min(xpAcc + HunterConfig.autoXpSpeed / 20.0, 1.0);
        if (xpAcc < 1.0) return;
        xpAcc -= 1.0;

        class_1661 inv = p.method_31548();
        int prev = inv.method_67532();
        float oldPitch = p.method_36455();
        inv.method_61496(xpSlot);
        p.method_36457(90.0f);
        mc.field_1761.method_2919(p, class_1268.field_5808);
        p.method_6104(class_1268.field_5808);
        p.method_36457(oldPitch);
        inv.method_61496(prev);
    }
}
