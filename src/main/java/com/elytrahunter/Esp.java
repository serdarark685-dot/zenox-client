package com.elytrahunter;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

/**
 * 2D player ESP drawn on the HUD: neon box, name / health / distance and a tracer line from the bottom centre.
 * Uses the same camera projection as the target marker (first person; positions update every tick).
 */
final class Esp {

    private Esp() {}

    static void draw(DrawContext ctx, MinecraftClient mc) {
        ClientPlayerEntity me = mc.player;
        if (!HunterConfig.espEnabled || me == null || mc.world == null) return;

        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        double fov = mc.options.getFov().getValue();
        double f = 1.0 / Math.tan(Math.toRadians(fov) / 2.0);
        double aspect = (double) sw / (double) sh;

        // camera basis (Minecraft: yaw 0 = +Z, pitch > 0 = looking down)
        double yr = Math.toRadians(me.getYaw());
        double pr = Math.toRadians(me.getPitch());
        double fx = -Math.sin(yr) * Math.cos(pr);
        double fy = -Math.sin(pr);
        double fz = Math.cos(yr) * Math.cos(pr);
        double rx = -Math.cos(yr);
        double rz = -Math.sin(yr);
        double ux = -rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy;
        double ex = me.getX();
        double ey = me.getEyeY();
        double ez = me.getZ();

        for (AbstractClientPlayerEntity o : mc.world.getPlayers()) {
            if (o == me || !o.isAlive() || o.isSpectator()) continue;
            double dist = me.distanceTo(o);
            if (dist > HunterConfig.espRange) continue;

            double dx = o.getX() - ex;
            double dy = o.getY() + o.getHeight() * 0.5 - ey;
            double dz = o.getZ() - ez;
            double zc = dx * fx + dy * fy + dz * fz;
            if (zc < 0.5) continue;
            double xc = dx * rx + dz * rz;
            double yc = dx * ux + dy * uy + dz * uz;
            double sx = sw / 2.0 + (xc / zc) * f / aspect * (sw / 2.0);
            double sy = sh / 2.0 - (yc / zc) * f * (sh / 2.0);

            double hpx = (o.getHeight() / zc) * f * (sh / 2.0);
            double wpx = hpx * 0.45;
            int x1 = (int) Math.round(sx - wpx / 2.0);
            int x2 = (int) Math.round(sx + wpx / 2.0);
            int y1 = (int) Math.round(sy - hpx / 2.0);
            int y2 = (int) Math.round(sy + hpx / 2.0);

            if (HunterConfig.espTracers) {
                HunterHud.line(ctx, sw / 2.0, sh - 2.0, sx, y2, HunterHud.GLOW, 0);
            }
            if (HunterConfig.espBox) {
                HunterHud.frame(ctx, x1, y1, Math.max(x2, x1 + 3), Math.max(y2, y1 + 3));
            }
            if (HunterConfig.espNames) {
                String label = o.getName().getString() + "  " + Math.round(o.getHealth() + o.getAbsorptionAmount())
                        + "hp  " + (int) dist + "m";
                Text t = Fx.t(label);
                int lw = mc.textRenderer.getWidth(t);
                int ly = MathHelper.clamp(y1 - 11, 0, sh - 10);
                ctx.drawText(mc.textRenderer, t, (int) Math.round(sx) - lw / 2, ly, HunterHud.NEON_SOFT, true);
            }
        }
    }
}
