package com.elytrahunter;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Movement / world / render-helper modules, all driven from one client tick:
 * Flight, NoClip, Boat Fly, Elytra Fly, Speed, Auto Sprint, Spider, Jesus, Scaffold, Fullbright.
 */
final class Movement {

    private static int ticks;
    private static boolean flyTouched;
    private static boolean nightVisionAdded;
    private static Entity boatTouched;

    private Movement() {}

    static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) {
            flyTouched = false;
            nightVisionAdded = false;
            boatTouched = null;
            return;
        }
        ticks++;

        // ---- input (ignored while a screen is open)
        boolean free = mc.currentScreen == null;
        boolean fwd = free && mc.options.forwardKey.isPressed();
        boolean back = free && mc.options.backKey.isPressed();
        boolean left = free && mc.options.leftKey.isPressed();
        boolean right = free && mc.options.rightKey.isPressed();
        boolean jump = free && mc.options.jumpKey.isPressed();
        boolean sneak = free && mc.options.sneakKey.isPressed();

        double f = (fwd ? 1.0 : 0.0) - (back ? 1.0 : 0.0);
        double s = (left ? 1.0 : 0.0) - (right ? 1.0 : 0.0);
        double yaw = Math.toRadians(p.getYaw());
        double dx = -Math.sin(yaw) * f + Math.cos(yaw) * s;
        double dz = Math.cos(yaw) * f + Math.sin(yaw) * s;
        double len = Math.sqrt(dx * dx + dz * dz);
        boolean moving = len > 1.0E-6;
        if (moving) {
            dx /= len;
            dz /= len;
        }

        flight(p);
        boatFly(p, moving, dx, dz, jump, sneak);
        elytraFly(p, fwd, moving, dx, dz, jump, sneak);

        PlayerAbilities ab = p.getAbilities();
        boolean flying = ab.flying;

        // Speed (ground / air strafe boost)
        if (HunterConfig.speedEnabled && moving && !flying && !p.isGliding() && !p.hasVehicle() && !p.isTouchingWater()) {
            double sp = 0.2 * HunterConfig.speedMult / 10.0;
            Vec3d v = p.getVelocity();
            p.setVelocity(dx * sp, v.y, dz * sp);
        }

        // Auto Sprint
        if (HunterConfig.autoSprintEnabled && fwd && !sneak && !p.isSprinting() && !p.horizontalCollision) {
            p.setSprinting(true);
        }

        // Spider: climb walls you are pushing against
        if (HunterConfig.spiderEnabled && moving && p.horizontalCollision && !flying) {
            Vec3d v = p.getVelocity();
            p.setVelocity(v.x, 0.04 * HunterConfig.spiderSpeed, v.z);
        }

        // Jesus: float up out of water / lava (hold sneak to sink)
        if (HunterConfig.jesusEnabled && !sneak && !flying && (p.isTouchingWater() || p.isInLava())) {
            Vec3d v = p.getVelocity();
            p.setVelocity(v.x, Math.max(v.y, 0.12), v.z);
        }

        scaffold(mc, p);
        fullbright(p);
    }

    // ------------------------------------------------------------------ flight / noclip
    private static void flight(ClientPlayerEntity p) {
        boolean fly = HunterConfig.flightEnabled;
        boolean noclip = HunterConfig.noclipEnabled;
        PlayerAbilities ab = p.getAbilities();
        if (fly || noclip) {
            int sp = Math.max(fly ? HunterConfig.flightSpeed : 0, noclip ? HunterConfig.noclipSpeed : 0);
            ab.allowFlying = true;
            ab.flying = true;
            ab.setFlySpeed(sp * 0.02f);
            flyTouched = true;
            // anti-kick: a small dip now and then so the server does not see "floating" for 80 ticks
            if (fly && !noclip && HunterConfig.flightAntiKick && ticks % 30 == 0) {
                Vec3d v = p.getVelocity();
                p.setVelocity(v.x, -0.06, v.z);
            }
        } else if (flyTouched) {
            flyTouched = false;
            ab.setFlySpeed(0.05f);
            if (!p.isCreative() && !p.isSpectator()) {
                ab.allowFlying = false;
                ab.flying = false;
            }
        }
    }

    // ------------------------------------------------------------------ boat fly
    private static boolean isBoat(Entity e) {
        String key = e.getType().getTranslationKey();
        return key.contains("boat") || key.contains("raft");
    }

    private static void boatFly(ClientPlayerEntity p, boolean moving, double dx, double dz, boolean jump, boolean sneak) {
        Entity v = p.getVehicle();
        if (HunterConfig.boatFlyEnabled && v != null && isBoat(v)) {
            double hs = HunterConfig.boatSpeed * 0.1;
            double vs = HunterConfig.boatVSpeed * 0.05;
            double vy = jump ? vs : (sneak ? -vs : 0.0);
            v.setNoGravity(true);
            v.setYaw(p.getYaw());
            v.setVelocity(moving ? dx * hs : 0.0, vy, moving ? dz * hs : 0.0);
            boatTouched = v;
        } else if (boatTouched != null) {
            boatTouched.setNoGravity(false);
            boatTouched = null;
        }
    }

    // ------------------------------------------------------------------ elytra fly
    private static void elytraFly(ClientPlayerEntity p, boolean fwd, boolean moving, double dx, double dz,
                                  boolean jump, boolean sneak) {
        if (!HunterConfig.elytraFlyEnabled || !p.isGliding()) return;
        double sp = HunterConfig.elytraFlySpeed * 0.1;
        double yawR = Math.toRadians(p.getYaw());
        double pitchR = Math.toRadians(p.getPitch());
        if (fwd) {
            // fly exactly where you look
            p.setVelocity(-Math.sin(yawR) * Math.cos(pitchR) * sp, -Math.sin(pitchR) * sp, Math.cos(yawR) * Math.cos(pitchR) * sp);
            return;
        }
        double vy = 0.07;   // roughly cancels the glide sink so you hover
        if (jump) vy = sp * 0.6;
        if (sneak) vy = -sp * 0.6;
        p.setVelocity(moving ? dx * sp : 0.0, vy, moving ? dz * sp : 0.0);
    }

    // ------------------------------------------------------------------ scaffold
    private static int blockSlot(PlayerInventory inv) {
        int selected = inv.getSelectedSlot();
        if (usable(inv.getStack(selected))) return selected;
        for (int i = 0; i < 9; i++) {
            if (usable(inv.getStack(i))) return i;
        }
        return -1;
    }

    private static boolean usable(ItemStack st) {
        if (st.isEmpty() || !(st.getItem() instanceof BlockItem)) return false;
        return !st.isOf(Items.TNT) && !st.isOf(Items.RESPAWN_ANCHOR) && !st.isOf(Items.GLOWSTONE);
    }

    private static void scaffold(MinecraftClient mc, ClientPlayerEntity p) {
        if (!HunterConfig.scaffoldEnabled || mc.currentScreen != null || mc.interactionManager == null) return;
        int slot = blockSlot(p.getInventory());
        if (slot < 0) return;
        BlockPos below = BlockPos.ofFloored(p.getX(), p.getY() - 1.0, p.getZ());
        BlockState st = mc.world.getBlockState(below);
        if (st.isAir() || st.isReplaceable()) {
            CombatUtil.placeBlock(mc, p, below, slot, HunterConfig.scaffoldRotate);
        }
    }

    // ------------------------------------------------------------------ fullbright
    private static void fullbright(ClientPlayerEntity p) {
        if (HunterConfig.fullbrightEnabled) {
            StatusEffectInstance cur = p.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 300) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1000, 0, false, false));
                nightVisionAdded = true;
            }
        } else if (nightVisionAdded) {
            nightVisionAdded = false;
            p.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }
}
