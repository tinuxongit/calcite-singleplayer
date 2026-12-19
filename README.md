# Calcite Singleplayer

A Fabric mod for Minecraft 26.4 that runs singleplayer worlds on [Calcite](https://calcite.commonpowered.com) instead of the built-in integrated server.

When you open or create a world, the mod starts Calcite as a separate program on your computer, connects you to it, and stops it when you leave so the world is saved. The world stays a normal vanilla world in your `saves` folder.

## Install

1. Install Fabric Loader 0.20.1 or newer for Minecraft 26.4. Fabric API is not needed.
2. Put `calcite-singleplayer-<version>.jar` in your `mods` folder.
3. Put the Calcite server program next to it in the same `mods` folder, or anywhere on your `PATH`. The mod looks for these names:
   - Windows: `calcite-server.exe`, `calcite-server-windows-x86_64.exe`
   - Linux: `calcite-server`, `calcite-server-linux-x86_64`, `calcite-server-linux-aarch64`
   - Others: `calcite-server`

To use a program somewhere else, set its full path in `config/calcite-singleplayer.properties`:

```
executable=C:\Games\Calcite\calcite-server.exe
```

If Calcite can't be found or fails to start, the mod shows an error screen. It never falls back to the integrated server.

## How it works

Both opening and creating a world end in `Minecraft.doWorldLoad`, so the mod takes over there. Everything before that point stays vanilla: backups, world upgrades, datapack checks and the create world screen.

1. The mod saves `level.dat` the same way `doWorldLoad` does. For a new world it also writes the world gen settings and game rules that the integrated server's constructor would store. The world is left uninitialized, so Calcite runs the normal spawn search and bonus chest on first start.
2. It releases the world's `session.lock`.
3. It writes `server.properties`, `eula.txt` and `ops.json` into `.minecraft/calcite/`, the folder Calcite runs in. Game mode, difficulty, hardcore, view and simulation distance, entity distance and sync writes come from the world and your video settings. If cheats are on, you are opped at level 4. Other keys you add to `server.properties` there are kept.
4. It starts Calcite with `--nogui --universe <saves> --world <folder> --port <free port>`, bound to 127.0.0.1 only.
5. When Calcite prints `Done (...)! For help, type "help"`, the client connects to it.
6. When you leave the world, the mod sends `stop` to Calcite's console and shows the saving screen until Calcite exits, the same place where vanilla waits for its own server. Closing the game window does the same. If the game is shut down some other way, a shutdown hook sends `stop` and waits up to a minute.

Calcite's console output is copied into the game log with a `[Calcite]` prefix. Calcite also keeps its own logs in `.minecraft/calcite/logs`.

The mod sets `eula=true` in `.minecraft/calcite/eula.txt`, since you already accepted the Minecraft EULA to play. It never turns on Calcite's usage stats or crash reports; those lines stay off unless you change them yourself.

## Limitations

- **Pausing.** Calcite is a separate program and has no way to know the game is paused, so ESC and other menus don't stop the world.
- **Your account.** Calcite runs in offline mode, so you join with an offline UUID made from your name and the default skin. Your player data goes to `players/data/<offline uuid>.dat`. On a world you already played without the mod, you start fresh at spawn. Your old data is untouched and comes back if you open the world without the mod.
- **Open to LAN** is not available.
- **Cheats and game mode toggles** from the pause menu are not available. With cheats on, `/gamemode` and the F3+F4 switcher work because you are opped. With cheats off, you can't change difficulty in game, since the dedicated server only lets ops do that.
- **Live settings.** View distance, simulation distance and entity distance are read when the world opens. Changing them in game takes effect the next time you open the world.
- **Entity distance** is turned into Calcite's percent setting, which rounds slightly differently from the integrated server.
- **World resource packs** (`resources.zip` in the world folder) are not sent by Calcite. This was not tested.
- **First start** needs an internet connection once, because Calcite downloads the official 26.4 server jar from Mojang into `.minecraft/calcite/versions`.
- **Killed game.** If the game process is killed outright, Calcite keeps running and holds the world. End `calcite-server` in the task manager before opening the world again. Its last autosave is what remains.
- **Vanilla wording.** The window title says "Multiplayer (Third-party Server)", and screens shown after a lost connection say "Back to server list" even though they lead to the title screen.
- **Loading screen.** The chunk loading map of the vanilla loading screen is not shown.

[SERVER-NEEDS.md](SERVER-NEEDS.md) lists what Calcite would need to remove these limitations.

## Build

Needs JDK 25.

```
./gradlew build
```

The jar is written to `build/libs/`. `./gradlew runClient` starts a development client with the mod.

## License

MIT. See [LICENSE](LICENSE).
