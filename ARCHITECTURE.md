# Architecture

## Files

- `CalciteSingleplayer`: client entrypoint. Creates the config file and registers the shutdown hook.
- `mixin/WorldLoadMixin`: replaces `Minecraft.doWorldLoad`, the point where opening and creating a world meet.
- `mixin/DisconnectMixin`: waits for Calcite to save inside `Minecraft.disconnect`, and makes `disconnectFromWorld` take the singleplayer path.
- `mixin/PauseScreenMixin`: labels the pause menu's leave button "Save and Quit to Title".
- `session/SessionLauncher`: runs the steps from a loaded world to a started Calcite process.
- `session/CalciteSession`, `session/CalciteSessions`: the running Calcite process and the one active session.
- `session/ShutdownStop`: stops Calcite from the JVM shutdown hook.
- `world/WorldHandoff`: writes what vanilla writes before its server starts, then releases the world lock.
- `world/SingleplayerSettings`: turns the world and client options into `ServerSettings`.
- `launch/*`: plain Java with no Minecraft types. Config file, executable lookup, free port, server files and the process wrapper.
- `screen/*`: starting, stopping, saving wait and error screens.

## Invariants

- The world lock must be released before Calcite starts, or Calcite can't open the world.
- A session counts as connected only after `ConnectScreen.startConnecting` returns, because that call itself runs `Minecraft.disconnect`. Every `disconnect` after that stops Calcite.
- `ConnectScreen`'s parent is a `StoppingScreen`, so every failed or cancelled connection still stops Calcite.
- New worlds get `level.dat` with `initialized` false plus `world_gen_settings.dat` and `game_rules.dat`, exactly as `MinecraftServer`'s constructor would store them. Calcite then runs the spawn search itself.

## Decisions

- Calcite runs from one shared folder, `.minecraft/calcite/`, because it downloads the 26 MB server jar there on first start.
- The config file uses a plain `key=value` format with no escapes, so Windows paths can be pasted as they are.
- No Fabric API dependency: nothing in it is needed.

## How to run

- `./gradlew build` builds `build/libs/calcite-singleplayer-<version>.jar`.
- `./gradlew runClient --args="--quickPlaySingleplayer <world>"` opens a world in a development client. Set `executable` in `run/config/calcite-singleplayer.properties` first.

## Tech debt

- Readiness comes from parsing Calcite's `Done (...)` log line. See SERVER-NEEDS.md.
