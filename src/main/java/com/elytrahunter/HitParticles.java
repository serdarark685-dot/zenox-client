package com.elytrahunter;

import net.minecraft.particle.ParticleTypes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;

/** Client-side visual burst for the existing swing effect; it does not affect combat logic. */
final class HitParticles {
    private HitParticles() {}

    static void spawn(MinecraftClient mc, AbstractClientPlayerEntity target) {
        if (!HunterConfig.hitParticlesEnabled || mc.world == null) return;
        int count = HunterConfig.hitParticleCount;
        double x = target.getX();
        double y = target.getY() + target.getHeight() * 0.55;
        double z = target.getZ();
        for (int i = 0; i < count; i++) {
            double vx = (Math.random() - 0.5) * 0.45;
            double vy = Math.random() * 0.32;
            double vz = (Math.random() - 0.5) * 0.45;
            mc.particleManager.addParticle(ParticleTypes.CRIT, x, y, z, vx, vy, vz);
        }
    }
}
