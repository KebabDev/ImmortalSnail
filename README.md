# Immortal Snail — 0.0.1 Beta

A slow, immortal snail relentlessly follows the first player in a world. If it touches you, it kills you — even in creative mode. The snail itself cannot be damaged.

## Requirements

- Minecraft Java 26.3
- Fabric Loader 0.20.1 or newer
- Fabric API
- Install the mod on both the client and server. The server handles pursuit and fatal contact so the kill is authoritative.

The snail spawns behind a player when the world has no loaded Immortal Snail. It follows the nearest player with pathfinding. The Blockbench source model, texture, and project icon are included.

## Build

Requires JDK 25 and Gradle 9.7.1 or newer.

```sh
gradle build
```
