# Changelog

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
