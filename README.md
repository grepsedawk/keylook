# Keylook

Keylook is an accessibility mod for Minecraft that lets you play without a mouse: aim, mine, place blocks and use items from the keyboard, and snap your view to exact directions with one key press.

It's a small client-side Fabric mod for Minecraft 26.1 through 26.4. It doesn't change anything on the server, so it works in singleplayer and on any multiplayer server.

![Keylook demo, with a keyboard in the corner lighting up each key as it is pressed. Holding L turns the camera right and H turns it back. Holding C with L turns slowly. Ctrl+L snaps to the next compass direction twice. Ctrl+K snaps the view straight up at the sun and Ctrl+J snaps it back level. Holding U breaks a dirt block, then Ctrl+H turns to a door and I opens it.](docs/demo.gif)

## Who it helps

Keylook is for players who can't use a mouse comfortably, or can't use one for long:

- Motor disabilities or limited hand mobility
- RSI, wrist or hand pain that gets worse with mouse use
- Tremor, where small mouse movements are hard to control
- One-handed play
- Anyone whose mouse use is limited for a while (an injury, a cast, a bad day)

It's also handy on a laptop trackpad, and for precision in general: facing exactly north, or looking straight down to bridge, is one key press instead of a careful flick. Plenty of people just like keeping their hands on the keys too.

Inventory, chests and menus still need the mouse (or vanilla keyboard navigation with Tab and the arrow keys). Keylook covers looking around, attacking/mining and using items.

## Controls

| Key | Hold or press | What it does |
|---|---|---|
| H / L | Hold | Turn left / right (193° per second) |
| J / K | Hold | Look down / up (151° per second), stops at straight up and straight down |
| C | Hold with H/J/K/L | Precise turning, 40° per second on both axes |
| Left Ctrl + H / L | Press | Snap to the next compass direction. Facing 100°, Ctrl+L takes you to 180° (the nearest direction is 90°, then one more step) |
| Left Ctrl + J / K | Press | Snap between straight down, level and straight up. Ctrl+K from level looks straight up, Ctrl+J from 30° down looks straight down |
| U | Hold or tap | Attack / mine, same as left click |
| I | Hold or tap | Use item / place block, same as right click |

A few details:

- Opposite keys cancel out (H and L together does nothing).
- Snaps fire once per press. Holding the key doesn't repeat them, and they ignore C.
- Either Ctrl key snaps, and so does Caps Lock if you've remapped it to Control (on a Mac, **System Settings** > **Keyboard** > **Modifier Keys**). The same goes for Shift, Alt or Cmd if you move **Snap modifier** to one of them.
- If you press Ctrl _after_ you're already holding H or L, turning just pauses until you let go of Ctrl. Same for J and K.
- U and I combine with the mouse. Holding U and left click together counts as one held attack, and it keeps going until you release both.
- Keys pressed while holding Alt or Cmd/Super are ignored, so shortcuts from other mods don't turn your view. Ctrl is ignored too, unless it's your snap key (whatever key you bind **Snap modifier** to always works for snapping).
- Everything stops while chat, your inventory, the pause menu or any other screen is open, and when the game window loses focus. You need to press a key again after closing a screen.

## Install (Prism Launcher)

1. Create a new instance for Minecraft 26.1, 26.1.1, 26.1.2, 26.2, 26.3 or 26.4 and pick **Fabric** as the mod loader.
2. Right click the instance, **Edit** > **Mods** > **Download mods**, and add **Fabric API** and **Fabric Language Kotlin**. (Or download them from Modrinth and drop the jars in the `mods` folder.)
3. Download the Keylook jar from [Modrinth](https://modrinth.com/mod/keylook) or the [GitHub releases](https://github.com/grepsedawk/keylook/releases) and put it in the same `mods` folder.
4. Launch the game and fix the L conflict below.

### Fix the L conflict

Vanilla Minecraft opens the Advancements screen on L. Keylook doesn't steal keys from other bindings, so out of the box pressing L turns you right **and** opens Advancements (which then stops the turn).

Go to **Options** > **Controls** > **Key Binds**, find **Advancements** and move it to another key (or click it and press Escape to unbind it). Minecraft shows conflicting keys in red, which makes them easy to spot.

## Rebinding

All 8 keys live in their own **Keylook** section under **Options** > **Controls** > **Key Binds**. They're normal key bindings, so you can move any of them to another key or a mouse button, and your choices are saved with the rest of your controls.

## Vim and HJKL

If you know vim, HJKL works the way you'd expect: H and L turn left and right, J and K look down and up. Not a vim person? Rebind the 4 look keys to the arrow keys (see Rebinding above) and Ctrl+arrow snaps work the same way.

On a Mac, Ctrl+Left and Ctrl+Right switch desktops (Mission Control) by default, so a Ctrl+arrow snap would change Spaces instead. Turn those shortcuts off in **System Settings** > **Keyboard** > **Keyboard Shortcuts** > **Mission Control**, or move **Snap modifier** to another key.

## FAQ

**Can I change the turning speeds?**
Not yet. The speeds are fixed in this first version (they match the JsMacros scripts Keylook grew out of). A settings screen for speeds might come later; open an issue if you need it.

**Ctrl also makes me sprint.**
Left Ctrl is sprint in vanilla too, so Keylook shares it. With the default Sprint: Hold it only sprints while you're walking forward, so snapping while standing still does nothing extra. With Sprint: Toggle, every Ctrl press flips sprint on or off, snaps included. If that bothers you, move **Snap modifier** to another key.

**I used the old JsMacros look/attack/use scripts.**
Disable those macros (or remove JsMacros) before using Keylook, otherwise both will turn you at once and you'll spin twice as fast.

**Does the mouse still work?**
Yes. Mouse look, left click and right click work exactly as before, and you can mix them with Keylook keys whenever you like.

**Is it allowed on servers?**
Keylook only reads your keyboard and turns your camera, the same thing your mouse does. It sends no extra packets and has no automation. That said, every server has its own rules, so check them if you're unsure.

**Where's the auto-attack toggle / attack repeat from the old scripts?**
Left out of this version on purpose. Keylook sticks to inputs that you're actively holding.

## Building from source

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

MIT, see [LICENSE](LICENSE).
