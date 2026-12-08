package com.elytrahunter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Freecam: lets you fly freely through blocks (noClip + noGravity) to scout bases/caves
 * and snaps you back to your starting position when toggled off.
 */
final class Freecam {

    private static boolean wasEnabled;
    private static double anchorX, anchorY, anchorZ;
    private static float anchorYaw, anchorPitch;

    private Freecam() {}

    static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) {
            wasEnabled = false;
            return;
        }

        if (HunterConfig.freecamEnabled) {
            if (!wasEnabled) {
                wasEnabled = true;
                anchorX = p.getX();
                anchorY = p.getY();
                anchorZ = p.getZ();
                anchorYaw = p.getYaw();
                anchorPitch = p.getPitch();
            }
            p.setNoGravity(true);
            p.noClip = true;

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
            double sp = HunterConfig.freecamSpeed * 0.15;
            double vx = len > 1.0E-6 ? (dx / len) * sp : 0.0;
            double vz = len > 1.0E-6 ? (dz / len) * sp : 0.0;
            double vy = jump ? sp : (sneak ? -sp : 0.0);
            p.setVelocity(vx, vy, vz);
        } else if (wasEnabled) {
            wasEnabled = false;
            p.setNoGravity(false);
            p.setVelocity(0.0, 0.0, 0.0);
            p.setPosition(anchorX, anchorY, anchorZ);
            p.setYaw(anchorYaw);
            p.setPitch(anchorPitch);
        }
    }

    static void drawHud(DrawContext ctx, MinecraftClient mc) {
        if (!HunterConfig.freecamEnabled || mc.player == null) return;
        int sw = mc.getWindow().getScaledWidth();
        var t = Fx.b("FREECAM AKT\u0130F");
        int tw = mc.textRenderer.getWidth(t);
        int x = sw / 2 - tw / 2 - 10;
        int y = HunterConfig.baseRadarEnabled ? 36 : 12;
        ctx.fill(x, y, x + tw + 20, y + 18, 0xBB1A1228);
        ctx.drawText(mc.textRenderer, t, sw / 2 - tw / 2, y + 5, HunterHud.NEON, true);
    }
}
