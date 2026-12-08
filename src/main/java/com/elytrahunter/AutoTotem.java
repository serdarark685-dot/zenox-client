package com.elytrahunter;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.item.Items;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Two totem modules that watch the offhand and refill it right after a totem pops:
 *
 *  - Auto Totem: swaps straight from the inventory (no screen is shown), delay in ticks.
 *  - Auto Inventory Totem: really opens the inventory screen, swaps a totem into the offhand
 *    and closes it again. Delay (ticks) is the wait between "open", "swap" and "close";
 *    0 = everything in the same tick as the pop is noticed.
 */
final class AutoTotem {

    private static final Handler QUICK = new Handler(false);
    private static final Handler INVENTORY = new Handler(true);

    private AutoTotem() {}

    static void tick(MinecraftClient mc) {
        QUICK.tick(mc, HunterConfig.totemEnabled, HunterConfig.totemDelay, HunterConfig.totemOnlyOnPop);
        INVENTORY.tick(mc, HunterConfig.invTotemEnabled, HunterConfig.invTotemDelay, HunterConfig.invTotemOnlyOnPop);
    }

    private static final class Handler {
        private final boolean openScreen;
        private boolean hadTotem;
        /** 0 = idle, 1 = waiting to open / swap, 2 = screen is open, waiting to swap. */
        private int phase;
        private int wait;

        Handler(boolean openScreen) {
            this.openScreen = openScreen;
        }

        void reset() {
            hadTotem = false;
            phase = 0;
            wait = 0;
        }

        void tick(MinecraftClient mc, boolean enabled, int delay, boolean onlyOnPop) {
            ClientPlayerEntity p = mc.player;
            if (!enabled || p == null || mc.world == null || mc.interactionManager == null) {
                reset();
                return;
            }

            boolean has = p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING);
            boolean popped = hadTotem && !has;
            hadTotem = has;

            if (phase == 0) {
                boolean trigger = popped || (!onlyOnPop && p.getOffHandStack().isEmpty());
                if (!trigger) return;
                phase = 1;
                wait = delay;
            }
            if (wait > 0) {
                wait--;
                return;
            }

            if (phase == 1) {
                if (openScreen && mc.currentScreen == null && p.currentScreenHandler == p.playerScreenHandler) {
                    mc.setScreen(new InventoryScreen(p));
                    if (delay > 0) {
                        phase = 2;
                        wait = delay;
                        return;
                    }
                }
                finish(mc, p);
            } else {
                finish(mc, p);
            }
        }

        private void finish(MinecraftClient mc, ClientPlayerEntity p) {
            phase = 0;
            wait = 0;
            boolean screenIsOurs = openScreen && mc.currentScreen instanceof InventoryScreen;
            // another container (chest, ...) is open: leave it alone
            if (p.currentScreenHandler == p.playerScreenHandler) {
                int slot = findTotemSlot(p);
                if (slot >= 0) {
                    // button 40 = swap with the offhand
                    mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, p);
                }
            }
            if (screenIsOurs) {
                p.closeHandledScreen();
            }
        }
    }

    /** Container slot id of a totem: main inventory first, then the hotbar. -1 if none. */
    private static int findTotemSlot(ClientPlayerEntity p) {
        PlayerInventory inv = p.getInventory();
        for (int i = 9; i < 36; i++) {
            if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return i;
        }
        for (int i = 0; i < 9; i++) {
            if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return 36 + i;
        }
        return -1;
    }
}
