# PvPMacro updates (29 Nov 2026)

## What the menu screenshots show

**General tab**
- Pause Attribute Swap / Log every step / Progress line — debug and behaviour toggles for the macro runner.

**Presets tab**
- Shows which preset is active, built-in layouts (Default, Bottom Row, Numpad, Clean Slate), and “Save current keys as new preset”.
- This build improves it: select a preset to **preview** its bindings, then press **Apply** to load them for real (actual KeyMappings + options.txt).

## Fixes in this package

1. **Containers.java** — 26.2 API: uses `handleContainerInput` + `ContainerInput` (was looking for removed ClickType method).
2. **AutoTotem.java** — main-inventory support via SWAP → PICKUP sequence; backoff to stop log spam.
3. **fabric.mod.json** — Loader `>=0.19.3`.
4. **Restock** — threshold is now **item count** (1–64, step 1), not percent. Label: “Restock below (items)”.
5. **Manual Elytra Mace (chestplate mode)** — sequence is now:
   equip chestplate (unequips elytra) → mace hit → re-equip elytra.
   Toggle on **Timing** tab: `Elytra mace mode: packet | chestplate`.
6. **Presets tab** — preview of keybinds, explicit Apply, rename/delete for custom presets.

## Files to replace in your repo

```
fabric.mod.json
com/pvpmacro/Containers.java
com/pvpmacro/AutoTotem.java
com/pvpmacro/Config.java
com/pvpmacro/Restock.java
com/pvpmacro/MenuScreen.java
com/pvpmacro/Combos.java
com/pvpmacro/KeybindPanel.java
```

## After install

1. Inventory → Restock below (items): set e.g. 32 (restock when stack has fewer than 32).
2. Timing → Elytra mace mode: **chestplate** for the manual unequip/hit/re-equip sequence.
3. Presets → click a preset to preview, then **Apply**.
4. Auto totem with a totem only in main inventory.

## Riptide Mace (this revision)
- No longer requires a trident in the hotbar.
- Remembers the currently selected slot → swaps to mace → hits → swaps back.
- Only needs a mace in the hotbar.
