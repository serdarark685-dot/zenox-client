package com.elytrahunter;

import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;

/** Kill Aura: attacks the closest player inside reach. Cooldown mode waits for a full swing, otherwise CPS. */
final class KillAura {

    private static double acc;

    private KillAura() {}

    static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (!HunterConfig.killAuraEnabled || p == null || mc.world == null
                || mc.interactionManager == null || mc.currentScreen != null) {
            acc = 0.0;
            return;
        }
        acc = Math.min(acc + HunterConfig.killAuraSpeed / 20.0, 1.0);

        AbstractClientPlayerEntity target = CombatUtil.nearestTarget(mc, p, HunterConfig.killAuraRange + 3.0);
        if (target == null) return;
        Vec3d eye = CombatUtil.eye(p);
        if (CombatUtil.reachDistance(eye, target.getBoundingBox()) > HunterConfig.killAuraRange) return;

        if (HunterConfig.killAuraCooldown) {
            if (p.getAttackCooldownProgress(0.0f) < 0.9f) return;
        } else {
            if (acc < 1.0) return;
            acc -= 1.0;
        }
        AnarchyCombat.applyCriticals(p);
        if (HunterConfig.killAuraRotate) {
            CombatUtil.lookAt(p, new Vec3d(target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ()));
        }
        mc.interactionManager.attackEntity(p, target);
        p.swingHand(Hand.MAIN_HAND);
        HitParticles.spawn(mc, target);
    }
}
