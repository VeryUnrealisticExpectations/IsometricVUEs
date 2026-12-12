package dev.veryue.isometricview;

import dev.veryue.isometricview.config.ServerCameraConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.function.BiPredicate;

public class ServerCameraController {
    private final ServerCameraConfig config;
    private final BiPredicate<ServerPlayer, CameraViewStatePayload> sendState;

    public ServerCameraController(ServerCameraConfig config, BiPredicate<ServerPlayer, CameraViewStatePayload> sendState) {
        this.config = config;
        this.sendState = sendState;
    }

    public void handleRequest(ServerPlayer player, CameraViewRequestPayload request) {
        if (request.requestId() != CameraViewStatePayload.SERVER_UPDATE) {
            Identifier dimension = player.level().dimension().identifier();
            sendState.test(player, new CameraViewStatePayload(dimension, isAllowed(dimension), request.requestId()));
        }
    }

    public boolean setView(ServerPlayer player, boolean enabled) {
        Identifier dimension = player.level().dimension().identifier();
        return (!enabled || isAllowed(dimension))
                && sendState.test(player, new CameraViewStatePayload(dimension, enabled, CameraViewStatePayload.SERVER_UPDATE));
    }

    public void disableDisallowedViews(MinecraftServer server) {
        List<Identifier> disallowed = config.disallowedDimensions();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (disallowed.contains(player.level().dimension().identifier())) {
                setView(player, false);
            }
        }
    }

    private boolean isAllowed(Identifier dimension) {
        return !config.disallowedDimensions().contains(dimension);
    }
}
