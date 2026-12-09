# Contributing

Issues and pull requests are welcome! Bug reports are most useful with your Minecraft version, the Keylook version and a list of your other mods.

## Setup

You need Java 25 (Temurin works well). The Gradle wrapper downloads everything else.

```sh
./gradlew build              # compile and run the unit tests
./gradlew runClient          # launch a dev client with Keylook loaded
./gradlew runClientGameTest  # open a world, press the keys for real, then quit
```

`runClientGameTest` opens a game window for about a minute and closes it by itself. It lives in `src/gametest` and drives H/L, both snaps, Ctrl+L, U and the inventory screen through Minecraft's own keyboard handler.

The built jar ends up in `build/libs/`.

Regenerate `docs/demo.gif` with `./gradlew runDemoFrames demoGif` (opens a game window for about a minute; needs ffmpeg on your PATH).

## Layout

- `Controls.kt` holds all the behavior (rates, snaps, clicks, timing) with no Minecraft imports, so it's covered by plain unit tests in `ControlsTest.kt`. Most changes belong here, with a test.
- `Keylook.kt` connects that core to Minecraft: key bindings, focus checks and turning the player.
- `mixin/` has 3 small hooks: key and mouse button edges, the per-frame look update, and the attack/use reads in `Minecraft.handleKeybinds`. They never cancel vanilla code.

The jar is compiled against 26.1.2 and runs on 26.1 through 26.4. 26.3 swapped GLFW for SDL, so key codes and modifier bits differ between versions: look keys up by name (`InputConstants.getKey("key.keyboard.h")`) and never hardcode a key or modifier number. If you touch a mixin or a Minecraft call, build and run the game test against the oldest and newest version too:

```sh
./gradlew runClientGameTest -Pminecraft_version=26.1 -Pfabric_api_version=0.145.1+26.1
./gradlew runClientGameTest -Pminecraft_version=26.4 -Pfabric_api_version=0.169.2+26.4
```

## Manual checklist

Unit tests can't press real keys, so before a release run through this in `./gradlew runClient` (a creative singleplayer world is easiest):

- [ ] Hold L, then H: smooth turn both ways; both together cancel
- [ ] Hold J and K: look down and up, stops at straight down and straight up
- [ ] Hold C while turning: noticeably slower on both axes
- [ ] Shift+L at about 100°: lands on exactly 180° (F3 shows facing). Holding L after the snap doesn't keep turning
- [ ] Hold L, then press Shift: turning pauses, no snap; release Shift and it resumes
- [ ] Shift+K from level: straight up. Shift+J from 30° down: straight down. Shift+K while straight up: nothing
- [ ] Shift+L and Shift+J at the same time: both snaps happen
- [ ] Tap U on a block: one hit. Hold U: keeps mining. Hold U, press and release left click, release U: mining continues until both are released
- [ ] Tap I on a door: opens once. Hold I with a block: places like holding right click
- [ ] Hold L, open chat (T) or inventory (E), close it: you are not still turning and nothing fires on its own
- [ ] Alt-tab away while holding L, come back: no jump
- [ ] Mouse look still works alongside Keylook keys
- [ ] Rebind a Keylook key, restart the game: the new key is kept
- [ ] Low FPS (set max framerate to 30) and high FPS: same turning speed
