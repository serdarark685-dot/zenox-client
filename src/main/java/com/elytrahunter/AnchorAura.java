package com.elytrahunter;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Anchor Aura ("safe anchor" + "shieldless / kalkansız mod").
 *
 * Normal mode: glowstone shield (1 or 2 high) + respawn anchor + charge + explode.
 * Shieldless mode (anchorNoShield): skips glowstone shield completely, places respawn anchor directly near target, charges & explodes.
 */
final class AnchorAura {

    private enum Step { IDLE, SHIELD_LOW, SHIELD_HIGH, ANCHOR, CHARGE, EXPLODE }

    private enum Result { ADVANCE, ACTED, FAIL }

    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    private static Step step = Step.IDLE;
    private static BlockPos low;
    private static BlockPos high;
    private static BlockPos anchor;
    private static double acc;
    private static int fails;
    private static int cooldown;

    private AnchorAura() {}

    private static void reset() {
        step = Step.IDLE;
        acc = 0.0;
        fails = 0;
    }

    /** @return true when a click was sent this tick. */
    static boolean tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (!HunterConfig.anchorEnabled || p == null || mc.world == null
                || mc.interactionManager == null || mc.currentScreen != null) {
            reset();
            cooldown = 0;
            return false;
        }
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        PlayerInventory inv = p.getInventory();
        int glow = CombatUtil.findHotbar(inv, Items.GLOWSTONE);
        int anchorSlot = CombatUtil.findHotbar(inv, Items.RESPAWN_ANCHOR);
        if (glow < 0 || anchorSlot < 0) {
            reset();
            return false;
        }

        acc = Math.min(acc + HunterConfig.anchorSpeed / 20.0, 1.0);
        if (acc < 1.0) return false;

        if (step == Step.IDLE) {
            AbstractClientPlayerEntity target = CombatUtil.nearestTarget(mc, p, HunterConfig.anchorRange);
            if (target == null) return false;
            if (HunterConfig.anchorNoShield) {
                if (!pickNoShieldLayout(mc, p, target)) return false;
                step = Step.ANCHOR;
            } else {
                if (!pickLayout(mc, p, target)) return false;
                step = Step.SHIELD_LOW;
            }
            fails = 0;
        }

        for (int guard = 0; guard < 8; guard++) {
            Result r = stepOnce(mc, p, inv, glow, anchorSlot);
            if (r == Result.ADVANCE) continue;
            if (r == Result.ACTED) {
                acc -= 1.0;
                return true;
            }
            return false;
        }
        return false;
    }

    /** Shieldless mode: picks the best unobstructed anchor spot closest to the target within reach. */
    private static boolean pickNoShieldLayout(MinecraftClient mc, ClientPlayerEntity p, AbstractClientPlayerEntity target) {
        Vec3d eye = CombatUtil.eye(p);
        BlockPos tFeet = BlockPos.ofFloored(target.getX(), target.getY(), target.getZ());
        BlockPos best = null;
        double bestDist2 = 1.0E9;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos cand = tFeet.add(dx, dy, dz);
                    if (!freeOr(mc, cand, Blocks.RESPAWN_ANCHOR)) continue;
                    if (blockedByEntity(mc, cand)) continue;
                    double cx = cand.getX() + 0.5;
                    double cy = cand.getY() + 0.5;
                    double cz = cand.getZ() + 0.5;
                    double reachSq = (cx - eye.x) * (cx - eye.x)
                            + (cy - eye.y) * (cy - eye.y)
                            + (cz - eye.z) * (cz - eye.z);
                    if (reachSq > CombatUtil.PLACE_REACH * CombatUtil.PLACE_REACH) continue;
                    if (!mc.world.getBlockState(cand).isOf(Blocks.RESPAWN_ANCHOR) && !hasSupport(mc, cand)) continue;
                    double d2 = target.squaredDistanceTo(new Vec3d(cx, cy, cz));
                    if (d2 < bestDist2) {
                        bestDist2 = d2;
                        best = cand;
                    }
                }
            }
        }
        if (best == null) return false;
        anchor = best;
        low = null;
        high = null;
        return true;
    }

    private static boolean hasSupport(MinecraftClient mc, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockState ns = mc.world.getBlockState(pos.offset(d));
            if (!ns.isAir() && !ns.isReplaceable()) return true;
        }
        return false;
    }

    /** Picks the horizontal direction closest to the target where the shield and the anchor fit. */
    private static boolean pickLayout(MinecraftClient mc, ClientPlayerEntity p, AbstractClientPlayerEntity target) {
        BlockPos feet = BlockPos.ofFloored(p.getX(), p.getY(), p.getZ());
        double tx = target.getX() - p.getX();
        double tz = target.getZ() - p.getZ();
        Direction best = null;
        double bestScore = -1.0E9;
        for (Direction d : HORIZONTAL) {
            BlockPos l = feet.offset(d);
            BlockPos a = feet.offset(d, 2);
            if (!freeOr(mc, l, Blocks.GLOWSTONE) || !freeOr(mc, a, Blocks.RESPAWN_ANCHOR)) continue;
            if (blockedByEntity(mc, l) || blockedByEntity(mc, a)) continue;
            double score = tx * d.getOffsetX() + tz * d.getOffsetZ();
            if (score > bestScore) {
                bestScore = score;
                best = d;
            }
        }
        if (best == null) return false;
        low = feet.offset(best);
        high = low.up();
        anchor = feet.offset(best, 2);
        return true;
    }

    private static boolean freeOr(MinecraftClient mc, BlockPos pos, net.minecraft.block.Block already) {
        BlockState st = mc.world.getBlockState(pos);
        return st.isAir() || st.isReplaceable() || st.isOf(already);
    }

    private static boolean blockedByEntity(MinecraftClient mc, BlockPos pos) {
        List<Entity> list = mc.world.getOtherEntities(null, new Box(pos), e -> e instanceof LivingEntity && e.isAlive());
        return !list.isEmpty();
    }

    private static Result stepOnce(MinecraftClient mc, ClientPlayerEntity p, PlayerInventory inv, int glow, int anchorSlot) {
        boolean rot = HunterConfig.anchorRotate;
        switch (step) {
            case SHIELD_LOW: {
                if (HunterConfig.anchorNoShield || low == null) {
                    step = Step.ANCHOR;
                    return Result.ADVANCE;
                }
                if (mc.world.getBlockState(low).isOf(Blocks.GLOWSTONE)) {
                    step = HunterConfig.anchorDoubleShield ? Step.SHIELD_HIGH : Step.ANCHOR;
                    return Result.ADVANCE;
                }
                if (CombatUtil.placeBlock(mc, p, low, glow, rot)) {
                    fails = 0;
                    return Result.ACTED;
                }
                return fail();
            }
            case SHIELD_HIGH: {
                if (HunterConfig.anchorNoShield || high == null) {
                    step = Step.ANCHOR;
                    return Result.ADVANCE;
                }
                if (mc.world.getBlockState(high).isOf(Blocks.GLOWSTONE)) {
                    step = Step.ANCHOR;
                    return Result.ADVANCE;
                }
                if (CombatUtil.placeBlock(mc, p, high, glow, rot)) {
                    fails = 0;
                    return Result.ACTED;
                }
                return fail();
            }
            case ANCHOR: {
                BlockState st = mc.world.getBlockState(anchor);
                if (st.isOf(Blocks.RESPAWN_ANCHOR)) {
                    step = Step.CHARGE;
                    return Result.ADVANCE;
                }
                if (CombatUtil.placeBlock(mc, p, anchor, anchorSlot, rot)) {
                    fails = 0;
                    return Result.ACTED;
                }
                return fail();
            }
            case CHARGE: {
                BlockState st = mc.world.getBlockState(anchor);
                if (!st.isOf(Blocks.RESPAWN_ANCHOR)) {
                    step = Step.ANCHOR;
                    return fail();
                }
                if (st.get(RespawnAnchorBlock.CHARGES) >= 1) {
                    step = Step.EXPLODE;
                    return Result.ADVANCE;
                }
                CombatUtil.useOnBlock(mc, p, anchor, Direction.UP, glow, rot);
                return Result.ACTED;
            }
            case EXPLODE: {
                BlockState st = mc.world.getBlockState(anchor);
                if (!st.isOf(Blocks.RESPAWN_ANCHOR)) {
                    reset();
                    return Result.FAIL;
                }
                int use = nonGlowstoneSlot(inv);
                CombatUtil.useOnBlock(mc, p, anchor, Direction.UP, use, rot);
                reset();
                cooldown = HunterConfig.anchorNoShield ? 5 : 8;
                return Result.ACTED;
            }
            default:
                reset();
                return Result.FAIL;
        }
    }

    private static Result fail() {
        if (++fails > 6) reset();
        return Result.FAIL;
    }

    private static int nonGlowstoneSlot(PlayerInventory inv) {
        int sword = -1;
        int other = -1;
        for (int i = 0; i < 9; i++) {
            if (inv.getStack(i).isOf(Items.GLOWSTONE)) continue;
            if (inv.getStack(i).isEmpty()) return i;
            if (sword < 0 && inv.getStack(i).isIn(ItemTags.SWORDS)) sword = i;
            if (other < 0) other = i;
        }
        if (sword >= 0) return sword;
        return other >= 0 ? other : inv.getSelectedSlot();
    }
}
