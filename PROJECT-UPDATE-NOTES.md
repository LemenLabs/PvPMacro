# PvPMacro 1.3.1 update notes

- Prepared as a GitHub repository (Gradle project layout, source sets, resources, metadata, license, README, and ignore rules).
- Retains the 1.3.0 manual Elytra Mace sequence: equip chestplate, perform the mace hit, then re-equip the elytra.
- Restock scans all 36 player inventory slots and can draw from any other inventory slot.
- Retains user-created presets and restores the supplied Bottom Row, Numpad, and Clean Slate built-in presets.
- Java target is 25, matching class-file version 69 in the supplied compiled mod.

The supplied Gradle wrapper archive lacked `gradle-wrapper.jar`, so no incomplete wrapper launcher is included.

Build validation: not run. The available environment has Java 21, while this project requires Java 25.
