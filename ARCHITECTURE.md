# Architecture

## Files

- `CalciteSingleplayer`: client entrypoint. Creates the config file and registers the shutdown hook.
- `mixin/WorldLoadMixin`: replaces `Minecraft.doWorldLoad`, the point where opening and creating a world meet.
- `mixin/DisconnectMixin`: waits for Calcite to save inside `Minecraft.disconnect`, shows the error screen instead when Calcite had already ended by itself, and makes `disconnectFromWorld` take the singleplayer path.
- `mixin/PauseScreenMixin`: labels the pause menu's leave button "Save and Quit to Title".
- `mixin/HostRulesMixin`: `Minecraft.runTick`'s pause rule, `pauseGame`, `isMultiplayerServer` and the window title, answered from `host/HostRules`.
- `mixin/WorldOptionsScreenMixin`, `mixin/DifficultyButtonsMixin`, `mixin/WorldScreenshotMixin`, `mixin/SocialInteractionsScreenMixin`, `mixin/PresenceHandlerMixin`: hand these callers of `getSingleplayerServer()` the `HostServerView`.
- `mixin/PlayerTabOverlayMixin`, `mixin/ChatListenerMixin`: treat a Calcite session as a local server.
- `mixin/MinecraftAccessor`: sets `Minecraft.pendingConnection`, which `Minecraft.tick` ticks during login.
- `session/SessionLauncher`: runs the steps from a loaded world to a started Calcite process and the loading screen.
- `session/LaunchRequest`: the launch JSON.
- `session/OwnerJoin`: connects to Calcite's port and logs in like the end of `doWorldLoad`.
- `session/CalciteSession`, `session/CalciteSessions`: the running Calcite process and the one active session.
- `session/ShutdownStop`: stops Calcite from the JVM shutdown hook.
- `host/HostState`: the integrated server state the client reads (world options, publish state), filled from Calcite's `state` lines.
- `host/HostControl`: the control messages to Calcite.
- `host/MachineLines`: routes Calcite's machine lines to the state, the load tracker and the chunk map.
- `host/HostServerView`: an `IntegratedServer` that answers from `HostState` and `HostControl`, for client code that reads the server directly.
- `host/HostRules`: the client rules that depend on the integrated server (pause, title, multiplayer).
- `host/ClientOptions`, `host/HostReport`: the options and state messages.
- `loading/StatusMap`: the `ChunkLoadStatusView` behind the loading screen's chunk map.
- `world/WorldHandoff`: writes what vanilla writes before its server starts, then releases the world lock.
- `launch/*`: no Minecraft types. Config file, executable and client jar lookup, loopback address and the process wrapper.
- `screen/*`: loading screen, saving wait and error screens.

## Protocol

Calcite turns its embedded mode on when `CALCITE_EMBEDDED` holds the launch JSON:

```
{"owner": {"name", "id", "properties": [{"name", "value", "signature"?}]},
 "client_jar": <path>,
 "options": {"view_distance", "simulation_distance", "entity_distance_scaling", "sync_writes"},
 "status_radius": <int>}
```

The mod writes one JSON object per line to Calcite's stdin:

- `{"type":"pause","paused":bool}`
- `{"type":"options","options":{...}}`, same fields as at launch
- `{"type":"publish","port":int}` and `{"type":"unpublish"}`
- `{"type":"world_game_mode","game_mode":"survival"}`, `{"type":"personal_game_mode","game_mode":...}`
- `{"type":"allow_commands","allowed":bool}`, `{"type":"guest_command_access","allowed":bool}`, `{"type":"force_game_mode","forced":bool}`

Closing stdin saves and stops Calcite. Difficulty and its lock go over the game connection, as in vanilla.

Calcite answers with lines on stdout that start with `\u001ecalcite ` followed by one JSON object. Every other line is a log line.

- `{"type":"ready","port":int}`: the world is loaded and saved; log in on 127.0.0.1 at that port.
- `{"type":"load","event":"start|update|finish","stage":"prepare_global_spawn|load_initial_chunks|load_player_chunks",...}` with `total` and `ready`, and `{"type":"load","event":"focus","dimension":id,"x":int,"z":int}`: the `LevelLoadListener` calls.
- `{"type":"chunks","radius":int,"statuses":string}`: `(2r+1)²` characters around the focus, x outer and z inner, `.` for no chunk or `a` plus the `ChunkStatus` index.
- `{"type":"publish","success":bool,"port":int}`, `{"type":"unpublish","success":bool}`: answers to those messages.
- `{"type":"state","world_game_mode":id,"personal_game_mode":id|null,"allow_commands","guest_command_access","force_game_mode","published","port"}`: sent whenever one changes.
- `{"type":"crash","path":string|null}`: a crash report was written.

## Invariants

- The world lock must be released before Calcite starts, or Calcite can't open the world.
- A session counts as connected once `OwnerJoin` starts the login. Every `Minecraft.disconnect` after that stops Calcite.
- `HostState` changes only on the render thread: `MachineLines` posts `load`, `chunks` and `state` with `Minecraft.execute`. Publish answers complete their futures on the output thread, because `WorldOptionsScreen` waits for them on the render thread.
- `HostServerView` is allocated without running a constructor, so it keeps no state of its own and must override every method its callers use.
- New worlds get `level.dat` with `initialized` false plus `world_gen_settings.dat` and `game_rules.dat`, exactly as `MinecraftServer`'s constructor would store them. Calcite then runs the spawn search itself.

## Decisions

- Calcite runs from one shared folder, `.minecraft/calcite/`, so its logs and crash reports stay apart from the client's.
- The owner logs in over loopback TCP, because Calcite is a separate process. The login passes vanilla's `doWorldLoad` arguments (no server data, the load tracker, the load time), so the loading screen and the screens after a lost connection match singleplayer.
- `isLocalServer` stays false and `getSingleplayerServer()` stays null outside the hooked callers, because much client code reads the real server's internals once either is set.
- The config file uses a plain `key=value` format with no escapes, so Windows paths can be pasted as they are.
- No Fabric API dependency: nothing in it is needed.

## How to run

- `./gradlew build` builds `build/libs/calcite-singleplayer-<version>.jar`.
- `./gradlew runClient --args="--quickPlaySingleplayer <world>"` opens a world in a development client. Set `executable` in `run/config/calcite-singleplayer.properties` first.

## Tech debt

- Publish and unpublish wait up to 10 seconds on the render thread for Calcite's answer. Calcite answers within a tick.
