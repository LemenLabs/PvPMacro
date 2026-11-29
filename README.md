# PvPMacro

Client-side Fabric mod for Minecraft 26.2.

## Included

- Macro keybinds registered with Minecraft (also available in **Options → Controls**)
- In-game keybind editor and built-in/user presets
- Auto Totem support for the hotbar and main inventory
- Restock for stackable items across the player inventory and optional offhand
- Manual Elytra Mace mode, which swaps to a chestplate for the hit and re-equips the elytra
- Existing PvP macros and mixins retained from the supplied project sources

## Requirements

- JDK 25
- Gradle 9.8.2 or compatible Gradle 9.x
- Fabric Loom 1.19.6
- Minecraft 26.2 / Fabric Loader 0.20.1 / Fabric API 0.161.0+26.2

## Build

From the repository root (with Gradle installed):

```bash
gradle build
```

The remapped mod JAR is produced in `build/libs/`. The supplied wrapper archive did not include `gradle-wrapper.jar`, so this repository intentionally does not include a broken `./gradlew` launcher.

## Notes

This repository was reconstructed from the PvPMacro source and compiled JARs supplied in the conversation, plus the previously supplied project/build configuration. The 1.3.1 source changes include manual Elytra Mace handling and inventory-wide restock. A fresh build and in-game verification still need to be run with JDK 25 and the target Minecraft/Fabric dependencies; this environment only has JDK 21, so no successful build is claimed.
