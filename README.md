# Input Cadence

Input Cadence is a client-side Fabric mod for Minecraft combat. When you click and switch weapons in quick succession, the result can depend on where the client is in its tick loop. The same two clicks, made just milliseconds apart, can land on opposite sides of a tick boundary on one attempt and inside the same tick on the next.

## Why the tick boundary matters

A **stun slam** is a combat technique where you disable an opponent’s shield with an axe, switch to a mace, and land a smash before the opportunity passes. Once the axe has used the current tick’s attack opportunity, the mace needs a fresh tick. If both clicks land in the same tick, you can get the shield disable and lose the follow-up.

At the normal 20 ticks per second, each tick lasts about 50 ms. Picture a **perfect one-tick stun slam**: you initiate the shield disable in the **50th millisecond of one tick** and the mace attack in the **first millisecond of the next**. The inputs are almost back-to-back, yet each attack has its own tick. Click just as quickly a little earlier in the loop and both inputs can fall before the boundary.

With **Queue attacks** enabled and **Attack spacing** set to **1 tick**, you can press **axe attack → mace hotkey → attack** in order. If both clicks reach the same input pass, the client handles the axe click first. **Early hotbar swap** lets it select the mace you requested as that pass finishes. The queue presents your second click on the next client tick. The scheduler uses those tick boundaries directly, so you don’t have to aim for a particular millisecond. The same ordering works with other weapons and hotbar slots.

A **same-slot lockout** can also cost you the swap itself. Suppose you’re holding the axe and accidentally press its hotkey just before pressing the mace hotkey. A redundant selection can leave you on the axe until the tick ends. **Ignore slot reselect** skips that first selection, leaving the mace as the next real slot change.

Each queued click gets one chance through Minecraft’s normal client input handling. The mace uses your crosshair when its attack is evaluated, so a fast-moving target can still get away. If you click twice with the axe before pressing the mace hotkey, both clicks belong to the axe. A click blocked by a miss cooldown, item use, or a weapon’s minimum charge expires on that tick.

## Timing settings

For a **Breach swap**, start with a sword selected and press the Breach mace hotkey as you attack. When that single click and hotkey arrive in the same client input pass with an empty queue, Minecraft selects the mace before it evaluates the attack in either input order. Two-click combos still follow their input order, so an axe hit can disable a shield before the mace swing.

All four toggles below are on by default. **Attack spacing** starts at **1 tick**.

| Setting | What it changes and why |
| --- | --- |
| **Queue attacks** | Processes up to one queued attack per client tick and keeps the slot changes between clicks in order. Turn it off to use Minecraft’s usual attack timing. You can still use **Ignore slot reselect** independently. |
| **Attack spacing** | Sets the minimum gap between queued attacks to **1, 2, or 3 client ticks**. One tick gives a fast-moving target the least time to leave your crosshair. Two or three ticks give you a wider interval if you prefer a slower rhythm. Drag the slider, use its arrow keys, or type the number beside it. |
| **Early hotbar swap** | Applies an eligible slot change at the end of the current input pass, once Minecraft has handled the attack. This is what lets you see the mace in your hand before the next click is due. Turn it off if you prefer the swap to wait for the next input pass. |
| **Ignore slot reselect** | Ignores the hotkey for the slot you already hold, so an accidental reselect cannot delay your intended swap. This also works with attack queuing turned off. |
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

For a performance comparison on 1.21.11, add `-PperfCheck --rerun` to the in-game check command. The `CADENCE-AUDIT` lines report client-thread CPU time, elapsed time, and bytes allocated per operation after warmup. Menu samples cover preparing a frame on the client thread. The queue samples exercise a two-click swap and a burst of 32 charge-gated slot presses. Use the same JDK and GUI scale for both runs.
