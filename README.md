# Bomba Client

A client-side Fabric mod for **Minecraft 1.21.11**. It automates the stun slam (an axe hit that drops a shield, then a mace smash while falling), a quick mace smash, and a spear lunge swap, all from an in-game menu.

> **Not run in the real game yet.** It was written and tested without Minecraft installed. The mod's own logic was run against fake game objects (stun slam timing, spear clicks, lunge swap, the whole menu and the config file), but the first build against the real game is yours. See [If the build fails](#if-the-build-fails).

## Quick start

1. **Build the jar.** This folder is source code, so you need to turn it into a `.jar` first. The steps are [below](#getting-the-jar) and need nothing installed, just a free GitHub account.
2. Install [Fabric Loader](https://fabricmc.net/use/installer/) for **1.21.11** and download [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.11.
3. Put the Fabric API jar and `bomba-client-1.0.0.jar` in your `.minecraft/mods` folder.
4. Start the game and press **Right Shift**.

## Keys

All three can be rebound under **Options > Controls > Key Binds > Bomba Client**, or from inside the menu.

| Key | Default | Does |
|---|---|---|
| Open menu | Right Shift | Opens the Bomba Client menu |
| Toggle Auto Mace | G | Turns Auto Mace on or off |
| Auto Lunge Swap | V | Runs the lunge swap |

## The menu

Pages in the sidebar: **Auto Mace**, **Lunge Swap**, **Visuals**, **Misc**, **Configs**, **Settings**. The search box in the sidebar searches every option on every page. Esc, the menu key (when you are not typing) or a click outside the panel closes it. Settings are saved when it closes.

### Auto Mace

When you attack while falling further than the minimum, the macro takes over your click.

- **Enabled**, and the toggle key
- **Minimum fall** (blocks, default 4): it only fires when you have fallen further than this
- **Targets**: Players, or All living
- **Swap back**: return to the item you were holding afterwards
- **Stun Slams** button: opens the stun slam page, where most of the config is

### Stun Slams (button inside Auto Mace)

- **Stun slam**: on or off
- **Speed, 1 to 5 ticks**: how long after the axe hit the mace hit lands. 1 is the very next tick, 20 ticks is one second.
- **Accuracy, 1 to 100%**: the chance that the macro takes over a qualifying click. Otherwise your click goes through as normal.
- **Only blocking players**: only stun slam targets that are actually holding up a shield. Other targets get a quick smash instead (swap to the mace, hit, swap back).
- **Attribute swap**: also trigger from a **sword** or a **spear** in your hand, not just an axe or mace. Sword trigger and Spear trigger can each be switched off.

You need an axe and a mace in your hotbar. Both hits only count if the target is within normal reach.

### Lunge Swap

Press the lunge key: equips a spear, jabs, and swaps back.

- **Swap speed**: ticks between equipping the spear and the jab (0 is Instant, the same tick)
- **Spear slot**: Auto (finds a spear in your hotbar) or a fixed slot 1 to 9
- **Swap back** to the item you had before

### Visuals

Show FPS, show ping, module list, the corner the overlay sits in, **bigger dropped maces** and a size slider (1.0x to 3.0x).

### Configs

Presets, in the style of the screenshot you sent. **Legit**, **Balanced** and **Max speed** are built in. **+ New** saves your current settings as a preset, **Apply** loads one, **Share** copies it to the clipboard as text, **Import** loads one from the clipboard.

### Misc and Settings

Action-bar messages, reload config, reset settings; menu key, accent colour (7 to pick from), dim background.

## Getting the jar

### With GitHub (nothing to install)

1. Make a free account at github.com. Click **+** at the top right, **New repository**, give it any name, leave it Public, click **Create repository**.
2. Unzip `bomba-client.zip`. On the new repository's page click **uploading an existing file**. Open the unzipped `bomba-client` folder, select **everything inside it** and drag it into the browser. The hidden `.github` folder has to go too (on a Mac, press Cmd+Shift+. in Finder to show it). Click **Commit changes**.
3. Open the **Actions** tab. A run called **build** starts by itself and takes a few minutes.
   - If there is no **build** workflow, the `.github` folder did not upload. Click **Add file > Create new file**, type `.github/workflows/build.yml` as the name (the slashes make the folders), paste in the contents of `build-workflow.txt` from this folder, and commit.
   - If it does not start on its own, click **build** on the left and **Run workflow**.
4. When the run shows a green tick, open it and download **bomba-client** from the *Artifacts* box at the bottom. Unzip it: that is `bomba-client-1.0.0.jar`.

### On your own computer

Install JDK 21, open a terminal in this folder and run `./gradlew build` (`gradlew.bat build` on Windows). The jar is `build/libs/bomba-client-1.0.0.jar`. Ignore the `-sources` jar.

## Config file

Settings live in `.minecraft/config/plutomacros.json`. You can edit it while the game is closed. Out-of-range values are clamped when it loads, and a broken file just falls back to defaults.

## Notes

- Client-side only. Nothing needs installing on a server.
- **Spears:** in 1.21.11 a spear click is a jab that does not go through the normal attack hit, so with a spear in hand the mod watches your attack click directly. If the combo does not apply (not falling far enough, nothing in reach, no mace in the hotbar), the click is handed straight back and you jab as normal.
- The bigger dropped mace uses an optional render mixin. If a game update changes that code, only that feature stops working. The game still starts and everything else keeps running.
- A bug in a macro is logged to the game log instead of crashing the game.
- Automated combat is against the rules on a lot of servers and anti-cheats can flag it. Check before using it anywhere other than singleplayer or a server you run.

## If the build fails

On GitHub: open the failed run, click the red step, copy the red error lines and send them over. The most likely trouble spots are:

- `module/AutoMace.java`, the one line that reads what your crosshair is on (`mc.hitResult`), used for the spear trigger
- `gui/Inputs.java`, the only place that reads mouse and key event details, so a name mismatch is a one-line fix
- the mixin class names and method signatures in `ItemEntityRendererMixin.java`
- the Loom and Gradle versions in `gradle.properties` and `gradle/wrapper/gradle-wrapper.properties`

## Porting to 26.x

26.x uses Java 25, the non-remapping Loom plugin (`net.fabricmc.fabric-loom`), no mappings line, `implementation` instead of `modImplementation`, and `KeyMappingHelper` instead of `KeyBindingHelper`.
