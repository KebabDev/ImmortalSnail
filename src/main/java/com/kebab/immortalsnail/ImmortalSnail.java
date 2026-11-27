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
            ServerLevel level = (ServerLevel) player.level();
            for (ServerLevel candidate : server.getAllLevels()) {
                for (Entity entity : candidate.getAllEntities()) {
                    if (entity instanceof ImmortalSnailEntity snail
                            && (SnailConfig.getMode() == SnailConfig.Mode.GLOBAL || player.getUUID().equals(snail.getOwner()))) {
                        return;
                    }
                }
            }
            spawnForPlayer(player, SnailConfig.getMode() == SnailConfig.Mode.PER_PLAYER);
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
