# PvPMacro – updated source files (29 Nov 2026)

Replace these three files in your existing repository. Everything else stays the same.

## Files changed

### 1. `src/main/resources/fabric.mod.json`  (or root `fabric.mod.json`)
- Changed `"fabricloader": ">=0.20.1"` → `"fabricloader": ">=0.19.3"`
- Reason: Minecraft 26.2 officially shipped with Loader 0.19.3; 0.19.5 is what you have installed.
  0.20.1 is a later release that Modrinth does not offer for this instance.
  The mod does not use any Loader APIs that require 0.20+.

### 2. `src/main/java/com/pvpmacro/AutoTotem.java`
- Main-inventory totems now work.
- Order of attempts:
  1. `ClickType.SWAP` + button 40 (one click, preferred)
  2. Three-click `PICKUP` sequence (works for **both** hotbar **and** main inventory)
  3. Hotbar-only swap-hands packet (last resort)
- Offhand already containing a totem, empty inventory, and the delay setting are unchanged.

### 3. `src/main/java/com/pvpmacro/Containers.java`
- Same public API, slightly clearer logging when the reflection lookup fails.
- Used by both AutoTotem and Restock.

## What was NOT changed
- Keybind registration / menu editing / presets (structure is already correct)
- Restock logic (already matched the “below half of real max stack” requirement)
- Manual Elytra Mace (already present and registered)
- All other macros, config fields, mixins, assets

## How to use
1. Copy the three files into the matching paths of your GitHub repo.
2. Commit & push.
3. Let GitHub Actions build the JAR.
4. Install the new JAR in the Fabulously Optimized 26.2 instance.

## Still needs in-game verification
- Auto Totem with a totem only in the main inventory (9-35)
- Restock when a stack drops below half
- Keybind rebinding inside the mod menu and preset switching
- That the game no longer complains about Loader version
