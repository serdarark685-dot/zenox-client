package com.elytrahunter;

import net.minecraft.class_1268;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_742;
import net.minecraft.class_746;

/** Kill Aura: attacks the closest player inside reach. Cooldown mode waits for a full swing, otherwise CPS. */
final class KillAura {

    private static double acc;

    private KillAura() {}

    static void tick(class_310 mc) {
        class_746 p = mc.field_1724;
        if (!HunterConfig.killAuraEnabled || p == null || mc.field_1687 == null
                || mc.field_1761 == null || mc.field_1755 != null) {
            acc = 0.0;
            return;
        }
        acc = Math.min(acc + HunterConfig.killAuraSpeed / 20.0, 1.0);

        class_742 target = CombatUtil.nearestTarget(mc, p, HunterConfig.killAuraRange + 3.0);
        if (target == null) return;
        class_243 eye = CombatUtil.eye(p);
        if (CombatUtil.reachDistance(eye, target.method_5829()) > HunterConfig.killAuraRange) return;

        if (HunterConfig.killAuraCooldown) {
            if (p.method_7261(0.0f) < 0.9f) return;
        } else {
            if (acc < 1.0) return;
            acc -= 1.0;
        }
        AnarchyCombat.applyCriticals(p);
        if (HunterConfig.killAuraRotate) {
            CombatUtil.lookAt(p, new class_243(target.method_23317(), target.method_23318() + target.method_17682() * 0.5, target.method_23321()));
        }
        mc.field_1761.method_2918(p, target);
        p.method_6104(class_1268.field_5808);
        HitParticles.spawn(mc, target);
    }
}
