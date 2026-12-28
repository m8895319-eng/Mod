# Changelog

## 2.5.1

Самопроверка: если ход, удар или поиск не выходят, мод пробует обход, прыжок, проход, другой инструмент, шире радиус и другую стратегию, затем меняет цель.

## 2.5.0 — Underground Cheat Edition

ESP руд (контур, трассер, дистанция, finder, фильтры, список), вкладки Утилиты / ESP / HUD, профили «Охота за алмазами / Железо / Глубины», свои координаты HUD. Шахтёр обходит лаву и обрыв, бросает застрявшие цели. Только загруженные клиентом блоки, без телепорта и подмены пакетов.

## 2.2

Квота: задай число блоков руды (1–256). Копает выбранные руды, подбирает дроп и останавливается, когда квота выполнена.

## 2.1

Весь интерфейс, HUD, статусы и уведомления на русском (в том числе при английской локали игры).

## 2.0 — Ultimate Edition

- Control-center UI (dark violet), START/STOP, ore priorities, search strategy, mine mode.
- Ore search scores candidates (nearest / priority / vein / balanced) with a per-scan budget.
- Same-type veins, loot only that ore’s drops, skip chests and other minerals.
- Pause when the inventory is full; cooldown for unreachable targets; reset on dimension change.
- Tool manager: enchantment filter, preferred material, spare-tool readout, less redundant swaps.
- Clicker can stay enabled next to the miner; the miner still owns attack/movement while busy.
- HUD 2.0: corner, opacity, style, optional tool/target/stats lines.
- Profiles (Default, Mining, Diamonds), export to `config/minepilot-profile-*.json`, atomic config save.
- JUnit tests for ore matching, scoring, filler/hazard rules, and tool scoring.
- 1.7 jar remains in `dist/` and in git history.

## 1.7

Mine and loot only the chosen ore; do not break neighboring valuables.

## 1.6

Smoother camera; pick up ore drops.

## 1.5

Jump 1-block steps.

## 1.4

Wider search radius.

## 1.3–1.0

Calm search, walk-while-mine experiments, exclusive clicker/miner, first Fabric 26.3 port.
