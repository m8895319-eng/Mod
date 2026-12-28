# MinePilot 3.0.0-RC1 — remaining limits

Honest constraints. None of these are hidden features.

## Never

- No teleport, noclip, or godmode.
- No packet spoofing or anti-cheat bypass.
- No inventing blocks the client has not loaded.
- Pathfinding never runs an unbounded search: node cap + time cap.

## Pathfinding

- A* is 4-directional plus one-block up/down steps. No diagonal stride, swimming, elytra, boats, or water pathing.
- Snapshot is taken from **loaded client chunks** only. Unloaded terrain is unknown and treated as out of grid.
- Ore that is fully enclosed (no stand cell beside it) returns `no_path`. The 2.5 greedy miner may still tunnel via self-check.
- Main-thread work is the snapshot (`WorldScanner.capture`). A* itself runs on `minepilot-path`. A large radius can hitch the client for a moment while copying blocks.
- If the planner storms replans or times out, the engine goes `ERROR`. The 2.5 walker/miner can still run if the ore miner is enabled.

## Movement

- Walk / sprint / jump one block. No parkour, no 2+ block drops on purpose (those cells are not standable).
- Lava, fire, magma, and adjacent lava are hazards. The engine hard-stops on lava at the player's feet or death.
- Low health / hunger / a fall clears the current path for that tick; it does not teleport the player out.

## Commands

- `.goto x y z`, `.mine <ore|all>`, `.veinmine`, `.stop`, `.pause`, `.resume`, `.status`, `.help`, `.settings`, `.profile`.
- Typed in chat starting with `.` — intercepted and **not sent to the server**. Not vanilla `/` commands.
- Autocomplete lives in the control center (chips + history). Vanilla chat has no MinePilot suggestion overlay.

## Not verified in-game

There is no JDK 25 in this environment, so Minecraft 26.3 was not launched here. CI compiles and runs the map tests.
