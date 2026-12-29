# MinePilot 3.2.0 — Autonomous Mining Engine

Клиентский мод Fabric для **Minecraft 26.3**. Весь интерфейс на русском: метки Xaero's Minimap, X-ray, автономный движок добычи без лагов, ESP руд, смена инструмента, автокликер.

English: UI is Russian-only. Install the jar below. Single-player only.

## Requirements

| Piece | Version |
| --- | --- |
| Minecraft | 26.3 |
| Java | 25+ |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | 0.170.0+26.3 (or any 26.3 build) |

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 26.3.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) for 26.3 into `.minecraft/mods`.
3. Download [`minepilot-3.2.0.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-3.2.0.jar) into the same `mods` folder. Ignore `-sources.jar`. The 3.2 jar appears after CI finishes. Optional: [Xaero's Minimap](https://modrinth.com/mod/xaeros-minimap) for waypoint travel.
4. Launch the **Fabric** profile.

The mod is **client-only**. No telemetry, no packet disguises, no anti-cheat bypass, no teleport. ESP/X-ray show only blocks the client already knows.

Previous jars remain:

- [`minepilot-3.1.0.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-3.1.0.jar)
- [`minepilot-3.0.0-RC1.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-3.0.0-RC1.jar)
- [`minepilot-2.5.1.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-2.5.1.jar)
- [`minepilot-2.5.0.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-2.5.0.jar)
- [`minepilot-2.2.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-2.2.jar)
- [`minepilot-2.1.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-2.1.jar)
- [`minepilot-2.0.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-2.0.jar)
- [`minepilot-1.7.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-1.7.jar)

## Build

```bash
# JDK 25 required
./gradlew build
```

Output: `build/libs/minepilot-3.2.0.jar`  
Tests: `com.minepilot.logic` (parser, FSM, watchdog, A* map cases, Xaero waypoints, scores, filler/hazard, tools, ESP, X-ray, HUD, profiles).

## Default keys

Rebind in **Options → Controls → MinePilot**.

| Key | Action |
| --- | --- |
| `M` | Open MinePilot |
| `G` | Toggle ore miner |
| `R` | Toggle auto clicker |
| `O` | Toggle ore ESP |
| `X` | Toggle X-ray |
| `P` | Pause / resume |
| `H` | Toggle HUD |

## Features

### Xaero waypoints (3.2)

Reads Xaero's Minimap files (`xaero/minimap`, older `XaeroWaypoints`). No Xaero API, no teleport.

- `.goto Home` — walk to a named marker
- `.wp` — list markers in this dimension
- `.tour` — visit enabled markers nearest-first
- Tab **Метки Xaero**: click a row to go, **Тур по меткам** for the route

Travel: A* on loaded chunks (walk ground, tunnel filler if cheaper), then sprint heading while the next snapshot loads. Deathpoints are skipped unless `.tour all`.

### X-ray (`X`)

Hides stone, deepslate, netherrack and other filler **meshes** so ores are visible through terrain. Collision is unchanged (no noclip, no teleport). Chests, spawners, fluids and ores stay visible. Reloads chunk meshes on toggle.

### Auto-mine without the 1 FPS stall (3.1)

Ore search walks Chebyshev shells with a small per-tick budget. Auto-mine no longer copies a full A* snapshot every tick. `.goto` still plans on a smaller grid.

### Autonomous engine (3.0)

Explicit FSM: `IDLE → SEARCHING → PLANNING → NAVIGATING → MINING → COLLECTING → REPLANNING` plus `PAUSED` / `ERROR` / `COMPLETED`.

- Bounded A* (node cap, time cap, length cap) on a world snapshot. Search runs on thread `minepilot-path`, not the game tick.
- Walk / sprint / 1-block jump. Lava and 2-block drops are not standable.
- Target strategy **Path cost** (`PATH_COST`) prefers a cheaper walk over a higher-priority ore that is far away.
- Watchdog: stall, replan storm, plan timeout, identical-path loop.

### Commands

Type in chat (leading `.`). The line is **not sent to the server**.

`.goto x y z`  `.goto Home`  `.wp`  `.tour`  `.mine diamond_ore`  `.mine all`  `.veinmine`  `.xray`  `.stop`  `.pause`  `.resume`  `.status`  `.settings`  `.profile diamonds`  `.help`

Dashboard chips + clickable history. See [docs/LIMITS-3.2.md](docs/LIMITS-3.2.md).

### Ore ESP (`O`)

Outlines, tracers, finder highlight, distance/labels, category colors, compact HUD list. Cached scan in a limited radius. Unloaded / unknown blocks are not invented.

### Ore Miner (`G`)

Walks existing ground, jumps 1-block steps, mines **only the selected ore** (and ordinary stone/dirt in the way), then picks up **that** ore’s drops. Skips lava, void drops, and filler next to lava. If a path fails it **self-checks** and tries sidestep, jump, tunnel, another tool, a wider scan, or another target.

- Search strategies: Nearest, Priority, Vein, Balanced, Path cost.
- Mine modes: Single block, Vein, Continuous.
- Per-ore enable + priority 1–5.
- Radius 8–32, configurable scan interval.
- Quota 1–256 then stop after the current block and loot.

### Auto Clicker (`R`)

You look, it clicks. Hold or repeating CPS, left or right. Independent from the miner; while the miner is walking or digging it keeps the attack key.

### Tool Manager

Swaps a dying or wrong tool using vanilla hotbar select / inventory SWAP.

### UI & HUD

`M` opens a graphite/violet control center: Dashboard, Utilities, Ore ESP, Miner, Clicker, Tools, HUD Editor, Settings. HUD: move (corner or custom XY), size, opacity, element toggles.

Profiles: Default, Diamond Hunter, Iron Mining, Deep Mining, plus custom save/load (`config/minepilot-profile-custom.json`).

Settings live in `config/minepilot.json` (atomic replace).

## Architecture

| Package | Role |
| --- | --- |
| `com.minepilot` | Mod id / logger |
| `logic` / `logic.path` | Pure FSM, parser, A*, scores (unit-tested) |
| `client` | Fabric client entry + chat intercept |
| `engine` | Job FSM, off-thread plan, tick actuation |
| `path` | World snapshot + planner thread |
| `nav` | Follow planned waypoints |
| `command` | `.goto` / `.mine` / `.xray` / `.wp` / `.tour` handler + history |
| `xaero` | Read Xaero minimap waypoint files |
| `safety` | Death / lava gate |
| `xray` | Hide filler meshes, reload chunks |
| `config` | JSON load/save / profiles |
| `input` | Key mappings |
| `esp` | Ore scan cache + world overlay |
| `oreminer` | Search, walk, mine, loot |
| `toolmanager` | Tool swap |
| `autoclicker` | Clicker |
| `gui` / `hud` | Control center and overlay |

## What was tested

- Map tests for A* (line, wall, stairs, budget, ore-stand, no-path, far-goal clamp), parser, FSM, watchdog, Xaero waypoint files, X-ray hide rules, shell scan.
- `./gradlew build` on GitHub Actions (JDK 25) is the compile proof.
- **Minecraft itself was not launched in this environment** (no game runtime / no local JDK 25). In-world feel still needs a play session on 26.3.

## License

MIT. See `LICENSE`.
