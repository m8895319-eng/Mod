# MinePilot 2.5.1 — Underground Cheat Edition

Клиентский мод Fabric для **Minecraft 26.3**. Весь интерфейс на русском: ESP руд, добыча, смена инструмента, автокликер.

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
3. Download [`minepilot-2.5.1.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-2.5.1.jar) into the same `mods` folder. Ignore `-sources.jar`.
4. Launch the **Fabric** profile.

The mod is **client-only**. No telemetry, no packet disguises, no anti-cheat bypass, no teleport. ESP shows only blocks the client already knows.

Previous jars remain:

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

Output: `build/libs/minepilot-2.5.1.jar`  
Tests: `com.minepilot.logic` (ore matching, scores, filler/hazard, tools, ESP limits, pathing, HUD, profiles).

## Default keys

Rebind in **Options → Controls → MinePilot**.

| Key | Action |
| --- | --- |
| `M` | Open MinePilot |
| `G` | Toggle ore miner |
| `R` | Toggle auto clicker |
| `O` | Toggle ore ESP |
| `P` | Pause / resume |
| `H` | Toggle HUD |

## Features

### Ore ESP (`O`)

Outlines, tracers, finder highlight, distance/labels, category colors, compact HUD list. Cached scan in a limited radius. Unloaded / unknown blocks are not invented.

### Ore Miner (`G`)

Walks existing ground, jumps 1-block steps, mines **only the selected ore** (and ordinary stone/dirt in the way), then picks up **that** ore’s drops. Skips lava, void drops, and filler next to lava. If a path fails it **self-checks** and tries sidestep, jump, tunnel, another tool, a wider scan, or another target.

- Search strategies: Nearest, Priority, Vein, Balanced.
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
| `logic` | Pure scoring & matching (unit-tested) |
| `client` | Fabric client entry |
| `config` | JSON load/save / profiles |
| `input` | Key mappings |
| `esp` | Ore scan cache + world overlay |
| `oreminer` | Search, walk, mine, loot |
| `toolmanager` | Tool swap |
| `autoclicker` | Clicker |
| `gui` / `hud` | Control center and overlay |

## What was tested

- `./gradlew build` on GitHub Actions (JDK 25), including JUnit for `logic`.
- Static review of tick/release paths (death, GUI, leave world, dimension string change, full inventory).
- **Minecraft itself was not launched in this environment** (no game runtime / no local JDK 25). In-world feel still needs a play session on 26.3.

## License

MIT. See `LICENSE`.
