package com.kebab.immortalsnail;

import com.kebab.immortalsnail.entity.ImmortalSnailEntity;
import com.kebab.immortalsnail.entity.ModEntityTypes;
import com.kebab.immortalsnail.command.ImmortalSnailCommands;
import com.kebab.immortalsnail.SnailConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ImmortalSnail implements ModInitializer {
    @Override
    public void onInitialize() {
        ModEntityTypes.initialize();
        SnailConfig.load();
        ImmortalSnailCommands.register();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.player;
            ImmortalSnailEntity owned = null;
            for (ServerLevel candidate : server.getAllLevels()) {
                for (Entity entity : candidate.getAllEntities()) {
                    if (entity instanceof ImmortalSnailEntity snail && snail.isAlive()) {
                        if (SnailConfig.getMode() == SnailConfig.Mode.GLOBAL) return;
                        if (player.getUUID().equals(snail.getOwner())) {
                            owned = snail;
                            break;
                        }
                    }
                }
                if (owned != null) break;
            }
            if (owned != null) {
                ServerLevel oldLevel = (ServerLevel) owned.level();
                int oldChunkX = owned.blockPosition().getX() >> 4;
                int oldChunkZ = owned.blockPosition().getZ() >> 4;
                ServerLevel playerLevel = (ServerLevel) player.level();
                if (oldLevel == playerLevel) {
                    owned.setPos(
                            owned.getX() + (player.getX() - owned.getX()) * 0.5,
                            owned.getY() + (player.getY() - owned.getY()) * 0.5,
                            owned.getZ() + (player.getZ() - owned.getZ()) * 0.5);
                } else {
                    owned.teleportTo(playerLevel,
                            player.getX() - player.getLookAngle().x * 8.0, player.getY(),
                            player.getZ() - player.getLookAngle().z * 8.0, java.util.Set.of(),
                            owned.getYRot(), owned.getXRot(), true);
                }
                boolean anotherOfflineSnailInChunk = false;
                for (Entity entity : oldLevel.getAllEntities()) {
                    if (entity instanceof ImmortalSnailEntity other && other != owned && other.getOwner() != null
                            && (other.blockPosition().getX() >> 4) == oldChunkX && (other.blockPosition().getZ() >> 4) == oldChunkZ
                            && server.getPlayerList().getPlayer(other.getOwner()) == null) {
                        anotherOfflineSnailInChunk = true;
                        break;
                    }
                }
                if (!anotherOfflineSnailInChunk) oldLevel.setChunkForced(oldChunkX, oldChunkZ, false);
                return;
            }
            spawnForPlayer(player, SnailConfig.getMode() == SnailConfig.Mode.PER_PLAYER);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (SnailConfig.getMode() != SnailConfig.Mode.PER_PLAYER) return;
            var uuid = handler.player.getUUID();
            for (ServerLevel level : server.getAllLevels()) {
                for (Entity entity : level.getAllEntities()) {
                    if (entity instanceof ImmortalSnailEntity snail && uuid.equals(snail.getOwner())) {
                        var chunk = snail.chunkPosition();
                        level.setChunkForced(chunk.x(), chunk.z(), true);
                    }
                }
            }
        });
    }

    public static ImmortalSnailEntity spawnForPlayer(ServerPlayer player, boolean personal) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 look = player.getLookAngle();
        BlockPos behind = BlockPos.containing(player.getX() - look.x * 18.0, player.getY(), player.getZ() - look.z * 18.0);
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, behind);
        ImmortalSnailEntity snail = new ImmortalSnailEntity(ModEntityTypes.IMMORTAL_SNAIL, level);
        if (personal) snail.setOwner(player.getUUID());
        snail.setPos(surface.getX() + 0.5, surface.getY(), surface.getZ() + 0.5);
        snail.setYRot(java.util.concurrent.ThreadLocalRandom.current().nextFloat() * 360.0F);
        level.addFreshEntity(snail);
        return snail;
    }
}
