# MinePilot 3.1.0 — remaining limits

Honest constraints. None of these are hidden features.

## Never

- No teleport, noclip, or godmode.
- No packet spoofing or anti-cheat bypass.
- No inventing blocks the client has not loaded.
- Pathfinding never runs an unbounded search: node cap + time cap.
- X-ray does not change collision. You still walk on stone.

## X-ray

- Hides filler **render meshes** (stone, deepslate, netherrack, dirt, …). Ores, chests, spawners, glass, fluids stay.
- Reloads chunk meshes on toggle (`LevelExtractor.allChanged` in 26.3).
- Only loaded client chunks. Unloaded ore is not shown.

## Auto-mine FPS

- Ore search and ESP walk Chebyshev shells with a per-tick cell budget. They do not scan a full cube every tick.
- Auto-mine does not snapshot the world for A* every tick. `.goto` still captures a smaller grid (radius ≤ 12).

## Pathfinding

- A* is 4-directional plus one-block up/down steps. No diagonal stride, swimming, elytra, boats, or water pathing.
- Snapshot is taken from **loaded client chunks** only. Unloaded terrain is unknown and treated as out of grid.
- Ore that is fully enclosed (no stand cell beside it) returns `no_path`. The greedy miner may still tunnel via self-check.
- Main-thread work is the snapshot (`WorldScanner.capture`). A* itself runs on `minepilot-path`.

## Movement

- Walk / sprint / jump one block. No parkour, no 2+ block drops on purpose (those cells are not standable).
- Lava, fire, magma, and adjacent lava are hazards. The engine hard-stops on lava at the player's feet or death.

## Commands

- `.goto x y z`, `.mine <ore|all>`, `.veinmine`, `.xray`, `.stop`, `.pause`, `.resume`, `.status`, `.help`, `.settings`, `.profile`.
- Typed in chat starting with `.` — intercepted and **not sent to the server**. Not vanilla `/` commands.

## Not verified in-game

There is no JDK 25 in this environment, so Minecraft 26.3 was not launched here. CI compiles and runs the map tests.
