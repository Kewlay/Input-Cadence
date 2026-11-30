# Input Cadence

Input Cadence is a client-side Fabric mod for players who switch hotbar slots between attacks. Your hands can make three distinct inputs in quick succession: click with the axe, select the mace, click again. Minecraft can read all three in one client tick. That tick boundary can make the same movement feel different from one attempt to the next.

Input Cadence keeps track of the clicks and slot keys you actually press and gives successive attacks their own client ticks. An axe-to-mace stun slam was the starting point, but the queue works with any hotbar slots and uses your existing keybinds. You supply every swap and every attack.

## What happens during a swap?

Suppose you have an axe selected and **attack → press the mace hotkey → attack** all arrive together. With the default settings and both attacks eligible:

| Client tick | What happens |
| --- | --- |
| First tick | Minecraft handles the first click with the axe. Once that input pass finishes, the mod selects the mace you requested. |
| Next tick | Minecraft handles the second click with the mace, using whatever is under your crosshair at that moment. |

The scheduling happens when the **client reads its keybinds**. The mod does not buffer outgoing packets or remember a target for later. If you move past someone before the mace click is processed, the swing can miss. If you double-click the axe before pressing the mace key, both clicks belong to the axe. Each queued click gets one chance. A click blocked by a miss cooldown, item use, or a weapon’s minimum charge expires on that tick.

## Timing settings

All four toggles below are on by default. **Attack spacing** starts at **1 tick**.

| Setting | What it changes and why |
| --- | --- |
| **Queue attacks** | Processes up to one queued attack per client tick and keeps the slot changes between clicks in order. Turn it off to use Minecraft’s usual attack timing. You can still use **Ignore slot reselect** independently. |
| **Attack spacing** | Sets the minimum gap between queued attacks to **1, 2, or 3 client ticks**. One tick gives a fast-moving target the least time to leave your crosshair. Two or three ticks give you a wider interval if you prefer a slower rhythm. Drag the slider, use its arrow keys, or type the number beside it. |
| **Early hotbar swap** | Applies an eligible slot change at the end of the current input pass, once Minecraft has handled the attack. This is what lets you see the mace in your hand before the next click is due. Turn it off if you prefer the swap to wait for the next input pass. |
| **Ignore slot reselect** | Skips a hotbar press for the slot already in your hand. Accidentally pressing your axe key twice therefore avoids a redundant selection just before you attack. |
| **Improved Spear Handling** | With queuing enabled, a single attack click and a swap to a spear in the same input pass select the spear before Minecraft evaluates the click, even if you clicked first. This makes a lunge swap from a faster weapon more consistent. The spear still needs enough charge to attack. Turn this off to give Minecraft direct control of spear clicks and swaps. |

While queuing, holding one slot key and tapping another leaves the newly tapped slot selected. Release and press the first key again to select it deliberately. This prevents a held key’s automatic repeats from pulling you back mid-combo. Opening a menu, losing window focus, dying, entering spectator mode, or changing worlds clears pending inputs so an old click cannot fire when you return.

## Make it yours

Open **Mods → Input Cadence → Configure** in Mod Menu.

- **General.** Use **Mod enabled** as the master switch. **Singleplayer** and **Multiplayer** have separate toggles, both on by default, so you can practice locally and choose whether to use the same timing on servers.
- **Appearance.** The default menu has an opaque black background and an olive accent (`#51682F`). For either color, enter a hex value or use the color wheel and brightness slider. **Opacity** controls only the background, from fully transparent at 0% to solid at 100%, so you can see more of the world without changing your colors.
- **Finding a setting.** Search within the current tab, collapse a group, or hover over a setting to read its explanation. A filled square means on. An empty square means off.
- **Trying changes.** The arrow beside a setting restores its default. **Reset** restores all defaults, and **Undo** steps back through edits while the menu is open. **Apply** saves and lets you keep editing. **Done** saves and closes the menu.

## Install

Choose the JAR for your exact Minecraft version and place it in your client’s `mods` folder. Input Cadence supports Fabric Loader **0.19.5 or later**, with builds for **1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, and 26.3**. Install Mod Menu for your version to use the configuration screen. Players upgrading from *Attack Lockout Fixer* can replace the old JAR and keep their settings in `config/attack-lockout-fixer.properties`.

## Build and test

Use JDK 25 and the included Gradle wrapper. Set `-Pmc` to the version you want to build.

```powershell
.\gradlew.bat build "-Pmc=1.21.11"
```

The installable JAR is written to `build/<minecraft-version>/libs/`. To run the in-game checks for attack order, hotbar changes, spear swaps, and the settings menu on Minecraft 1.21.11, run:

```powershell
.\gradlew.bat prodClient "-Pmc=1.21.11" -PgameCheck
```

On macOS or Linux, use `./gradlew` in place of `.\gradlew.bat`.
