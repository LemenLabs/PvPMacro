# PvPMacro – updated source files (29 Nov 2026)

Replace these files in your existing repository.

## Root cause of the log spam / broken AutoTotem + Restock

Minecraft **26.2** renamed the inventory click API:

- Old: `ClickType` + method `(int, int, int, ClickType, Player)`
- New: `ContainerInput` + `handleContainerInput(int, int, int, ContainerInput, Player)`

The previous reflection never found a method, so every click returned false.
That is exactly what the log showed:

```
NO container click method (int,int,int,ClickType,Player) found on MultiPlayerGameMode
diag: ... handleContainerInput(int,int,int,ContainerInput,Player)
auto totem: all move methods failed for main-inventory totem at slot 18
```

## Files changed

### 1. `fabric.mod.json`
- `"fabricloader": ">=0.19.3"` (was 0.20.1)

### 2. `Containers.java`  ← critical fix
- Looks for `handleContainerInput(..., ContainerInput, ...)` (and still accepts old ClickType if present)
- Passes the real `player.containerMenu.containerId` instead of hard-coding 0
- Same public API used by AutoTotem and Restock

### 3. `AutoTotem.java`
- Uses the fixed Containers
- Main-inventory path: SWAP → PICKUP sequence → hotbar packet fallback
- After a permanent failure, backs off 60 ticks so the log is not flooded

## How to apply
1. Copy the three files into the matching paths of your GitHub repo.
2. Commit & push → GitHub Actions builds the JAR.
3. Install the new JAR.

## After this build, test
1. Put a totem in main inventory (slot 9–35), enable Auto Totem → should equip to offhand.
2. Put a stack of wind charges / arrows below half max → Restock should top it up.
3. Open the mod menu (Right Shift) – if it still crashes, send the full crash report.
