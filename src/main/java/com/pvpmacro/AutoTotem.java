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
 * Move order (26.2 fixed):
 *   1) ContainerInput.SWAP + button 40 (one click)
 *   2) Three-click PICKUP sequence (works for hotbar and main inventory)
 *   3) Hotbar-only: select slot + SWAP_ITEM_WITH_OFFHAND packet
 *
 * After a permanent failure we back off for several seconds so the log is not spammed.
 */
final class AutoTotem {
    private static int waited = 0;
    private static boolean warned = false;
    private static int check = 0;
    private static boolean reportedNone = false;
    /** After a failed move, wait this many ticks before trying again. */
    private static int failCooldown = 0;

    private AutoTotem() {}

    static void toggle(Minecraft mc) {
        Config c = Config.get();
        c.autoTotemEnabled = !c.autoTotemEnabled;
        Config.save();
        waited = 0;
        failCooldown = 0;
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
        if (failCooldown > 0) { failCooldown--; return; }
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
        boolean ok = moveToOffhand(mc, slot);
        if (ok) {
            check = 8;
        } else {
            // permanent failure this tick → back off 3 seconds so we don't flood the log
            failCooldown = 60;
        }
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
     * Prefer SWAP 40. If that fails, use a three-click PICKUP sequence.
     * Last resort for hotbar only: swap-hands packet.
     * @return true if a move was attempted successfully
     */
    private static boolean moveToOffhand(Minecraft mc, int invSlot) {
        int menuSlot = Containers.menuSlotOfInventoryIndex(invSlot);

        // 1) Preferred: single SWAP with offhand (button 40)
        if (Containers.click(mc, menuSlot, 40, "SWAP")) {
            PvpLog.info("auto totem: SWAP inventory slot " + invSlot + " (menu " + menuSlot + ") with offhand");
            return true;
        }

        // 2) Robust fallback for any slot
        if (moveByPickup(mc, menuSlot)) {
            PvpLog.info("auto totem: PICKUP sequence for inventory slot " + invSlot + " (menu " + menuSlot + ")");
            return true;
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
            return sent;
        }

        PvpLog.info("auto totem: all move methods failed for main-inventory totem at slot " + invSlot);
        if (!warned) {
            warned = true;
            Steps.msg(mc, "PvP Macro: auto totem could not move a main-inventory totem (see the log)");
        }
        return false;
    }

    /**
     * Three-click PICKUP:
     *   1. pick up the totem
     *   2. place it into the offhand (menu slot 45)
     *   3. if the cursor still holds the previous offhand item, put it back
     */
    private static boolean moveByPickup(Minecraft mc, int srcMenuSlot) {
        if (!Containers.click(mc, srcMenuSlot, 0, "PICKUP")) return false;
        if (!Containers.click(mc, Containers.OFFHAND_MENU_SLOT, 0, "PICKUP")) {
            Containers.click(mc, srcMenuSlot, 0, "PICKUP"); // put totem back
            return false;
        }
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
