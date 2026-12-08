package com.elytrahunter;

import net.minecraft.class_2398;
import net.minecraft.class_310;
import net.minecraft.class_742;

/** Client-side visual burst for the existing swing effect; it does not affect combat logic. */
final class HitParticles {
    private HitParticles() {}

    static void spawn(class_310 mc, class_742 target) {
        if (!HunterConfig.hitParticlesEnabled || mc.field_1687 == null) return;
        int count = HunterConfig.hitParticleCount;
        double x = target.method_23317();
        double y = target.method_23318() + target.method_17682() * 0.55;
        double z = target.method_23321();
        for (int i = 0; i < count; i++) {
            double vx = (Math.random() - 0.5) * 0.45;
            double vy = Math.random() * 0.32;
            double vz = (Math.random() - 0.5) * 0.45;
            mc.field_1713.method_3056(class_2398.field_11205, x, y, z, vx, vy, vz);
        }
    }
}
