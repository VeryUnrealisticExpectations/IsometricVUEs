package dev.veryue.isometricview;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "isometricvues", dist = Dist.CLIENT)
public class NeoForgeModIsometricView extends ModIsometricView {

    public NeoForgeModIsometricView(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(IsometricCamera.TOGGLE_KEY));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> IsometricCamera.handleInput(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener(this::setCameraAngle);
        NeoForge.EVENT_BUS.addListener(this::setCameraDistance);
    }

    private void setCameraAngle(ViewportEvent.ComputeCameraAngles event) {
        if (IsometricCamera.isActive()) {
            event.setYaw(IsometricCamera.YAW);
            event.setPitch(IsometricCamera.PITCH);
        }
    }

    private void setCameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (IsometricCamera.isActive()) {
            event.setDistance(IsometricCamera.DISTANCE);
        }
    }
}
