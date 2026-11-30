# Input Cadence

Input Cadence is a client-side Fabric mod for Minecraft. When multiple attack clicks arrive in the same client tick, it spaces their attempts across ticks. Each click gets one attempt. A separate hotbar option ignores presses for the slot you already have selected.

Open **Mods → Input Cadence → Configure** in Mod Menu to adjust attack spacing (1–3 ticks), hotbar swaps, spear handling, and menu appearance.

## Build

Use JDK 25 and the Gradle wrapper. Choose one of the supported Minecraft versions: `1.21.11`, `26.1`, `26.1.1`, `26.1.2`, `26.2`, or `26.3`.

```powershell
.\gradlew.bat build "-Pmc=1.21.11"
```

On macOS or Linux, use `./gradlew` in place of `.\gradlew.bat`. The installable JAR is written to `build/<minecraft-version>/libs/`.

To run the in-game input and settings checks on Minecraft 1.21.11:

```powershell
.\gradlew.bat prodClient "-Pmc=1.21.11" -PgameCheck
```
