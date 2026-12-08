package com.elytrahunter;

import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Anarchy movement & utility modules:
 * Velocity, Step, NoFall, SafeWalk, AntiAFK, AutoRespawn.
 */
final class AnarchyMovement {

    private static int lastHurtTime;
    private static int afkTicks;
    private static boolean safeSneaking;

    private AnarchyMovement() {}

    static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) {
            lastHurtTime = 0;
            afkTicks = 0;
            safeSneaking = false;
            return;
        }

        autoRespawn(mc, p);
        if (mc.currentScreen != null) return;

        velocity(p);
        step(mc, p);
        noFall(p);
        safeWalk(mc, p);
        antiAfk(mc, p);
    }

    // ------------------------------------------------------------------ Velocity
    private static void velocity(ClientPlayerEntity p) {
        int ht = p.hurtTime;
        if (HunterConfig.velocityEnabled && ht > 0 && ht > lastHurtTime) {
            Vec3d v = p.getVelocity();
            double h = HunterConfig.velocityHorizontal / 100.0;
            double vert = HunterConfig.velocityVertical / 100.0;
            p.setVelocity(v.x * h, v.y * vert, v.z * h);
        }
        lastHurtTime = ht;
    }

    // ------------------------------------------------------------------ Step
    private static void step(MinecraftClient mc, ClientPlayerEntity p) {
        if (!HunterConfig.stepEnabled || !p.horizontalCollision || !p.isOnGround()) return;
        if (p.isTouchingWater() || p.isInLava() || p.isGliding()) return;

        Vec3d v = p.getVelocity();
        if (v.x * v.x + v.z * v.z < 1.0E-5) return;

        double yBoost = 0.42 + (HunterConfig.stepHeight - 1) * 0.12;
        BlockPos above = BlockPos.ofFloored(p.getX(), p.getY() + HunterConfig.stepHeight + 1.0, p.getZ());
        if (mc.world.getBlockState(above).isAir()) {
            p.setVelocity(v.x, yBoost, v.z);
        }
    }

    // ------------------------------------------------------------------ NoFall
    private static void noFall(ClientPlayerEntity p) {
        if (!HunterConfig.noFallEnabled || p.isGliding()) return;
        if (p.fallDistance > 2.5f) {
            p.fallDistance = 0.0f;
            Vec3d v = p.getVelocity();
            if (v.y < -0.45) {
                p.setVelocity(v.x, -0.1, v.z);
            }
        }
    }

    // ------------------------------------------------------------------ SafeWalk
    private static void safeWalk(MinecraftClient mc, ClientPlayerEntity p) {
        if (!HunterConfig.safeWalkEnabled || !p.isOnGround() || p.isGliding()) {
            if (safeSneaking) {
                mc.options.sneakKey.setPressed(false);
                safeSneaking = false;
            }
            return;
        }
        Vec3d v = p.getVelocity();
        BlockPos nextBelow = BlockPos.ofFloored(
                p.getX() + v.x * 2.0,
                p.getY() - 0.6,
                p.getZ() + v.z * 2.0
        );
        BlockState st = mc.world.getBlockState(nextBelow);
        boolean edge = st.isAir() || st.isReplaceable();
        if (edge) {
            mc.options.sneakKey.setPressed(true);
            safeSneaking = true;
        } else if (safeSneaking) {
            mc.options.sneakKey.setPressed(false);
            safeSneaking = false;
        }
    }

    // ------------------------------------------------------------------ AntiAFK
    private static void antiAfk(MinecraftClient mc, ClientPlayerEntity p) {
        if (!HunterConfig.antiAfkEnabled) {
            afkTicks = 0;
            return;
        }
        afkTicks++;
        int intervalTicks = Math.max(20, HunterConfig.antiAfkInterval * 20);
        if (afkTicks >= intervalTicks) {
            afkTicks = 0;
            p.setYaw(p.getYaw() + 1.5f);
            p.swingHand(Hand.MAIN_HAND);
            if (p.isOnGround()) {
                p.jump();
            }
        }
    }

    // ------------------------------------------------------------------ AutoRespawn
    private static void autoRespawn(MinecraftClient mc, ClientPlayerEntity p) {
        if (!HunterConfig.autoRespawnEnabled) return;
        if (p.isDead()) {
            p.requestRespawn();
            if (mc.currentScreen != null) {
                mc.setScreen(null);
            }
        }
    }
}
