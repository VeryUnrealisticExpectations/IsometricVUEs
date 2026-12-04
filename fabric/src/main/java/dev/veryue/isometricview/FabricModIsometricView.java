package dev.veryue.isometricview;

import dev.veryue.isometricview.config.IsometricConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;

public class FabricModIsometricView extends ModIsometricView implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(IsometricCamera.TOGGLE_KEY);
        KeyBindingHelper.registerKeyBinding(IsometricCamera.ROTATE_LEFT_KEY);
        KeyBindingHelper.registerKeyBinding(IsometricCamera.ROTATE_RIGHT_KEY);
        KeyBindingHelper.registerKeyBinding(IsometricCamera.ZOOM_KEY);
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> KeyMapping.resetMapping());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> IsometricConfig.saveIfLoaded());
        ClientTickEvents.START_CLIENT_TICK.register(IsometricCamera::handleInput);
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            IsometricCamera.requestScreenZoomUpdate();
            ScreenEvents.remove(screen).register(removed -> IsometricCamera.requestScreenZoomUpdate());
        });
    }
}
