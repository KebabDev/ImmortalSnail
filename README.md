# Immortal Snail — 0.0.4 Beta

A slow, immortal snail relentlessly follows players. Choose one shared snail or give every player their own. If it touches you, it kills you — even in creative mode. The snail itself cannot be damaged.

## Requirements

- Minecraft Java 26.3
- Fabric Loader 0.20.1 or newer
- Fabric API
- Install the mod on both the client and server. The server handles pursuit and fatal contact so the kill is authoritative.

In `global` mode one snail follows the nearest player. In `per_player` mode every player gets a persistent, individually tracking snail. A personal snail stays loaded while its player is offline and moves halfway closer to the player on rejoin. The mode is saved in `config/immortalsnail.properties` on the server and can also be changed with `/is mode global` or `/is mode per_player`.

The snail spawns behind its target and crawls along the ground, up walls, and upside down across ceilings. Its world position and personal owner are stored with the entity, so replacing the mod JAR for an update keeps the snail in the existing world. Its Blockbench source model, texture, and project icon are included.

## Commands

These commands require operator permissions. Use `/immortalsnail`, its short alias `/immortsnail`, or `/is`:

| Command | Effect |
| --- | --- |
| `locate` | Shows the coordinates and dimension of a loaded snail. |
| `stop` | Pauses all loaded snails; they cannot move or kill players. |
| `continue` | Resumes all loaded snails. |
| `kill` | Removes all loaded snails. |
| `add` | Spawns a new snail near you (or at the command source position from console). |

For example: `/is locate` or `/is add`.

## Build

Requires JDK 25 and Gradle 9.7.1 or newer.

```sh
gradle build
```
