package com.kebab.immortalsnail.command;

import com.kebab.immortalsnail.entity.ImmortalSnailEntity;
import com.kebab.immortalsnail.entity.ModEntityTypes;
import com.kebab.immortalsnail.ImmortalSnail;
import com.kebab.immortalsnail.SnailConfig;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.Commands.CommandSelection;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class ImmortalSnailCommands {
    private ImmortalSnailCommands() { }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
            registerRoot(dispatcher, "immortalsnail");
            registerRoot(dispatcher, "immortsnail");
            registerRoot(dispatcher, "is");
        });
    }

    private static void registerRoot(CommandDispatcher<CommandSourceStack> dispatcher, String name) {
        dispatcher.register(Commands.literal(name)
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("locate").executes(ctx -> locate(ctx.getSource())))
                .then(Commands.literal("stop").executes(ctx -> pause(ctx.getSource(), true)))
                .then(Commands.literal("continue").executes(ctx -> pause(ctx.getSource(), false)))
                .then(Commands.literal("kill").executes(ctx -> remove(ctx.getSource())))
                .then(Commands.literal("add").executes(ctx -> add(ctx.getSource())))
                .then(Commands.literal("reload").executes(ctx -> reload(ctx.getSource())))
                .then(Commands.literal("mode")
                        .then(Commands.literal("global").executes(ctx -> setMode(ctx.getSource(), SnailConfig.Mode.GLOBAL)))
                        .then(Commands.literal("per_player").executes(ctx -> setMode(ctx.getSource(), SnailConfig.Mode.PER_PLAYER))))
        );
    }

    private static int setMode(CommandSourceStack source, SnailConfig.Mode mode) {
        SnailConfig.setMode(mode);
        respawnSnailsForMode(source, mode);
        String value = mode == SnailConfig.Mode.PER_PLAYER ? "per-player" : "global";
        source.sendSuccess(() -> Component.literal("Immortal Snail mode set to " + value + ". The setting was saved to config."), true);
        return 1;
    }

    private static int reload(CommandSourceStack source) {
        SnailConfig.Mode previousMode = SnailConfig.getMode();
        SnailConfig.load();
        SnailConfig.Mode reloadedMode = SnailConfig.getMode();
        if (reloadedMode != previousMode) {
            respawnSnailsForMode(source, reloadedMode);
        }
        source.sendSuccess(() -> Component.literal("Immortal Snail config reloaded from config/immortalsnail.properties."), true);
        return 1;
    }

    private static void respawnSnailsForMode(CommandSourceStack source, SnailConfig.Mode mode) {
        findSnails(source).forEach(Entity::discard);
        List<ServerPlayer> players = source.getServer().getPlayerList().getPlayers();
        if (mode == SnailConfig.Mode.PER_PLAYER) {
            players.forEach(player -> ImmortalSnail.spawnForPlayer(player, true));
        } else if (!players.isEmpty()) {
            ServerPlayer player = source.getEntity() instanceof ServerPlayer commandPlayer ? commandPlayer : players.getFirst();
            ImmortalSnail.spawnForPlayer(player, false);
        }
    }

    private static List<ImmortalSnailEntity> findSnails(CommandSourceStack source) {
        List<ImmortalSnailEntity> snails = new ArrayList<>();
        for (ServerLevel level : source.getServer().getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ImmortalSnailEntity snail && snail.isAlive()) snails.add(snail);
            }
        }
        return snails;
    }

    private static int locate(CommandSourceStack source) {
        List<ImmortalSnailEntity> snails = findSnails(source);
        if (snails.isEmpty()) {
            source.sendFailure(Component.literal("No Immortal Snail is currently loaded."));
            return 0;
        }
        ImmortalSnailEntity nearest = snails.stream()
                .filter(snail -> snail.level() == source.getLevel())
                .min((a, b) -> Double.compare(a.distanceToSqr(source.getPosition()), b.distanceToSqr(source.getPosition())))
                .orElse(snails.getFirst());
        BlockPos pos = nearest.blockPosition();
        source.sendSuccess(() -> Component.literal("Immortal Snail: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()
                + " in " + nearest.level().dimension().identifier()), false);
        return 1;
    }

    private static int pause(CommandSourceStack source, boolean paused) {
        List<ImmortalSnailEntity> snails = findSnails(source);
        snails.forEach(snail -> snail.setPaused(paused));
        if (snails.isEmpty()) {
            source.sendFailure(Component.literal("No Immortal Snail is currently loaded."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(paused
                ? "Immortal Snail stopped. It will not move or kill players."
                : "Immortal Snail continued."), true);
        return snails.size();
    }

    private static int remove(CommandSourceStack source) {
        List<ImmortalSnailEntity> snails = findSnails(source);
        snails.forEach(Entity::discard);
        source.sendSuccess(() -> Component.literal("Removed " + snails.size() + " Immortal Snail(s)."), true);
        return snails.size();
    }

    private static int add(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        Vec3 origin = source.getPosition();
        ServerPlayer owner = null;
        if (source.getEntity() instanceof ServerPlayer player) {
            Vec3 look = player.getLookAngle();
            origin = player.position().subtract(look.x * 8.0, 0.0, look.z * 8.0);
            if (SnailConfig.getMode() == SnailConfig.Mode.PER_PLAYER) owner = player;
        }
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(origin));
        ImmortalSnailEntity snail = new ImmortalSnailEntity(ModEntityTypes.IMMORTAL_SNAIL, level);
        if (owner != null) snail.setOwner(owner.getUUID());
        snail.setPos(surface.getX() + 0.5, surface.getY(), surface.getZ() + 0.5);
        if (!level.addFreshEntity(snail)) {
            source.sendFailure(Component.literal("Could not spawn the Immortal Snail here."));
            return 0;
        }
        BlockPos pos = snail.blockPosition();
        source.sendSuccess(() -> Component.literal("Added an Immortal Snail at " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + "."), true);
        return 1;
    }
}
