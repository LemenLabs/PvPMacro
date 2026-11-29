package com.pvpmacro;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import java.lang.reflect.Method;

/**
 * Clicks in the player's own inventory (used while no screen is open).
 * Shared by Auto Totem and Restock.
 *
 * Minecraft 26.2 replaced ClickType with ContainerInput and renamed the
 * GameMode method to handleContainerInput(int, int, int, ContainerInput, Player).
 * We look the method up by parameter types so it keeps working across mappings.
 *
 * Menu slots: 0-8 crafting/armor, 9-35 main inventory, 36-44 hotbar, 45 offhand.
 */
final class Containers {
    static final int OFFHAND_MENU_SLOT = 45;
    private static Method click;
    private static Class<?> inputClass;
    private static boolean searched = false;

    private Containers() {}

    /** Inventory index (0-8 hotbar, 9-35 main) → menu slot number. */
    static int menuSlotOfInventoryIndex(int invIndex) {
        return invIndex < 9 ? 36 + invIndex : invIndex;
    }

    private static void find(Minecraft mc) {
        if (searched || mc.gameMode == null || mc.player == null) return;
        searched = true;

        // 26.2+ : handleContainerInput(int, int, int, ContainerInput, Player)
        for (Method m : mc.gameMode.getClass().getMethods()) {
            Class<?>[] t = m.getParameterTypes();
            if (t.length == 5
                    && t[0] == int.class
                    && t[1] == int.class
                    && t[2] == int.class
                    && t[3].isEnum()
                    && (t[3].getSimpleName().equals("ContainerInput")
                        || t[3].getSimpleName().equals("ClickType"))
                    && t[4].isAssignableFrom(mc.player.getClass())) {
                click = m;
                inputClass = t[3];
                PvpLog.info("container click method: " + m.getName()
                        + "  input enum: " + t[3].getName());
                return;
            }
        }
        PvpLog.info("NO container click method found on "
                + mc.gameMode.getClass().getName()
                + " - see the 'diag:' lines for what exists");
    }

    /**
     * One click. type is a ContainerInput / ClickType name
     * (PICKUP, SWAP, QUICK_MOVE, …).
     * button as in vanilla (SWAP with 40 = swap with the offhand).
     *
     * Uses the player's current containerMenu.containerId so the click is
     * accepted even when no screen is open (player inventory is still container 0).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static boolean click(Minecraft mc, int menuSlot, int button, String type) {
        find(mc);
        if (click == null) return false;
        try {
            Object input = Enum.valueOf((Class) inputClass, type);
            int containerId = 0;
            try {
                Object menu = Reflect.field(mc.player, "containerMenu");
                if (menu != null) {
                    Object id = Reflect.field(menu, "containerId");
                    if (id instanceof Integer) containerId = (Integer) id;
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {}

            click.invoke(mc.gameMode, containerId, menuSlot, button, input, mc.player);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            PvpLog.info("container click failed (" + type + " slot " + menuSlot + "): " + e);
            return false;
        }
    }

    /** True when nothing is held on the mouse cursor (or it cannot be read). */
    static boolean cursorEmpty(Minecraft mc) {
        try {
            Object menu = Reflect.field(mc.player, "containerMenu");
            Object carried = Reflect.invokeAny(menu, new String[]{"getCarried"});
            return ((ItemStack) carried).isEmpty();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return true;
        }
    }
}
