# MinePilot

Client-side Fabric mod for **Minecraft 26.3**. A quiet mining assistant for single-player worlds: auto clicker, tool swap before a tool breaks, and an ore miner that only walks existing ground toward ores you selected.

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
3. Download [`minepilot-1.5.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-1.5.jar) into the same `mods` folder. Ignore `-sources.jar`.
4. Launch the **Fabric** profile.

The mod is **client-only**. It is meant for your own single-player world. It does not add telemetry, disguise packets, or anti-cheat bypasses.

## Build

Minecraft 26.3 is unobfuscated. The Gradle file uses `net.fabricmc.fabric-loom` (no Yarn, no `modImplementation`).

```bash
# JDK 25 required
./gradlew build
```

Output: `build/libs/minepilot-1.5.jar`

## Default keys

Rebind them in **Options → Controls → MinePilot**.

| Key | Action |
| --- | --- |
| `M` | Open MinePilot |
| `R` | Toggle auto clicker |
| `G` | Toggle ore miner |
| `P` | Pause / resume all automation |
| `H` | Toggle HUD |

## Features

The two automation modes are **exclusive**: turning one on turns the other off.

### Auto Clicker (`R`)

A normal clicker. You look, it clicks. It does **not** walk, aim, or search for ores.

- **Hold** — keeps the vanilla attack/use key down (good for mining the block in front of you).
- **Click** — pulses at the chosen CPS.
- Left = mine/attack, right = use/place.

### Ore Dig (`G`)

Walks and **jumps 1-block steps** toward selected ores, mines walls only when blocked, then finishes the vein.

1. Open MinePilot → Ore Dig.
2. Enable the ores you want.
3. Press `G` (or the toggle). Clicker turns off automatically.

It scans a radius, paths toward the nearest selected ore, breaks the blocks in the way, mines the vein, then looks for the next deposit. It skips lava, bedrock, and cliffs. Pause with `P`.

### Smart Tool Switcher

Watches durability of pickaxes, axes, shovels, hoes, and shears. When remaining durability drops to the configured floor (default 5%), it swaps in a matching tool from the inventory, preferring the healthiest spare. If the current block needs a different tool, it switches to the fastest suitable one. If nothing is left, mining stops and you get a short overlay message.

### UI

Press `M` for a dark graphite panel: Dashboard, Auto Clicker, Ore Miner, Tool Manager, Settings. A compact HUD in the corner shows clicker/miner state, session block count, and the current target. Hide it with `H` or F1.

Settings live in `config/minepilot.json` and are written whenever you change a control.

## Architecture

| Package | Role |
| --- | --- |
| `com.minepilot` | Mod id / logger |
| `client` | Fabric client entry |
| `config` | JSON load/save |
| `input` | Key mappings |
| `core` | Tick orchestration, safety, session stats |
| `autoclicker` | Attack/use key automation |
| `toolmanager` | Durability + inventory swap |
| `oreminer` | Scan, pick, walk, mine |
| `gui` | MinePilot screen |
| `hud` | In-game overlay |

## Notes

- Automation **stops** on death, on leaving the world, when health is critical, or when lava/fire is next to you.
- The miner never breaks blocks that are not the selected ore (no path-tunnelling).
- Opening the MinePilot screen pauses the integrated server (vanilla pause screen behaviour) so you can change settings safely.

---

# MinePilot (RU)

Клиентский Fabric-мод для **Minecraft 26.3**. Помощник для одиночного мира: автокликер, замена инструмента до поломки и добыча выбранных руд.

## Установка

1. Fabric Loader 0.20.1+ для Minecraft 26.3.
2. Fabric API `0.170.0+26.3` в папку `mods`.
3. Скачать [`minepilot-1.5.jar`](https://github.com/m8895319-eng/Mod/raw/arena/6649a1be-mod/dist/minepilot-1.5.jar) в ту же папку.

## Клавиши по умолчанию

`M` меню · `R` автокликер · `G` добыча руд · `P` пауза · `H` HUD.

Переназначение: Настройки → Управление → MinePilot.

Конфиг: `config/minepilot.json`.
