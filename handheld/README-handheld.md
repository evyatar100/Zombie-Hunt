# Zombie Hunt on Anbernic RG353VS (ROCKNIX, 640x480)

Handheld build of the Java/Swing game Zombie Hunt. It is the same game and the same
gameplay; the handheld behaviour is only enabled by the system property
`-Dzh.handheld=true`. Without that flag the jar behaves exactly like the desktop build
(950x650 window, keyboard + mouse).

## Files

| Path | Purpose |
| --- | --- |
| `zombie-hunt.jar` | The game. Main class `Demo3D`. Sounds, fonts and images are bundled inside (`/assets/...`), Java 17 bytecode (major 61), pure Java. |
| `files/` | Copy of the resources (`sounds/`, `fonts/`, `images/`) in the original relative layout. Not required at runtime because they are inside the jar; kept for convenience. |
| `zombiehunt.gptk` | gptokeyb mapping (gamepad -> keyboard). |
| `screenshots/` | Screenshots taken under Xvfb at 640x480. |

High score is saved to `$XDG_DATA_HOME/zombie-hunt/scores.dat`, or
`~/.local/share/zombie-hunt/scores.dat` if `XDG_DATA_HOME` is not set. Point `HOME`
(or `XDG_DATA_HOME`) at a writable folder in the port directory if needed.

## Launch

```sh
cd /path/to/zombie-hunt
$GPTOKEYB "java" -c "$PWD/zombiehunt.gptk" &
java -Dzh.handheld=true -jar zombie-hunt.jar
```

Notes:
- Use the PortMaster zulu JRE 17 (aarch64). No native libraries are needed; the only
  native code in the project is an optional macOS mouse helper that is never loaded on Linux
  and is not in the jar.
- The window is undecorated and fullscreen on the default screen. If the device's Java
  fullscreen mode misbehaves, add `-Dzh.handheld.windowed=true` to open an undecorated
  640x480 window at (0,0) instead.
- If gptokeyb is launched with `-k "java"`, Start+Select also terminates the process
  (a hard kill, not a clean exit). Select+Y is the clean quit.

## Display

The game is still drawn at its original logical size of 950x650 into an offscreen image
and then scaled to the screen with the aspect ratio preserved. On 640x480 the scale is
640/950 = 0.6737, giving a 640x438 image with 21-pixel black bars above and below.
Game logic and coordinates are unchanged. Mouse events (if a mouse is used) are mapped
back through the same scale; in handheld mode mouse-look and cursor recentering are
disabled because looking is done with keys.

## Keys the game uses

Original controls (still work in handheld mode):

| Key | Where | Action |
| --- | --- | --- |
| W / S | game | move forward / backward |
| A / D | game | strafe left / right |
| R | game | reload |
| M | game | show the map (only after the "show map" cheat) |
| Esc | game | pause |
| Esc | pause menu | resume |
| Enter | menu | new game |
| F2 | menu | cheat code dialog (keyboard text entry; not needed to play) |
| Mouse move | game | look |
| Left / middle mouse | game | shoot |
| Right mouse | game | punch |
| Mouse click | menu | New Game / Exit / Resume buttons, sensitivity slider |

There is no name entry for high scores (only a numeric high score), so no text-entry
fallback is needed.

Added for handheld mode (only with `-Dzh.handheld=true`):

| Key | Where | Action |
| --- | --- | --- |
| Left / Right | menu | move the highlight between New Game, Resume (when available) and Exit |
| Enter or Space | menu | activate the highlighted button |
| Up / Down | menu | sensitivity +10 / -10 (replaces the mouse slider) |
| Esc | pause menu | resume (original behaviour) |
| Arrow keys | game | look left / right / up / down (hold) |
| Space | game | shoot (hold for repeated fire) |
| Shift | game | punch |
| Q | anywhere | quit the game cleanly (System.exit) |

When the pause menu opens, the highlight starts on Resume.

## Gamepad mapping (zombiehunt.gptk)

| Button | Key sent | Menu | Game |
| --- | --- | --- | --- |
| D-pad | arrows | Left/Right choose button, Up/Down sensitivity | look |
| Left stick | W A S D | - | move / strafe |
| Right stick | arrows | Left/Right choose, Up/Down sensitivity | look |
| A | Enter | activate highlighted button | - |
| B | Space | activate highlighted button | shoot |
| X | Shift | - | punch |
| Y | R | - | reload |
| R2 | Space | activate highlighted button | shoot |
| L2 | Shift | - | punch |
| R1 | R | - | reload |
| L1 | M | - | map (if enabled by cheat) |
| Start | Enter | activate highlighted button | - |
| Select | Esc | resume (from pause) | pause |
| Select + Y | Q | quit | quit |

## Verification done (Xvfb, 640x480, `java -Dzh.handheld=true`)

- Window is 640x480; the game image spans the full width, rows 21..458, black bars above and below.
- Menu: Right moves highlight New Game -> Exit, Right again skips disabled Resume back to New Game; Up raises sensitivity 100% -> 120%.
- Enter starts a new game; holding Right turns the view; W walks forward; Space fires (ammo 8/12 -> 8/11).
- Esc pauses (highlight on Resume), Esc resumes; Left turns the other way.
- Pause -> Right (Exit) -> Space exits the JVM. Q exits the JVM.
- Mouse click on the scaled Resume button resumes, confirming mouse coordinates are mapped back through the scale.
- Desktop mode (no flag): arrows on the menu change nothing, Enter starts the game, 950x650 window as before.
- `unzip -l` shows no .so/.dll/.dylib or other native files.

Not verified: the real RG353VS hardware, the aarch64 zulu JRE, and gptokeyb itself
(the mapping uses documented gptokeyb names but was not run through gptokeyb).
Sound output was not checked (no audio device in the test environment).
