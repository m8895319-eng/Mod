# MinePilot 2.0 — Ultimate Edition

Client-side Fabric mod for **Minecraft 26.3**. A mining assistant for your own single-player world: ore miner, smart tool swap, auto clicker, and a dark control-center UI.

Русский текст — в конце файла.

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
3. Download [`minepilot-2.0.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-2.0.jar) into the same `mods` folder. Ignore `-sources.jar`.
4. Launch the **Fabric** profile.

The mod is **client-only**. No telemetry, no packet disguises, no anti-cheat bypass. 1.7 remains at [`minepilot-1.7.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-1.7.jar) if you need to roll back.

## Build

```bash
# JDK 25 required
./gradlew build
```

Output: `build/libs/minepilot-2.0.jar`  
Tests: `com.minepilot.logic` (ore matching, scores, filler/hazard, tools).

## Default keys

Rebind in **Options → Controls → MinePilot**.

| Key | Action |
| --- | --- |
| `M` | Open MinePilot |
| `G` | Toggle ore miner |
| `R` | Toggle auto clicker |
| `P` | Pause / resume |
| `H` | Toggle HUD |

## Features

### Ore Miner (`G`)

Walks existing ground, jumps 1-block steps, mines **only the selected ore** (and ordinary stone/dirt in the way), then picks up **that** ore’s drops.

- Search strategies: Nearest, Priority, Vein, Balanced.
- Mine modes: Single block, Vein, Continuous.
- Per-ore enable + priority 1–5.
- Radius 8–32, configurable scan interval.
- Skips lava, cliffs, chests, other minerals.
- Pauses when the inventory is full.
- Other-mod ores via block id (`*_ore`) and the common `c:ores` tag.

It never teleports. Movement is vanilla forward/jump keys.

### Auto Clicker (`R`)

You look, it clicks. Hold or repeating CPS, left or right. Independent from the miner; while the miner is walking or digging it keeps the attack key.

### Tool Manager

Swaps a dying or wrong tool using vanilla hotbar select / inventory SWAP. Optional: durability floor, match-to-block, enchanted tools, preferred material.

### UI & HUD

`M` opens a graphite/violet control center: Dashboard (START/STOP), Ore Miner, Tools, Clicker, Settings (profiles, HUD corner/opacity/style). Compact HUD in a chosen corner; hide with `H` or F1.

Settings live in `config/minepilot.json` (atomic replace). Export writes `config/minepilot-profile-<name>.json`.

## Architecture

| Package | Role |
| --- | --- |
| `com.minepilot` | Mod id / logger |
| `logic` | Pure scoring & matching (unit-tested) |
| `client` | Fabric client entry |
| `config` | JSON load/save / profiles |
| `input` | Key mappings |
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

---

# MinePilot 2.0 — Ultimate Edition (RU)

Клиентский мод Fabric для **Minecraft 26.3**. Помощник добычи для одиночной игры.

## Установка

1. Fabric Loader для 26.3.
2. Fabric API для 26.3 в `.minecraft/mods`.
3. Скачать [`minepilot-2.0.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-2.0.jar) в ту же папку.
4. Запуск профиля Fabric.

Откат на 1.7: [`minepilot-1.7.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-1.7.jar).

Клавиши: `M` меню, `G` добыча, `R` кликер, `P` пауза, `H` HUD.

Добыча идёт ванильными клавишами, без телепорта. В меню Ore Miner задайте руды и приоритеты, стратегию поиска и режим жилы. Кликер работает отдельно; пока шахтёр копает, атака у него.
