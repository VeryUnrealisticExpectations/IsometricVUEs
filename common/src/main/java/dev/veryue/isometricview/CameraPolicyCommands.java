package dev.veryue.isometricview;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import dev.veryue.isometricview.config.ServerCameraConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class CameraPolicyCommands {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, ServerCameraConfig config,
                                ServerCameraController camera) {
        dispatcher.register(literal("isometricvues")
                .requires(Commands.hasPermission(Commands.LEVEL_OWNERS))
                .then(literal("view").then(argument("players", EntityArgument.players())
                        .then(argument("enabled", BoolArgumentType.bool())
                                .executes(context -> setView(context, camera)))))
                .then(literal("disabled")
                        .then(literal("add").then(argument("dimension", IdentifierArgument.id())
                                .suggests((context, builder) -> {
                                    List<Identifier> disallowed = config.disallowedDimensions();
                                    return SharedSuggestionProvider.suggestResource(context.getSource().levels().stream()
                                            .map(ResourceKey::identifier)
                                            .filter(dimension -> !disallowed.contains(dimension)), builder);
                                })
                                .executes(context -> update(context, config, camera, true))))
                        .then(literal("remove").then(argument("dimension", IdentifierArgument.id())
                                .suggests((context, builder) ->
                                        SharedSuggestionProvider.suggestResource(config.disallowedDimensions(), builder))
                                .executes(context -> update(context, config, camera, false))))));
    }

    private static int update(CommandContext<CommandSourceStack> context, ServerCameraConfig config,
                              ServerCameraController camera, boolean disallow) {
        CommandSourceStack source = context.getSource();
        Identifier dimension = IdentifierArgument.getId(context, "dimension");
        List<Identifier> dimensions = new ArrayList<>(config.disallowedDimensions());
        if (dimensions.contains(dimension) == disallow) {
            source.sendFailure(Component.literal("Isometric camera is already "
                    + (disallow ? "disallowed" : "allowed") + " in " + dimension + "."));
            return 0;
        }

        if (disallow) {
            dimensions.add(dimension);
        } else {
            dimensions.remove(dimension);
        }

        try {
            config.saveDisallowedDimensions(dimensions);
        } catch (IOException exception) {
            LOGGER.error("Could not save the IsometricVUEs server config", exception);
            source.sendFailure(Component.literal("Could not save the isometric camera disallow list."));
            return 0;
        }
        if (disallow) {
            camera.disableDisallowedViews(source.getServer());
        }
        source.sendSuccess(() -> Component.literal("Isometric camera is now "
                + (disallow ? "disallowed" : "allowed") + " in " + dimension + "."), true);
        return 1;
    }

    private static int setView(CommandContext<CommandSourceStack> context, ServerCameraController camera)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        boolean enabled = BoolArgumentType.getBool(context, "enabled");
        int updated = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            if (camera.setView(player, enabled)) {
                updated++;
            } else {
                source.sendFailure(Component.literal("Could not " + (enabled ? "enable" : "disable")
                        + " isometric view for " + player.getScoreboardName() + "."));
            }
        }
        if (updated > 0) {
            int count = updated;
            source.sendSuccess(() -> Component.literal("Isometric view " + (enabled ? "enabled" : "disabled")
                    + " for " + count + " player(s)."), true);
        }
        return updated;
    }
}
