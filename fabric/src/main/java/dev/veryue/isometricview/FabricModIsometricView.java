package dev.veryue.isometricview;

import dev.veryue.isometricview.config.IsometricConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;

public class FabricModIsometricView extends ModIsometricView implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(CameraViewStatePayload.TYPE, (payload, context) ->
                IsometricCamera.applyServerView(context.client(), context.player().connection.getConnection(), payload));
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, world) ->
                IsometricCamera.updateViewContext(client, this::requestView));
        KeyMapping.Category.register(IsometricCamera.KEY_CATEGORY.id());
        KeyMappingHelper.registerKeyMapping(IsometricCamera.TOGGLE_KEY);
        KeyMappingHelper.registerKeyMapping(IsometricCamera.ROTATE_LEFT_KEY);
        KeyMappingHelper.registerKeyMapping(IsometricCamera.ROTATE_RIGHT_KEY);
        KeyMappingHelper.registerKeyMapping(IsometricCamera.ZOOM_KEY);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> IsometricConfig.saveIfLoaded());
        ClientTickEvents.START_CLIENT_TICK.register(client -> IsometricCamera.handleInput(client, this::requestView));
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            IsometricCamera.requestScreenZoomUpdate();
            ScreenEvents.remove(screen).register(removed -> IsometricCamera.requestScreenZoomUpdate());
        });
    }

    private boolean requestView(int requestId) {
        if (!ClientPlayNetworking.canSend(CameraViewRequestPayload.TYPE)) {
            return false;
        }
        ClientPlayNetworking.send(new CameraViewRequestPayload(requestId));
        return true;
    }
}
