package com.pvpmacro;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * NEW (1.2.0). The "Keybinds" and "Presets" tabs of the menu.
 *
 * Keybinds: one row per keybind (click it, then press the new key; Delete unbinds), a Reset button per row, and a Reset ALL row.
 * A key that two features share is marked in red and listed at the top. Rebinding reads the keyboard / mouse straight from GLFW (polled once
 * per tick while a row is waiting for a key), so it does not depend on how the game names its key-press handler.
 *
 * Presets: the built-in presets and the player's own, each with Load; own presets also have Rename and Delete (asks twice). "Save current keys"
 * opens a name box. Everything is saved at once (PresetStore) and keys are written to options.txt (KeyBinds.commit).
 */
final class KeybindPanel {
    private enum Naming { NONE, NEW, RENAME }

    private static int capturing = -1;                       // index into KeyBinds.entries() of the row waiting for a key, or -1
    private static final boolean[] prevKey = new boolean[GLFW.GLFW_KEY_LAST + 1];
    private static final boolean[] prevMouse = new boolean[GLFW.GLFW_MOUSE_BUTTON_LAST + 1];
    private static long windowHandle = 0L;

    private static String status = "";
    private static String pendingDelete = null;
    private static Naming naming = Naming.NONE;
    private static String renameFrom = null;
    private static Object nameBox = null, nameInfo = null;
    private static boolean boxFailed = false;

    private KeybindPanel() {}

    /** Forget any half-finished action (menu opened, or another tab was picked). */
    static void reset() {
        capturing = -1; status = ""; pendingDelete = null; naming = Naming.NONE; renameFrom = null; nameBox = null; nameInfo = null; boxFailed = false; previewName = null;
    }

    private static void rebuild() { MenuScreen m = MenuScreen.current; if (m != null) m.build(); }

    // ================================================================== Keybinds tab
    static List<MenuScreen.Row> keybindRows() {
        Minecraft mc = Minecraft.getInstance();
        List<MenuScreen.Row> rows = new ArrayList<>();
        List<KeyBinds.Entry> entries = KeyBinds.entries();
        Map<KeyBinds.Entry, List<String>> clashes = KeyBinds.conflicts(mc);

        rows.add(MenuScreen.info(!status.isEmpty() ? status
                : capturing >= 0 ? "Press the new key (Del = unbind)" : "Click a key, then press the new one"));
        for (String line : conflictLines(entries, clashes)) rows.add(MenuScreen.info(line));

        for (int i = 0; i < entries.size(); i++) {
            final int index = i;
            final KeyBinds.Entry e = entries.get(i);
            final boolean clash = clashes.containsKey(e);
            rows.add((s, x, y) -> {
                String key = capturing == index ? "> press a key <" : KeyBinds.display(e);
                Ui.button(s, (clash ? "§c! §r" : "") + e.label + ": " + key, x, y, 156, 20, () -> toggleCapture(index));
                Object reset = Ui.button(s, "Reset", x + 160, y, 40, 20, () -> {
                    boolean ok = KeyBinds.reset(Minecraft.getInstance(), e);
                    capturing = -1;
                    status = ok ? e.label + " reset to " + KeyBinds.display(e) : "Reset failed (see the log)";
                    rebuild();
                });
                Ui.setActive(reset, !KeyBinds.isDefault(e));
            });
        }
        rows.add(MenuScreen.action("Reset ALL keybinds", () -> {
            boolean ok = KeyBinds.resetAll(Minecraft.getInstance());
            PresetStore.get().setActive(PresetStore.DEFAULT);
            capturing = -1;
            status = ok ? "All keybinds reset to default" : "Reset finished with errors (see the log)";
            rebuild();
        }));
        return rows;
    }

    /** "! Stun Slam / Sword Swap: Z", at most two lines (+ a count). Each clashing key is listed once. */
    private static List<String> conflictLines(List<KeyBinds.Entry> entries, Map<KeyBinds.Entry, List<String>> clashes) {
        List<String> lines = new ArrayList<>();
        if (clashes.isEmpty()) return lines;
        Map<String, List<String>> byKey = new LinkedHashMap<>();       // key name -> everything on it
        for (KeyBinds.Entry e : entries) {
            List<String> with = clashes.get(e);
            if (with == null) continue;
            List<String> group = byKey.computeIfAbsent(KeyBinds.display(e), k -> new ArrayList<>());
            if (!group.contains(e.label)) group.add(e.label);
            for (String other : with) if (!group.contains(other)) group.add(other);
        }
        int shown = 0;
        for (Map.Entry<String, List<String>> g : byKey.entrySet()) {
            if (shown++ == 2) { lines.add("§c+" + (byKey.size() - 2) + " more shared key(s)"); break; }
            lines.add("§c! " + String.join(" / ", g.getValue()) + ": " + g.getKey());
        }
        return lines;
    }

    private static void toggleCapture(int index) {
        if (capturing == index) { capturing = -1; status = ""; rebuild(); return; }
        Minecraft mc = Minecraft.getInstance();
        long w = window(mc);
        if (w == 0L) { status = "Cannot read the keyboard (see the log)"; rebuild(); return; }
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) prevKey[k] = GLFW.glfwGetKey(w, k) == GLFW.GLFW_PRESS;     // keys already down do not count
        for (int b = 0; b <= GLFW.GLFW_MOUSE_BUTTON_LAST; b++) prevMouse[b] = GLFW.glfwGetMouseButton(w, b) == GLFW.GLFW_PRESS;
        capturing = index;
        status = "";
        rebuild();
    }

    /** Called every client tick while the menu is open (MenuScreen.tickFallback). Binds the first new key or mouse button pressed. */
    static void tick(Minecraft mc) {
        if (capturing < 0) return;
        List<KeyBinds.Entry> entries = KeyBinds.entries();
        if (capturing >= entries.size()) { capturing = -1; return; }
        long w = window(mc);
        if (w == 0L) { capturing = -1; status = "Cannot read the keyboard (see the log)"; rebuild(); return; }

        int key = -1, button = -1;
        for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
            boolean down = GLFW.glfwGetKey(w, k) == GLFW.GLFW_PRESS;
            if (down && !prevKey[k] && key < 0 && k != GLFW.GLFW_KEY_ESCAPE && k != GLFW.GLFW_KEY_TAB) key = k;   // Esc closes the menu, Tab moves the focus
            prevKey[k] = down;
        }
        for (int b = 2; b <= GLFW.GLFW_MOUSE_BUTTON_LAST; b++) {      // buttons 0 and 1 (left / right) are the menu's own
            boolean down = GLFW.glfwGetMouseButton(w, b) == GLFW.GLFW_PRESS;
            if (down && !prevMouse[b] && button < 0) button = b;
            prevMouse[b] = down;
        }
        if (key < 0 && button < 0) return;

        KeyBinds.Entry e = entries.get(capturing);
        boolean ok;
        if (key == GLFW.GLFW_KEY_DELETE) ok = KeyBinds.setKeyboardKey(e, GLFW.GLFW_KEY_UNKNOWN);
        else if (key >= 0) ok = KeyBinds.setKeyboardKey(e, key);
        else ok = KeyBinds.setMouseButton(e, button);
        ok &= KeyBinds.commit(mc);
        capturing = -1;
        status = ok ? e.label + " = " + KeyBinds.display(e) : "Could not change the key (see the log)";
        rebuild();
    }

    private static long window(Minecraft mc) {
        if (windowHandle != 0L) return windowHandle;
        try {
            Object win = Reflect.invokeAny(mc, new String[]{"getWindow"});
            windowHandle = ((Number) Reflect.invokeAny(win, new String[]{"handle", "getWindow", "window"})).longValue();
        } catch (ReflectiveOperationException | RuntimeException x) {
            PvpLog.info("keybinds: cannot get the window handle: " + x);
        }
        return windowHandle;
    }

    // ================================================================== Presets tab
    /** Selected preset name for preview (null = show active). */
    private static String previewName = null;

    static List<MenuScreen.Row> presetRows() {
        if (naming != Naming.NONE) return namingRows();
        PresetStore store = PresetStore.get();
        List<MenuScreen.Row> rows = new ArrayList<>();
        String active = store.active();
        boolean modified = !KeyBinds.matches(keysOf(store, active));
        String shown = previewName != null ? previewName : active;
        Map<String, String> shownKeys = keysOf(store, shown);

        rows.add(MenuScreen.info("Active: " + active + (modified ? " (changed)" : "")));
        rows.add(MenuScreen.info(!status.isEmpty() ? status
                : store.isBuiltIn(active) ? KeyBinds.builtInInfo(active) : "Your own preset"));

        // Preview of the selected (or active) preset's bindings
        rows.add(MenuScreen.info("--- Preview: " + shown + " ---"));
        if (shownKeys != null && !shownKeys.isEmpty()) {
            StringBuilder line = new StringBuilder();
            int n = 0;
            for (KeyBinds.Entry e : KeyBinds.entries()) {
                String keyName = shownKeys.get(e.id);
                if (keyName == null) continue;
                String shortKey = keyName.contains(".") ? keyName.substring(keyName.lastIndexOf('.') + 1) : keyName;
                if (shortKey.equalsIgnoreCase("unknown") || shortKey.equalsIgnoreCase("unbound")) shortKey = "—";
                String bit = e.label + "=" + shortKey;
                if (line.length() + bit.length() > 28 && line.length() > 0) {
                    rows.add(MenuScreen.info(line.toString()));
                    line = new StringBuilder();
                }
                if (line.length() > 0) line.append("  ");
                line.append(bit);
                n++;
            }
            if (line.length() > 0) rows.add(MenuScreen.info(line.toString()));
            if (n == 0) rows.add(MenuScreen.info("(uses factory defaults)"));
        } else {
            rows.add(MenuScreen.info("(factory defaults for every macro)"));
        }

        // Built-in presets: click = select preview, second row button Apply
        for (String name : KeyBinds.builtInNames()) {
            final String n = name;
            rows.add((s, x, y) -> {
                boolean sel = n.equals(shown);
                Ui.button(s, (sel ? "> " : "") + "[Built-in] " + n, x, y, 140, 20, () -> {
                    previewName = n; status = "Selected " + n + " — press Apply to load"; rebuild();
                });
                Ui.button(s, "Apply", x + 142, y, 58, 20, () -> load(n, KeyBinds.builtInKeys(n)));
            });
        }
        // User presets
        for (String name : store.userNames()) {
            final String n = name;
            final boolean confirm = n.equals(pendingDelete);
            rows.add((s, x, y) -> {
                boolean sel = n.equals(shown);
                Ui.button(s, (sel ? "> " : "") + n, x, y, 90, 20, () -> {
                    previewName = n; status = "Selected " + n + " — press Apply to load"; rebuild();
                });
                Ui.button(s, "Apply", x + 92, y, 44, 20, () -> load(n, store.userKeys(n)));
                Ui.button(s, "Rename", x + 138, y, 30, 20, () -> startNaming(Naming.RENAME, n));
                Ui.button(s, confirm ? "Sure?" : "Del", x + 170, y, 30, 20, () -> {
                    if (!n.equals(pendingDelete)) { pendingDelete = n; status = "Click Del again to remove " + n; rebuild(); return; }
                    String err = store.delete(n);
                    pendingDelete = null;
                    if (n.equals(previewName)) previewName = null;
                    status = err != null ? err : "Deleted " + n;
                    rebuild();
                });
            });
        }
        rows.add(MenuScreen.action("Save current keys as new preset", () -> startNaming(Naming.NEW, null)));
        rows.add(MenuScreen.action("Reset to Default preset", () -> load(PresetStore.DEFAULT, KeyBinds.builtInKeys(PresetStore.DEFAULT))));
        return rows;
    }

        private static Map<String, String> keysOf(PresetStore store, String name) {
        Map<String, String> keys = KeyBinds.builtInKeys(name);
        return keys != null ? keys : store.userKeys(name);
    }

    private static void load(String name, Map<String, String> keys) {
        pendingDelete = null;
        capturing = -1;
        if (keys == null) { status = "That preset is missing"; rebuild(); return; }
        int failed = KeyBinds.apply(Minecraft.getInstance(), keys);
        String err = PresetStore.get().setActive(name);
        previewName = null;
        status = failed > 0 ? "Loaded " + name + ", " + failed + " problem(s): see the log" : err != null ? err : "Loaded " + name;
        rebuild();
    }

    // ---------------------------------------------------------------- naming (save as / rename)
    private static void startNaming(Naming mode, String from) {
        pendingDelete = null; capturing = -1; status = "";
        naming = mode; renameFrom = from; boxFailed = false; nameBox = null; nameInfo = null;
        rebuild();
    }

    private static List<MenuScreen.Row> namingRows() {
        List<MenuScreen.Row> rows = new ArrayList<>();
        final boolean isNew = naming == Naming.NEW;
        rows.add((s, x, y) -> {
            nameBox = Ui.editBox(s, x, y, 200, 20, isNew ? suggestName() : renameFrom, PresetStore.MAX_NAME);
            boxFailed = nameBox == null;
        });
        rows.add((s, x, y) -> {
            nameInfo = Ui.button(s, boxFailed ? "No text box here: auto name" : isNew ? "Type a name, then Save" : "Type the new name", x, y + 2, 200, 20, () -> { });
            Ui.setActive(nameInfo, false);
        });
        rows.add((s, x, y) -> {
            Ui.button(s, isNew ? "Save" : "Rename", x, y + 4, 98, 20, KeybindPanel::confirmNaming);
            Ui.button(s, "Cancel", x + 102, y + 4, 98, 20, () -> { naming = Naming.NONE; status = ""; rebuild(); });
        });
        return rows;
    }

    private static String suggestName() {
        PresetStore store = PresetStore.get();
        for (int n = 1; n < 100; n++) {
            String name = "Preset " + n;
            if (!store.hasUser(name) && !store.isBuiltIn(name)) return name;
        }
        return "Preset";
    }

    private static void confirmNaming() {
        PresetStore store = PresetStore.get();
        boolean isNew = naming == Naming.NEW;
        String text = nameBox != null ? Ui.getText(nameBox) : (isNew ? suggestName() : null);
        if (text == null) { Ui.setLabel(nameInfo, "§cNo text box: cannot rename here"); return; }
        String clean = PresetStore.cleanName(text);
        boolean overwrite = isNew && store.hasUser(clean);
        String err = isNew ? store.save(text, KeyBinds.snapshot()) : store.rename(renameFrom, text);
        if (err != null) { Ui.setLabel(nameInfo, "§c" + err); return; }        // stay on this screen, the typed text is kept
        status = isNew ? (overwrite ? "Overwrote " : "Saved ") + clean : "Renamed to " + clean;
        naming = Naming.NONE;
        rebuild();
    }
}
