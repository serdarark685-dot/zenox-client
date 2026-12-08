package com.elytrahunter;

import net.minecraft.class_1661;
import net.minecraft.class_1713;
import net.minecraft.class_1802;
import net.minecraft.class_310;
import net.minecraft.class_490;
import net.minecraft.class_746;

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

    static void tick(class_310 mc) {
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

        void tick(class_310 mc, boolean enabled, int delay, boolean onlyOnPop) {
            class_746 p = mc.field_1724;
            if (!enabled || p == null || mc.field_1687 == null || mc.field_1761 == null) {
                reset();
                return;
            }

            boolean has = p.method_6079().method_31574(class_1802.field_8288);
            boolean popped = hadTotem && !has;
            hadTotem = has;

            if (phase == 0) {
                boolean trigger = popped || (!onlyOnPop && p.method_6079().method_7960());
                if (!trigger) return;
                phase = 1;
                wait = delay;
            }
            if (wait > 0) {
                wait--;
                return;
            }

            if (phase == 1) {
                if (openScreen && mc.field_1755 == null && p.field_7512 == p.field_7498) {
                    mc.method_1507(new class_490(p));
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

        private void finish(class_310 mc, class_746 p) {
            phase = 0;
            wait = 0;
            boolean screenIsOurs = openScreen && mc.field_1755 instanceof class_490;
            // another container (chest, ...) is open: leave it alone
            if (p.field_7512 == p.field_7498) {
                int slot = findTotemSlot(p);
                if (slot >= 0) {
                    // button 40 = swap with the offhand
                    mc.field_1761.method_2906(p.field_7498.field_7763, slot, 40, class_1713.field_7791, p);
                }
            }
            if (screenIsOurs) {
                p.method_7346();
            }
        }
    }

    /** Container slot id of a totem: main inventory first, then the hotbar. -1 if none. */
    private static int findTotemSlot(class_746 p) {
        class_1661 inv = p.method_31548();
        for (int i = 9; i < 36; i++) {
            if (inv.method_5438(i).method_31574(class_1802.field_8288)) return i;
        }
        for (int i = 0; i < 9; i++) {
            if (inv.method_5438(i).method_31574(class_1802.field_8288)) return 36 + i;
        }
        return -1;
    }
}
