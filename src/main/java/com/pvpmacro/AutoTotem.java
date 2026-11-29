package com.pvpmacro;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.lang.reflect.Constructor;

/**
 * Keeps a totem of undying in the offhand while switched on (keybind, off by default).
 *
 * Move order (fixed for main-inventory support):
 *   1) Try ClickType.SWAP + button 40 (one click, works for hotbar and main inventory when reflection succeeds)
 *   2) Fallback for ANY slot: three-click PICKUP sequence
 *        - pick up the totem
 *        - place it into the offhand
 *        - put whatever was previously in the offhand back into the original slot
 *   3) Last-resort hotbar-only: select the slot + SWAP_ITEM_WITH_OFFHAND packet
 */
final class AutoTotem {
    private static int waited = 0;
    private static boolean warned = false;
    private static int check = 0;
    private static boolean reportedNone = false;

    private AutoTotem() {}

    static void toggle(Minecraft mc) {
        Config c = Config.get();
        c.autoTotemEnabled = !c.autoTotemEnabled;
        Config.save();
        waited = 0;
        Steps.msg(mc, "PvP Macro: auto totem " + (c.autoTotemEnabled ? "ON" : "OFF"));
    }

    static void tick(Minecraft mc, boolean macroRunning) {
        if (mc.player == null || mc.gameMode == null) return;
        if (check > 0 && --check == 0) {
            boolean ok = mc.player.getItemInHand(InteractionHand.OFF_HAND).is(Items.TOTEM_OF_UNDYING);
            Steps.msg(mc, ok
                    ? "PvP Macro: auto totem equipped"
                    : "PvP Macro: auto totem sent a swap but the offhand is still not a totem");
        }
        if (!Config.get().autoTotemEnabled || macroRunning || screenOpen(mc)) return;

        ItemStack off = mc.player.getItemInHand(InteractionHand.OFF_HAND);
        if (off.is(Items.TOTEM_OF_UNDYING)) {
            waited = 0;
            reportedNone = false;
            return;
        }
        if (!off.isEmpty() && !Config.get().autoTotemReplaceOffhand) {
            waited = 0;
            return;
        }

        int slot = findTotem(mc);
        if (slot < 0) {
            waited = 0;
            if (!reportedNone) {
                reportedNone = true;
                Steps.msg(mc, "PvP Macro: auto totem on, but no totem in your inventory");
            }
            return;
        }
        reportedNone = false;

        if (++waited <= Config.get().autoTotemDelayTicks) return;
        waited = 0;
        moveToOffhand(mc, slot);
        check = 8;
    }

    static boolean screenOpen(Minecraft mc) {
        try {
            return Reflect.field(mc, "screen") != null;
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    /** Inventory index 0-8 = hotbar, 9-35 = main inventory. */
    private static int findTotem(Minecraft mc) {
        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) return i;
        }
        return -1;
    }

    /**
     * Prefer SWAP 40 (one click). If that fails, use a three-click PICKUP sequence that works for
     * both hotbar and main-inventory slots. Only if both fail and the slot is in the hotbar, fall
     * back to the swap-hands packet.
     */
    private static void moveToOffhand(Minecraft mc, int invSlot) {
        int menuSlot = Containers.menuSlotOfInventoryIndex(invSlot);

        // 1) Preferred: single SWAP with offhand (button 40)
        if (Containers.click(mc, menuSlot, 40, "SWAP")) {
            PvpLog.info("auto totem: SWAP inventory slot " + invSlot + " (menu " + menuSlot + ") with offhand");
            return;
        }

        // 2) Robust fallback that works for main inventory as well as hotbar
        if (moveByPickup(mc, menuSlot)) {
            PvpLog.info("auto totem: PICKUP sequence for inventory slot " + invSlot + " (menu " + menuSlot + ")");
            return;
        }

        // 3) Last resort – hotbar only
        if (invSlot < 9) {
            int prev = mc.player.getInventory().getSelectedSlot();
            SlotSync.select(mc, invSlot);
            boolean sent = sendSwapHands(mc);
            SlotSync.select(mc, prev);
            PvpLog.info("auto totem: swap-hands packet " + (sent ? "sent" : "NOT sent"));
            if (!sent && !warned) {
                warned = true;
                Steps.msg(mc, "PvP Macro: auto totem cannot move items on this version (see the log)");
            }
        } else {
            PvpLog.info("auto totem: all move methods failed for main-inventory totem at slot " + invSlot);
            if (!warned) {
                warned = true;
                Steps.msg(mc, "PvP Macro: auto totem could not move a main-inventory totem (see the log)");
            }
        }
    }

    /**
     * Three-click PICKUP:
     *   1. pick up the totem from its inventory/menu slot
     *   2. place it into the offhand (menu slot 45)
     *   3. if the cursor still holds the previous offhand item, put it back where the totem came from
     */
    private static boolean moveByPickup(Minecraft mc, int srcMenuSlot) {
        if (!Containers.click(mc, srcMenuSlot, 0, "PICKUP")) return false;
        if (!Containers.click(mc, Containers.OFFHAND_MENU_SLOT, 0, "PICKUP")) {
            // try to put the totem back if the offhand click failed
            Containers.click(mc, srcMenuSlot, 0, "PICKUP");
            return false;
        }
        // if something (previous offhand item) is still on the cursor, return it to the original slot
        if (!Containers.cursorEmpty(mc)) {
            Containers.click(mc, srcMenuSlot, 0, "PICKUP");
        }
        return true;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean sendSwapHands(Minecraft mc) {
        try {
            Class<?> packetClass = Class.forName("net.minecraft.network.protocol.game.ServerboundPlayerActionPacket");
            Class<?> action = Class.forName("net.minecraft.network.protocol.game.ServerboundPlayerActionPacket$Action");
            Object swap = Enum.valueOf((Class<Enum>) action, "SWAP_ITEM_WITH_OFFHAND");
            Object packet = null;
            for (Constructor<?> c : packetClass.getConstructors()) {
                Class<?>[] t = c.getParameterTypes();
                if (t.length == 3 && t[0] == action && t[1] == BlockPos.class && t[2] == Direction.class) {
                    packet = c.newInstance(swap, BlockPos.ZERO, Direction.DOWN);
                    break;
                }
                if (t.length == 4 && t[0] == action && t[1] == BlockPos.class && t[2] == Direction.class && t[3] == int.class) {
                    packet = c.newInstance(swap, BlockPos.ZERO, Direction.DOWN, 0);
                    break;
                }
            }
            var conn = mc.getConnection();
            if (packet == null || conn == null) return false;
            conn.send((Packet<?>) packet);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            PvpLog.info("auto totem: swap-hands packet failed: " + e);
            return false;
        }
    }
}
