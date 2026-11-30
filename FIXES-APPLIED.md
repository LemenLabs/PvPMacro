PvPMacro source update

Changes made in src/main/java (the source set used by the Gradle project):

1. Manual Elytra Mace
   - Equips the hotbar chestplate to replace the equipped Elytra.
   - Waits for the armour swap to be processed.
   - Selects the mace and attacks.
   - Waits, re-equips the Elytra, waits again, then sends START_FALL_FLYING.
   - The chestplate matcher explicitly excludes Elytra.

2. Keybind editing
   - Replaced the custom GLFW-polling key capture list with a button that opens Minecraft's native Keybinds screen.
   - The native screen provides the normal Minecraft click-to-rebind and conflict UI.
   - A fallback opens vanilla Options if the direct Controls screen class cannot be located.

3. Presets
   - KeyMapping read/write calls now use compatibility reflection that can also access non-public mapped methods.
   - Every preset key change is verified against the resulting key name.
   - The mapping lookup table and options file are committed after applying a preset.
   - A preset is only marked active if all keys were applied successfully.

Build verification:
- The project targets Java 25 / Minecraft 26.2.
- This environment only has Java 21 and could not download the Gradle 9.8.2 distribution because network DNS is unavailable.
- Therefore the source changes are packaged, but a Gradle build could not be completed here. Build with JDK 25 and the included Gradle wrapper.
