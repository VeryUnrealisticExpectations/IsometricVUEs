package dev.veryue.isometricview;

import dev.veryue.isometricview.config.IsometricConfig;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

@Mod(value = "isometricvues", dist = Dist.CLIENT)
public class NeoForgeModIsometricView extends ModIsometricView {

    public NeoForgeModIsometricView(IEventBus modBus) {
        modBus.addListener(this::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> IsometricCamera.handleInput(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener((GameShuttingDownEvent event) -> IsometricConfig.saveIfLoaded());
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening event) -> IsometricCamera.requestScreenZoomUpdate());
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Closing event) -> IsometricCamera.requestScreenZoomUpdate());
        NeoForge.EVENT_BUS.addListener(this::setCameraAngle);
        NeoForge.EVENT_BUS.addListener(this::setCameraDistance);
    }

    private void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(IsometricCamera.TOGGLE_KEY);
        event.register(IsometricCamera.ROTATE_LEFT_KEY);
        event.register(IsometricCamera.ROTATE_RIGHT_KEY);
        event.register(IsometricCamera.ZOOM_KEY);
    }

    private void setCameraAngle(ViewportEvent.ComputeCameraAngles event) {
        if (IsometricCamera.isActive()) {
            event.setYaw(IsometricCamera.updateCamera());
            event.setPitch(IsometricCamera.pitch());
        }
    }

    private void setCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (IsometricCamera.isActive()) {
            event.setDistance(IsometricCamera.distance());
        }
    }
}
