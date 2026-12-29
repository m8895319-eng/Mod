# MinePilot 3.2.0 — remaining limits

Honest constraints. None of these are hidden features.

## Never

- No teleport, noclip, or godmode.
- No packet spoofing or anti-cheat bypass.
- No inventing blocks the client has not loaded.
- Pathfinding never runs an unbounded search: node cap + time cap.
- X-ray does not change collision. You still walk on stone.

## Xaero waypoints

- Xaero has no public API. MinePilot **reads the text files** Xaero writes (`xaero/minimap`, older `XaeroWaypoints`).
- Xaero's Minimap is optional. Without it (or without files) `.wp` / `.tour` say there are no markers.
- Deathpoints are skipped unless `.tour all`.
- Only the current dimension's `dim%…` folder is used.
- Unexplored terrain between you and a far marker is walked by heading + local A* as chunks load. There is no world-map path over unloaded land.
- No nether-portal routing, elytra, boats, or `/tp`.

## Auto-mine FPS / X-ray

Same as 3.1: budgeted ore scans, no A* snapshot every mine tick, filler meshes hidden when X-ray is on.

## Pathfinding

- A* is 4-directional plus one-block up/down steps.
- Snapshot is loaded client chunks only. Far goals are clamped to the snapshot edge.
- If A* has no stand cell, the engine sprints toward the marker and replans.

## Commands

- `.goto x y z`, `.goto <name>`, `.wp`, `.tour`, `.mine`, `.veinmine`, `.xray`, `.stop`, `.pause`, `.resume`, `.status`, `.help`, `.settings`, `.profile`.
- Chat starting with `.` is intercepted and **not sent to the server**.

## Not verified in-game

There is no JDK 25 in this environment, so Minecraft 26.3 was not launched here. CI compiles and runs the map tests.
