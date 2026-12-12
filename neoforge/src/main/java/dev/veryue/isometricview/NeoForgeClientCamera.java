package dev.veryue.isometricview;

import dev.veryue.isometricview.config.IsometricConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

public class NeoForgeClientCamera {
    static void registerEvents(IEventBus modBus) {
        modBus.addListener(NeoForgeClientCamera::registerKeyMappings);
        modBus.addListener((RegisterClientPayloadHandlersEvent event) ->
                event.register(CameraViewStatePayload.TYPE, NeoForgeClientCamera::applyServerView));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) ->
                IsometricCamera.handleInput(Minecraft.getInstance(), NeoForgeClientCamera::requestView));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.Clone event) ->
                IsometricCamera.updateViewContext(Minecraft.getInstance(), NeoForgeClientCamera::requestView));
        NeoForge.EVENT_BUS.addListener((GameShuttingDownEvent event) -> IsometricConfig.saveIfLoaded());
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening event) -> IsometricCamera.requestScreenZoomUpdate());
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Closing event) -> IsometricCamera.requestScreenZoomUpdate());
        NeoForge.EVENT_BUS.addListener(NeoForgeClientCamera::setCameraAngle);
        NeoForge.EVENT_BUS.addListener(NeoForgeClientCamera::setCameraDistance);
    }

    private static void applyServerView(CameraViewStatePayload payload, IPayloadContext context) {
        IsometricCamera.applyServerView(Minecraft.getInstance(), context.connection(), payload);
    }

    private static boolean requestView(int requestId) {
        ClientPacketListener listener = Minecraft.getInstance().getConnection();
        if (listener == null || !NetworkRegistry.hasChannel(listener, CameraViewRequestPayload.TYPE.id())) {
            return false;
        }
        ClientPacketDistributor.sendToServer(new CameraViewRequestPayload(requestId));
        return true;
    }

    private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(IsometricCamera.KEY_CATEGORY);
        event.register(IsometricCamera.TOGGLE_KEY);
        event.register(IsometricCamera.ROTATE_LEFT_KEY);
        event.register(IsometricCamera.ROTATE_RIGHT_KEY);
        event.register(IsometricCamera.ZOOM_KEY);
    }

    private static void setCameraAngle(ViewportEvent.ComputeCameraAngles event) {
        if (IsometricCamera.isActive()) {
            event.setYaw(IsometricCamera.updateCamera());
            event.setPitch(IsometricCamera.pitch());
        }
    }

    private static void setCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (IsometricCamera.isActive()) {
            event.setDistance(IsometricCamera.distance());
        }
    }
}
