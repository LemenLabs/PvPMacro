# PvP Macro 1.2.0 - change report

## IMPORTANT before you build
* Copy `src/main/java` and `src/main/resources` over your repo, and **delete `src/main/java/com/pvpmacro/BowBoost.java`** (a zip cannot delete files).
* Your GitHub build log shows errors (`net.minecraft.item`, `net.minecraft.hand.Hand`, `Steps.log`, `Containers.select`, `fy` in MenuScreen, `AutoTotem.screenOpen`) that are NOT in the sources jar you attached: your repo's AutoTotem / MenuScreen / Containers / Steps are a different, broken copy.
  Replace the whole files with the ones here and those errors disappear (none of those symbols are used in this source set).
* I could NOT run Gradle: this environment has no Minecraft/Fabric jars and no network. See "Build and test results".

## 1. Changes
* Bow Boost removed completely (class, combo, config fields + migrations, menu tab/toggle, key, lang entry, Steps helpers, runner hook).
* Lunge Swap: held key. Wind charge (or food, per the existing option) is selected, spear swap + click + swap back in one tick as before, then the wind charge STAYS selected while the key is held. Ends on key release, `Lunge max hold` ticks after the attack (default 100, menu Timing tab), a screen opening, or you picking another slot yourself (then no slot is forced). The runner then restores the item you started with. A quick tap = old single attack.
* Riptide Mace (new key `riptide_mace`, default K): select trident (Riptide preferred) -> same tick: mace, hit, back to trident -> runner restores your starting item. Nothing else.
* Keybinds tab: all 13 keybinds, click + press to rebind (Del = unbind, mouse side buttons work), red `!` + header lines for shared keys (also against vanilla / other mods' keys), Reset per key, Reset ALL.
* Presets tab: built-in Default, Bottom Row, Numpad, Clean Slate; save current keys as named preset, load, rename, delete (asks twice), reset to Default. Saved in `config/pvpmacro_presets.json`; keys themselves stay in options.txt (written immediately).
* Runner: new `Step.HOLD` (re-run without the 200-tick REPEAT cap), cancel/restore fixes (below).

## 2. Files
Created: KeyBinds.java, KeybindPanel.java, PresetStore.java, (verification/PresetStoreTest.java)
Modified: Combos, Config, MacroRunner, MenuScreen, PvpMacroMod, Step, Steps, Ui, fabric.mod.json (1.2.0), en_us.json
Removed: BowBoost.java
Untouched: AutoTotem, Restock, Containers, SlotSync, Reflect, PvpLog, Diagnostics, AttributeSwapCompat, WindChargeFlight, mixins.

## 3. Bugs fixed
1. Pressing Cancel while no macro ran jumped the hotbar to the slot of the last macro (cancel() always called finish()).
2. A config file that failed to parse was silently overwritten with defaults; now kept as `pvpmacro.json.bad`.
3. Config / presets are written to a temp file and moved into place (no half-written file on a crash).
4. "Bow after release" setting did nothing (unused since 1.0.3): removed.
5. The end-of-macro slot restore sent a packet even when already on that slot: skipped now.
6. "macro is switched off" message showed the internal id; now the label.
7. Hard-coded config version in reset replaced by a constant.
Noted, not changed: WindChargeFlight.java is dead code (nothing references it).

## 4. Build and test results
* Gradle build: NOT run (no Minecraft deps / network here).
* PresetStore: 27 offline checks pass (save/overwrite/rename/delete/active tracking, built-in name protection, name cleaning, 30-preset cap, persistence across reload, corrupt + hand-edited files).
* Whole project through javac without Minecraft jars: no syntax errors, no unresolved members of this mod's own classes.
* KeyBinds/KeybindPanel/MenuScreen/Ui/Config/PresetStore type-checked against minimal stubs: clean.
* NOT tested in game: Lunge hold timing, Riptide Mace, rebinding, preset loading.

## 5. Known limitations
* KeyMapping.setKey / saveString / getTranslatedKeyMessage / resetMapping, InputConstants.getKey(String), Options.save() and EditBox are called by reflection (the mod's existing convention); names unconfirmed for 26.2. If one is missing the menu shows an error and the log says which.
* Items.TRIDENT and Enchantments.RIPTIDE are direct references; if 26.2 renamed them the build will point at them.
* Menu rebinding cannot capture Esc, Tab, Enter, Space (the menu uses them itself); use Options > Controls for those. Numpad preset needs Num Lock on.
* While the Lunge key is held the macro is "running": other macro keys queue, Auto Totem / Restock pause, Attribute Swap mod stays paused.
* "Attack finished" for Lunge is defined as key released or the max-hold cap.
* Riptide Mace did not exist in the sources you attached, so it was added new.
