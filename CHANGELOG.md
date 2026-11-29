# Changelog

## 0.0.7 Beta

- Improved wall and surface transitions to reduce clipping, hovering, and corner glitches.
- Added config options for movement speed, global or per-player mode, and whether the snail breaks armor.
- Added `/is reload` to reload config changes without restarting the server.

## 0.0.6 Beta

- Fixed several bugs.
- Updated the snail model and texture to the new Blockbench design.

## 0.0.5 Beta

- Fix gravity so the snail falls when it loses contact with a surface instead of hovering in midair.
- Detect collision shapes such as stairs as crawlable surfaces.

## 0.0.4 Beta

- Added surface crawling on walls and ceilings, with the snail's underside oriented toward the surface.
- Save the snail's surface orientation alongside its world entity data; its world position is preserved when updating the mod.

## 0.0.3 Beta

- Fixed player pursuit and made the snail move faster.
- Replaced water floating behavior with amphibious pathfinding and swimming controls.
- Corrected the model's forward direction again.
- Keep each personal snail loaded while its player is offline, then move it halfway closer on rejoin.

## 0.0.1 Beta

- Added the Immortal Snail entity and its Blockbench-inspired model.
- Spawns behind the first player when no loaded snail exists.
- Slowly pursues nearby players with pathfinding.
- Kills players on contact; the snail cannot be damaged.
- Added the project icon and MIT license.
## 0.0.2 Beta

- Added global and per-player snail modes, configurable in `config/immortalsnail.properties` or with `/is mode global|per_player`.
- Added each player's own persistent snail in per-player mode.
- Fixed the snail's facing direction, model UVs, and slow movement.
- Added a custom Immortal Snail death message, including for creative players.
- Added `/is` command alias and management commands: locate, stop, continue, kill, and add.
