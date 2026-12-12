package dev.veryue.isometricview;

import dev.veryue.isometricview.config.FabricServerCameraConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

public class FabricServerIsometricView implements ModInitializer {
    private final FabricServerCameraConfig config = new FabricServerCameraConfig(
            FabricLoader.getInstance().getConfigDir().resolve("isometricvues-server.json")
    );
    private final ServerCameraController camera = new ServerCameraController(config, this::sendView);

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(CameraViewRequestPayload.TYPE, CameraViewRequestPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CameraViewStatePayload.TYPE, CameraViewStatePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CameraViewRequestPayload.TYPE, (payload, context) ->
                camera.handleRequest(context.player(), payload));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> config.load());
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) ->
                CameraPolicyCommands.register(dispatcher, config, camera));
    }

    private boolean sendView(ServerPlayer player, CameraViewStatePayload payload) {
        if (!ServerPlayNetworking.canSend(player, CameraViewStatePayload.TYPE)) {
            return false;
        }
        ServerPlayNetworking.send(player, payload);
        return true;
    }
}
