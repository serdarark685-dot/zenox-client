package com.elytrahunter;

import net.minecraft.util.Hand;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;

import java.util.Locale;

/**
 * Anarchy combat modules:
 * Surround, AutoMine, AutoArmor, Criticals, TriggerBot, AutoGapple, AutoXP.
 */
final class AnarchyCombat {

    private static final Direction[] HORIZONTAL = {
            Direction.NORTH, Direction.SOUTH,
            Direction.EAST, Direction.WEST
    };

    private static int armorCooldown;
    private static double xpAcc;

    private AnarchyCombat() {}

    static void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null) return;

        surround(mc, p);
        autoMine(mc, p);
        autoArmor(mc, p);
        triggerBot(mc, p);
        autoGapple(mc, p);
        autoXp(mc, p);
    }

    /** Called by KillAura / TriggerBot right before attacking. */
    static void applyCriticals(ClientPlayerEntity p) {
        if (!HunterConfig.criticalsEnabled || p == null) return;
        if (p.isOnGround() && !p.isTouchingWater() && !p.isInLava() && !p.isGliding()) {
            Vec3d v = p.getVelocity();
            p.setVelocity(v.x, 0.10, v.z);
        }
    }

    // ------------------------------------------------------------------ 1. Surround
    private static void surround(MinecraftClient mc, ClientPlayerEntity p) {
        if (!HunterConfig.surroundEnabled) return;
        if (HunterConfig.surroundOnlyGround && !p.isOnGround()) return;
        int obs = CombatUtil.findHotbar(p.getInventory(), Items.OBSIDIAN);
        if (obs < 0) return;

        BlockPos feet = BlockPos.ofFloored(p.getX(), p.getY(), p.getZ());
        for (Direction d : HORIZONTAL) {
            BlockPos pos = feet.offset(d);
            BlockState st = mc.world.getBlockState(pos);
            if (st.isAir() || st.isReplaceable()) {
                if (CombatUtil.placeBlock(mc, p, pos, obs, HunterConfig.surroundRotate)) {
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ 2. Auto Mine
    private static void autoMine(MinecraftClient mc, ClientPlayerEntity p) {
        if (!HunterConfig.autoMineEnabled) return;
        AbstractClientPlayerEntity target = CombatUtil.nearestTarget(mc, p, HunterConfig.autoMineRange + 2.0);
        if (target == null) return;

        int pickSlot = findBestPickaxe(p.getInventory());
        if (pickSlot < 0) return;

        BlockPos tFeet = BlockPos.ofFloored(target.getX(), target.getY(), target.getZ());
        Vec3d eye = CombatUtil.eye(p);
        BlockPos bestBlock = null;
        double bestDist = HunterConfig.autoMineRange * HunterConfig.autoMineRange;

        for (Direction d : HORIZONTAL) {
            BlockPos cand = tFeet.offset(d);
            BlockState st = mc.world.getBlockState(cand);
            if (!st.isOf(Blocks.OBSIDIAN) && !st.isOf(Blocks.RESPAWN_ANCHOR)) continue;
            double dx = cand.getX() + 0.5 - eye.x;
            double dy = cand.getY() + 0.5 - eye.y;
            double dz = cand.getZ() + 0.5 - eye.z;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 <= bestDist) {
                bestDist = d2;
                bestBlock = cand;
            }
        }
        if (bestBlock == null) return;

        p.getInventory().setSelectedSlot(pickSlot);
        if (HunterConfig.autoMineRotate) {
            CombatUtil.lookAt(p, new Vec3d(bestBlock.getX() + 0.5, bestBlock.getY() + 0.5, bestBlock.getZ() + 0.5));
        }
        mc.interactionManager.updateBlockBreakingProgress(bestBlock, Direction.UP);
        p.swingHand(Hand.MAIN_HAND);
    }

    private static int findBestPickaxe(PlayerInventory inv) {
        int best = -1;
        int bestScore = 0;
        for (int i = 0; i < 9; i++) {
            String key = inv.getStack(i).getItem().getTranslationKey().toLowerCase(Locale.ROOT);
            if (!key.contains("pickaxe")) continue;
            int score = materialScore(key);
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    private static int materialScore(String key) {
        if (key.contains("netherite")) return 6;
        if (key.contains("diamond")) return 5;
        if (key.contains("iron")) return 4;
        if (key.contains("golden") || key.contains("gold")) return 3;
        if (key.contains("stone")) return 2;
        return 1;
    }

    // ------------------------------------------------------------------ 3. Auto Armor
    private static void autoArmor(MinecraftClient mc, ClientPlayerEntity p) {
        if (!HunterConfig.autoArmorEnabled || p.currentScreenHandler != p.playerScreenHandler) return;
        if (armorCooldown > 0) {
            armorCooldown--;
            return;
        }

        EquipmentSlot[] slots = {
                EquipmentSlot.HEAD, // HEAD
                EquipmentSlot.CHEST, // CHEST
                EquipmentSlot.LEGS, // LEGS
                EquipmentSlot.FEET  // FEET
        };
        String[] types = {"helmet", "chestplate", "leggings", "boots"};

        PlayerInventory inv = p.getInventory();
        for (int a = 0; a < 4; a++) {
            ItemStack equipped = p.getEquippedStack(slots[a]);
            int curScore = equipped.isEmpty() ? 0 : materialScore(equipped.getItem().getTranslationKey().toLowerCase(Locale.ROOT));
            if (a == 1 && equipped.isOf(Items.ELYTRA)) continue; // keep elytra if worn

            int bestSlot = -1;
            int bestScore = curScore;
            for (int i = 9; i < 36; i++) {
                String k = inv.getStack(i).getItem().getTranslationKey().toLowerCase(Locale.ROOT);
                if (!k.contains(types[a])) continue;
                int s = materialScore(k);
                if (s > bestScore) {
                    bestScore = s;
                    bestSlot = i;
                }
            }
            for (int i = 0; i < 9; i++) {
                String k = inv.getStack(i).getItem().getTranslationKey().toLowerCase(Locale.ROOT);
                if (!k.contains(types[a])) continue;
                int s = materialScore(k);
                if (s > bestScore) {
                    bestScore = s;
                    bestSlot = 36 + i;
                }
            }
            if (bestSlot >= 0) {
                mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, bestSlot, 0, SlotActionType.QUICK_MOVE, p);
                armorCooldown = HunterConfig.autoArmorDelay;
                return;
            }
        }
    }

    // ------------------------------------------------------------------ 4. TriggerBot
    private static void triggerBot(MinecraftClient mc, ClientPlayerEntity p) {
        if (!HunterConfig.triggerBotEnabled) return;
        if (mc.crosshairTarget == null || mc.crosshairTarget.getType() != HitResult.Type.ENTITY) return;
        Entity target = ((EntityHitResult) mc.crosshairTarget).getEntity();
        if (target == null || target == p || !target.isAlive()) return;
        if (p.distanceTo(target) > HunterConfig.triggerBotRange) return;
        if (HunterConfig.triggerBotCooldown && p.getAttackCooldownProgress(0.0f) < 0.9f) return;

        applyCriticals(p);
        mc.interactionManager.attackEntity(p, target);
        p.swingHand(Hand.MAIN_HAND);
    }

    // ------------------------------------------------------------------ 5. Auto Gapple
    private static void autoGapple(MinecraftClient mc, ClientPlayerEntity p) {
        if (!HunterConfig.autoGappleEnabled || p.currentScreenHandler != p.playerScreenHandler) return;
        float hp = p.getHealth() + p.getAbsorptionAmount();
        if (hp > HunterConfig.autoGappleHealth) return;
        if (HunterConfig.totemEnabled && hp <= 6.0f) return; // prioritize totem when critically low

        ItemStack off = p.getOffHandStack();
        if (off.isOf(Items.GOLDEN_APPLE) || off.isOf(Items.ENCHANTED_GOLDEN_APPLE)) return;

        int slot = findGappleSlot(p.getInventory());
        if (slot >= 0) {
            mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, p);
        }
    }

    private static int findGappleSlot(PlayerInventory inv) {
        for (int i = 9; i < 36; i++) {
            ItemStack s = inv.getStack(i);
            if (s.isOf(Items.ENCHANTED_GOLDEN_APPLE) || s.isOf(Items.GOLDEN_APPLE)) return i;
        }
        for (int i = 0; i < 9; i++) {
            ItemStack s = inv.getStack(i);
            if (s.isOf(Items.ENCHANTED_GOLDEN_APPLE) || s.isOf(Items.GOLDEN_APPLE)) return 36 + i;
        }
        return -1;
    }

    // ------------------------------------------------------------------ 6. Auto XP
    private static void autoXp(MinecraftClient mc, ClientPlayerEntity p) {
        if (!HunterConfig.autoXpEnabled) {
            xpAcc = 0.0;
            return;
        }
        int xpSlot = CombatUtil.findHotbar(p.getInventory(), Items.EXPERIENCE_BOTTLE);
        if (xpSlot < 0) return;

        xpAcc = Math.min(xpAcc + HunterConfig.autoXpSpeed / 20.0, 1.0);
        if (xpAcc < 1.0) return;
        xpAcc -= 1.0;

        PlayerInventory inv = p.getInventory();
        int prev = inv.getSelectedSlot();
        float oldPitch = p.getPitch();
        inv.setSelectedSlot(xpSlot);
        p.setPitch(90.0f);
        mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
        p.swingHand(Hand.MAIN_HAND);
        p.setPitch(oldPitch);
        inv.setSelectedSlot(prev);
    }
}
