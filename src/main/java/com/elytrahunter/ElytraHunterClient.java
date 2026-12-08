package com.elytrahunter;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.class_1268;
import net.minecraft.class_1304;
import net.minecraft.class_1661;
import net.minecraft.class_1792;
import net.minecraft.class_1802;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_3489;
import net.minecraft.class_3532;
import net.minecraft.class_742;
import net.minecraft.class_746;
import org.lwjgl.glfw.GLFW;

import java.util.Set;

/**
 * Zenox Client 1.3.0
 */
public class ElytraHunterClient implements ClientModInitializer {

    public enum State { APPROACH, RETREAT }

    private static final double SCAN_RANGE = 96.0;
    private static final double KEEP_RANGE = 144.0;
    private static final double ATTACK_REACH = 3.0;
    private static final double NO_BOOST_DIST = 5.0;
    private static final int RETREAT_MAX_TICKS = 12;
    private static final float MIN_COOLDOWN = 0.9f;
    private static final Set<String> FRIENDS = Set.of();

    private static ElytraHunterClient instance;

    private State state = State.APPROACH;
    private class_742 target;
    private class_243 lastTargetPos;
    private int retreatTicks;
    private int tickCounter;
    private int rocketCooldown = 1000;
    private boolean jumpHeld;
    private boolean active;
    private boolean menuKeyWas;
    private boolean toggleKeyWas;
    private final boolean[] moduleKeyWas = new boolean[128];

    class_243 prevEye, curEye, prevTarget, curTarget;
    float prevYaw, curYaw, prevPitch, curPitch;
    long tickEndNanos = System.nanoTime();
    private class_742 snapTarget;
    private boolean hasSnap;

    public static ElytraHunterClient instance() { return instance; }
    public State getState() { return state; }
    public class_742 getTarget() { return target; }
    public boolean isActive() { return active; }

    @Override
    public void onInitializeClient() {
        instance = this;
        HunterConfig.load();
        ClientTickEvents.START_CLIENT_TICK.register(this::tick);
        ClientTickEvents.END_CLIENT_TICK.register(this::endTick);
        HudElementRegistry.addLast(class_2960.method_60655("elytrahunter", "hud"),
                (context, tickCounter) -> HunterHud.render(context, class_310.method_1551()));
    }

    // ------------------------------------------------------------------ keys
    private void pollKeys(class_310 mc) {
        if (mc.method_22683() == null) return;
        long window = mc.method_22683().method_4490();
        boolean menuDown = HunterConfig.menuKey >= 0 && GLFW.glfwGetKey(window, HunterConfig.menuKey) == GLFW.GLFW_PRESS;
        boolean toggleDown = HunterConfig.toggleKey >= 0 && GLFW.glfwGetKey(window, HunterConfig.toggleKey) == GLFW.GLFW_PRESS;

        boolean canAct = mc.field_1755 == null && mc.field_1724 != null;
        if (canAct) {
            if (menuDown && !menuKeyWas) {
                mc.method_1507(new HunterScreen());
            }
            if (toggleDown && !toggleKeyWas) {
                HunterConfig.enabled = !HunterConfig.enabled;
                HunterConfig.save();
                mc.field_1724.method_7353(class_2561.method_43470("Zenox Client: "
                        + (HunterConfig.enabled ? "A\u00c7IK" : "KAPALI")), true);
            }
        }
        menuKeyWas = menuDown;
        toggleKeyWas = toggleDown;

        int n = Math.min(Modules.ALL.size(), moduleKeyWas.length);
        for (int i = 0; i < n; i++) {
            Modules.Module m = Modules.ALL.get(i);
            boolean down = m.keybind >= 0 && GLFW.glfwGetKey(window, m.keybind) == GLFW.GLFW_PRESS;
            if (canAct && down && !moduleKeyWas[i]) {
                m.toggle.run();
                HunterConfig.save();
                mc.field_1724.method_7353(class_2561.method_43470(m.name + ": "
                        + (m.on.getAsBoolean() ? "A\u00c7IK" : "KAPALI")), true);
            }
            moduleKeyWas[i] = down;
        }
    }

    // ------------------------------------------------------------------ main tick
    private void tick(class_310 mc) {
        pollKeys(mc);

        boolean busy = false;
        if (mc.field_1724 != null && mc.field_1687 != null && mc.field_1761 != null) {
            AutoTotem.tick(mc);
            Movement.tick(mc);
            Freecam.tick(mc);
            AnarchyMovement.tick(mc);
            KillAura.tick(mc);
            AnarchyCombat.tick(mc);
            BaseFinder.tick(mc);
            busy |= CrystalAura.tick(mc);
            busy |= AnchorAura.tick(mc);
        }

        class_746 player = mc.field_1724;
        if (player == null || mc.field_1687 == null || mc.field_1761 == null || mc.field_1755 != null) {
            reset(mc);
            return;
        }
        if (!HunterConfig.enabled
                || !player.method_6118(class_1304.field_6174).method_31574(class_1802.field_8833)
                || !hasRocket(player)) {
            reset(mc);
            return;
        }
        if (busy) {
            releaseJump(mc);
            return;
        }
        active = true;
        tickCounter++;
        if (rocketCooldown < 1000) rocketCooldown++;

        if (target == null || !valid(player, target)) {
            target = findTarget(mc, player);
            state = State.APPROACH;
            lastTargetPos = null;
            retreatTicks = 0;
        }
        if (target == null) {
            releaseJump(mc);
            return;
        }

        class_243 targetPos = new class_243(target.method_23317(), target.method_23318() + target.method_17682() * 0.5, target.method_23321());
        class_243 targetVel = lastTargetPos == null ? class_243.field_1353 : targetPos.method_1020(lastTargetPos);
        lastTargetPos = targetPos;

        class_243 eye = new class_243(player.method_23317(), player.method_23320(), player.method_23321());
        double dist = eye.method_1022(targetPos);
        double speed = Math.max(player.method_18798().method_1033(), 1.0);
        class_243 aim = predictAim(targetPos, targetVel, dist, speed);
        if (HunterConfig.aimPoint == 1) {
            aim = aim.method_1031(0.0, target.method_23320() - targetPos.field_1351, 0.0);
        }

        if (!player.method_6128()) {
            jumpHeld = true;
            mc.field_1690.field_1903.method_23481(tickCounter % 2 == 0);
            lookAt(player, eye, aim);
            return;
        }

        releaseJump(mc);
        equipSword(player);

        if (HunterConfig.safeMode
                && !mc.field_1687.method_8587(player, player.method_5829().method_997(player.method_18798()))) {
            player.method_5762(0.0, 0.1, 0.0);
        }

        if (state == State.APPROACH) {
            lookAt(player, eye, aim);
            if (dist > NO_BOOST_DIST || HunterConfig.beeMode) {
                useFirework(mc, player, dist);
            }
            if (reachDistance(eye, target) <= ATTACK_REACH
                    && player.method_7261(0.0f) >= MIN_COOLDOWN) {
                mc.field_1761.method_2918(player, target);
                player.method_6104(class_1268.field_5808);
                state = (!HunterConfig.beeMode && dist < HunterConfig.retreatDistance) ? State.RETREAT : State.APPROACH;
                retreatTicks = 0;
            }
        } else {
            if (HunterConfig.beeMode) {
                state = State.APPROACH;
                return;
            }
            retreatTicks++;
            class_243 away = eye.method_1020(targetPos);
            if (away.method_1027() < 1.0E-4) {
                away = new class_243(0.0, 1.0, 0.0);
            }
            class_243 retreatPoint = eye.method_1019(away.method_1029().method_1021(8.0)).method_1031(0.0, 1.0, 0.0);
            lookAt(player, eye, retreatPoint);
            if (HunterConfig.retreatFireworks) {
                useFirework(mc, player, dist);
            }

            boolean farEnough = dist >= HunterConfig.retreatDistance;
            if (farEnough || retreatTicks >= RETREAT_MAX_TICKS) {
                state = State.APPROACH;
            }
        }
    }

    private boolean valid(class_746 player, class_742 t) {
        return t.method_5805() && !t.method_31481() && !t.method_7325() && player.method_5739(t) <= KEEP_RANGE;
    }

    private class_742 findTarget(class_310 mc, class_746 player) {
        class_742 best = null;
        double bestDist = SCAN_RANGE;
        for (class_742 other : mc.field_1687.method_18456()) {
            if (other == player) continue;
            if (!other.method_5805()) continue;
            if (other.method_7325()) continue;
            if (FRIENDS.contains(other.method_7334().name())) continue;
            double d = player.method_5739(other);
            if (d < bestDist) {
                bestDist = d;
                best = other;
            }
        }
        return best;
    }

    private double reachDistance(class_243 from, class_742 t) {
        class_238 box = t.method_5829();
        double x = class_3532.method_15350(from.field_1352, box.field_1323, box.field_1320);
        double y = class_3532.method_15350(from.field_1351, box.field_1322, box.field_1325);
        double z = class_3532.method_15350(from.field_1350, box.field_1321, box.field_1324);
        return from.method_1022(new class_243(x, y, z));
    }

    private void lookAt(class_746 player, class_243 from, class_243 to) {
        double dx = to.field_1352 - from.field_1352;
        double dy = to.field_1351 - from.field_1351;
        double dz = to.field_1350 - from.field_1350;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (class_3532.method_15349(dz, dx) * 180.0 / Math.PI) - 90.0f;
        float pitch = class_3532.method_15363((float) (-(class_3532.method_15349(dy, horizontal) * 180.0 / Math.PI)), -90.0f, 90.0f);

        if (!HunterConfig.smoothRotation) {
            player.method_36456(yaw);
            player.method_36457(pitch);
            return;
        }

        float deltaYaw = class_3532.method_15393(yaw - player.method_36454());
        float deltaPitch = pitch - player.method_36455();
        double now = System.currentTimeMillis();
        float wobble = 1.25f + 0.25f * (float) Math.sin(now / 300.0);
        float behind = Math.abs(deltaYaw) > 90.0f ? 1.5f : 1.0f;
        float maxYaw = HunterConfig.yawSpeed * wobble * behind;
        float maxPitch = HunterConfig.pitchSpeed * wobble;
        float moveYaw = class_3532.method_15363(deltaYaw, -maxYaw, maxYaw);
        float movePitch = class_3532.method_15363(deltaPitch, -maxPitch, maxPitch);
        if (Math.abs(deltaYaw) + Math.abs(deltaPitch) < 5.0f) {
            float drift = (float) (Math.sin(now / 90.0) * 0.07 + Math.cos(now / 130.0) * 0.05);
            moveYaw += drift * 0.2f;
            movePitch += drift * 0.8f;
        }
        player.method_36456(player.method_36454() + moveYaw);
        player.method_36457(class_3532.method_15363(player.method_36455() + movePitch, -90.0f, 90.0f));
    }

    private class_243 predictAim(class_243 targetPos, class_243 targetVel, double dist, double speed) {
        switch (HunterConfig.predictMode) {
            case 0:
                return targetPos;
            case 2:
                return targetPos.method_1019(targetVel.method_1021(HunterConfig.predictMultiplier));
            default: {
                double lead = class_3532.method_15350(dist / speed, 0.0, 4.0);
                return targetPos.method_1019(targetVel.method_1021(lead));
            }
        }
    }

    private void useFirework(class_310 mc, class_746 player, double dist) {
        int interval = dist > HunterConfig.farDistance ? HunterConfig.farInterval : HunterConfig.fireworkInterval;
        if (rocketCooldown < Math.max(1, interval)) return;

        if (HunterConfig.hotbarMode) {
            class_1661 inv = player.method_31548();
            int rocketSlot = findHotbar(inv, class_1802.field_8639);
            if (rocketSlot < 0) return;
            int previous = inv.method_67532();
            inv.method_61496(rocketSlot);
            mc.field_1761.method_2919(player, class_1268.field_5808);
            inv.method_61496(previous);
        } else {
            if (!player.method_6079().method_31574(class_1802.field_8639)) return;
            mc.field_1761.method_2919(player, class_1268.field_5810);
        }
        rocketCooldown = 0;
    }

    private boolean hasRocket(class_746 player) {
        if (!HunterConfig.hotbarMode) {
            return player.method_6079().method_31574(class_1802.field_8639);
        }
        return findHotbar(player.method_31548(), class_1802.field_8639) >= 0;
    }

    private int findHotbar(class_1661 inv, class_1792 item) {
        for (int i = 0; i < 9; i++) {
            if (inv.method_5438(i).method_31574(item)) return i;
        }
        return -1;
    }

    private void equipSword(class_746 player) {
        if (player.method_6047().method_31573(class_3489.field_42611)) return;
        class_1661 inv = player.method_31548();
        for (int i = 0; i < 9; i++) {
            if (inv.method_5438(i).method_31573(class_3489.field_42611)) {
                inv.method_61496(i);
                return;
            }
        }
    }

    private void releaseJump(class_310 mc) {
        if (jumpHeld) {
            mc.field_1690.field_1903.method_23481(false);
            jumpHeld = false;
        }
    }

    private void reset(class_310 mc) {
        releaseJump(mc);
        target = null;
        lastTargetPos = null;
        state = State.APPROACH;
        retreatTicks = 0;
        active = false;
    }

    private void endTick(class_310 mc) {
        class_746 p = mc.field_1724;
        CombatUtil.restoreSilentRotation(p);
        if (p == null || mc.field_1687 == null) {
            hasSnap = false;
            curTarget = null;
            snapTarget = null;
            return;
        }
        class_243 eye = new class_243(p.method_23317(), p.method_23320(), p.method_23321());
        prevEye = hasSnap && curEye != null ? curEye : eye;
        curEye = eye;
        prevYaw = hasSnap ? curYaw : p.method_36454();
        curYaw = p.method_36454();
        prevPitch = hasSnap ? curPitch : p.method_36455();
        curPitch = p.method_36455();
        hasSnap = true;

        if (target != null && active) {
            class_243 c = new class_243(target.method_23317(), target.method_23318() + target.method_17682() * 0.5, target.method_23321());
            prevTarget = (curTarget == null || snapTarget != target) ? c : curTarget;
            curTarget = c;
            snapTarget = target;
        } else {
            curTarget = null;
            snapTarget = null;
        }
        tickEndNanos = System.nanoTime();
    }
}
