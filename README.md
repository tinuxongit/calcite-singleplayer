<p align="center">
  <img src="docs/images/banner.webp" alt="Calcite Singleplayer">
</p>

<p align="center">
  <a href="https://calcite.commonpowered.com/downloads?kind=mods"><img src="https://img.shields.io/badge/Download-0.2.0-4caf50?style=for-the-badge" alt="Download"></a>
  <img src="https://img.shields.io/badge/Minecraft-26.4.1-62b47a?style=for-the-badge" alt="Minecraft 26.4.1">
  <img src="https://img.shields.io/badge/Fabric-0.20.1+-dbd0b4?style=for-the-badge" alt="Fabric Loader 0.20.1 or newer">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT license"></a>
</p>

Play your singleplayer worlds on [Calcite](https://calcite.commonpowered.com), a Minecraft server written from scratch that plays exactly like vanilla while using less CPU and memory.

When you open or create a world, the mod starts Calcite on your computer, connects you to it and stops it when you leave, so the world is saved. Your world stays a normal vanilla world in your `saves` folder, and you can open it without the mod any time.

<p align="center">
  <img src="docs/images/in-game.jpg" alt="A singleplayer world running on Calcite, with the debug screen showing Server: Calcite" width="820">
</p>

## What you get

- **Your worlds, unchanged.** Calcite reads and writes the same files vanilla does.
- **Nothing else to install.** The mod downloads the right Calcite build by itself and keeps it up to date.
- **Singleplayer as you know it.** Pausing, cheats, game mode changes, Open to LAN and the loading screen work like the built-in server.
- **Checked downloads.** Every build is checked against its size and SHA-256 before it runs.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 or newer for Minecraft 26.4.1. Fabric API is not needed.
2. [Download the mod](https://calcite.commonpowered.com/downloads?kind=mods) and put the jar in your `mods` folder.
3. Open a singleplayer world. The first time, the mod fetches Calcite and shows a progress bar.

The mod runs on Windows x86_64, Linux x86_64 and Linux arm64. It takes the newest build for your Minecraft version from [calcite.commonpowered.com](https://calcite.commonpowered.com/builds.json), preferring Release builds over Beta ones, and keeps it in `.minecraft/calcite/versions/<minecraft>-<release>/`. When a newer build comes out, the mod downloads it the next time you open a world and removes the older one. The build list is read once per game session. Cancel on the download screen goes back to the world list.

Without internet, the mod runs the newest build it already has. If it has none, or Calcite fails to start, it shows an error screen. It never falls back to the built-in server.

## Use your own Calcite

To run a Calcite program of your own, set its full path in `config/calcite-singleplayer.properties`. The mod then downloads nothing:

```properties
executable=C:\Games\Calcite\calcite-server.exe
```

`manifest=` in the same file points the mod at a different build list, in the format of `builds.json`.

## How it works

<details>
<summary>What happens when you open a world</summary>

Both opening and creating a world end in `Minecraft.doWorldLoad`, so the mod takes over there. Everything before that point stays vanilla: backups, world upgrades, datapack checks and the create world screen.

Both opening and creating a world end in `Minecraft.doWorldLoad`, so the mod takes over there. Everything before that point stays vanilla: backups, world upgrades, datapack checks and the create world screen.

1. The mod shows vanilla's world loading screen, then saves `level.dat` the same way `doWorldLoad` does. For a new world it also writes the world gen settings and game rules that the integrated server's constructor would store. The world is left uninitialized, so Calcite runs the normal spawn search and bonus chest on first start.
2. It releases the world's `session.lock`.
3. It finds the Calcite build to run and downloads it if needed, as described under Install.
4. It starts Calcite in `.minecraft/calcite/` with `--nogui --universe <saves> --world <folder>` and the `CALCITE_EMBEDDED` environment variable, which turns on Calcite's integrated server mode. The variable carries your account profile, the path of the Minecraft client jar Calcite reads its game data from, and your view distance, simulation distance, entity distance and sync writes settings.
5. Calcite reports the loading progress and the chunk map, which fill the loading screen, and then the port it listens on (127.0.0.1 only). The client logs in there as the world's owner with your real account, skin and player data.
6. While you play, the mod tells Calcite when the game pauses and when you change those settings, and the pause menu's world options and Open to LAN work as in vanilla.
7. When you leave the world, the mod closes Calcite's input and shows the saving screen until Calcite has saved and exited, the same place where vanilla waits for its own server. Closing the game window does the same. If the game is shut down some other way, a shutdown hook does it and waits up to a minute. If the game is killed, Calcite sees its input close and saves and stops by itself.

Calcite's console output is copied into the game log with a `[Calcite]` prefix. Calcite also keeps its own logs in `.minecraft/calcite/logs`. In this mode Calcite reads no `server.properties` or `eula.txt` and never sends usage stats or crash reports.

[ARCHITECTURE.md](ARCHITECTURE.md) describes the messages the mod and Calcite exchange.

</details>

## Limitations

- **Crashes.** When the integrated server crashes, vanilla crashes the game with the server's crash report. With the mod, the game shows an error screen with the path of Calcite's crash report and goes back to the world list.
- **Autosave indicator.** The saving icon in the corner of the screen does not show while Calcite autosaves.
- **Leave button wording.** The warning screen before leaving from a server dialog says "Disconnect" instead of "Save and Quit to Title".
- **Loading screen.** The chunk map updates 20 times a second instead of every frame.

## Build

Needs JDK 25.

```
./gradlew build
```

The jar is written to `build/libs/`. `./gradlew runClient` starts a development client with the mod.

## License

MIT. See [LICENSE](LICENSE).
