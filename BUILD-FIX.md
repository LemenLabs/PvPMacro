# Build fix for Minecraft 26.2

Minecraft 26.1 and newer use Fabric Loom's non-remapping plugin (`net.fabricmc.fabric-loom`).
For this Loom mode, mod dependencies use Gradle's standard `implementation` configuration,
not the older remapping configuration `modImplementation`.

The Fabric Loader and Fabric API dependency declarations in `build.gradle` have therefore
been changed to `implementation`. No Java source files were changed for this build fix.

Build with Java 25 and Gradle using `./gradlew build`.
