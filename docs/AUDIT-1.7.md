# MinePilot 1.7 audit (basis for 2.0)

Honest findings from reading every class. Minecraft itself was not launched here.

## What already worked

- Client-only Fabric 26.3 wiring (`HudElementRegistry`, overlay on `gui.hud`, disconnect reset).
- Exclusive-ish clicker vs miner, pause, vanilla key mappings.
- Jump on 1-block rises, no teleport.
- Attack only when the look ray hits the intended block.
- Vein stay-on-same-type and loot matching that type.
- Tool hotbar select + container SWAP for main inventory.

## Defects

1. **Search is “first block in a shell”**, not best ore. Nearby coal always beats a diamond a block farther. No priorities.
2. **Full-shell nested loops** can still hitch at radius 32. No per-tick budget, no resume.
3. **No inventory-full handling.** Mining continues until items despawn or the player is stuck.
4. **No session clock, per-ore stats, or target history.**
5. **GUI is a 460×256 teal panel.** Ore chips overflow, no START/STOP, no priorities, sliders do not drag, small screens clip the miner tab.
6. **HUD is two lines**, no distance, durability, or layout options.
7. **Config is a single JSON blob.** Corrupt files fall back to defaults (good) but there is no profile, import, or export.
8. **Clicker and miner forcibly disable each other**, so they cannot be configured independently (miner still must own the attack key while digging).
9. **Tool swap** ignores enchantments and material preference; SWAP is not verified against the held stack.
10. **`OreType` is path-only** and lives on the client. Common `c:ores` tags are unused, so many mod ores are missed unless `Other` is on.
11. **Stuck targets** are blacklisted forever until the visited set overflows and is cleared — then they can be retried in a loop.
12. **No automated tests.** Regressions only showed up in play.
13. **Pause on the dashboard does not save and does not release keys** if the user unpauses from the menu while a screen is open.
14. **Health ≤ 3 only releases keys** — automation stays “on” and resumes in lava/creeper range.

## 2.0 plan (implemented)

Extract scoring, ore matching, filler/hazard rules, and tool scoring into `com.minepilot.logic` with JUnit tests. Rebuild miner search, GUI, HUD, config profiles, and tool manager on top of that. Keep 1.7 in git (`dist/minepilot-1.7.jar`).
