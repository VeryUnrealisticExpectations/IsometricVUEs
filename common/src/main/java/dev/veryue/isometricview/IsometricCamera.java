package dev.veryue.isometricview;

import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public class IsometricCamera {

    public static final KeyMapping TOGGLE_KEY = new KeyMapping(
            "key.isometricvues.toggle_view", GLFW.GLFW_KEY_J, "key.categories.isometricvues"
    );
    public static final float YAW = 45.0F;
    public static final float PITCH = 35.264F;

    private static CameraType previousCameraType;

    public static boolean isActive() {
        return previousCameraType != null;
    }

    public static void handleInput(Minecraft client) {
        if (client.player == null || client.screen != null || client.getOverlay() != null) {
            return;
        }

        boolean wasActive = isActive();
        while (TOGGLE_KEY.consumeClick()) {
            toggle(client);
        }

        if (wasActive || isActive()) {
            while (client.options.keyTogglePerspective.consumeClick()) {
                // Discard queued presses before vanilla handles the perspective key this tick.
            }
        }
    }

    private static void toggle(Minecraft client) {
        CameraType currentCameraType = client.options.getCameraType();
        CameraType nextCameraType;
        if (isActive()) {
            nextCameraType = previousCameraType;
            previousCameraType = null;
        } else {
            previousCameraType = currentCameraType;
            nextCameraType = CameraType.THIRD_PERSON_BACK;
        }

        client.options.setCameraType(nextCameraType);
        if (currentCameraType.isFirstPerson() != nextCameraType.isFirstPerson()) {
            client.gameRenderer.checkEntityPostEffect(nextCameraType.isFirstPerson() ? client.getCameraEntity() : null);
        }
        client.levelRenderer.needsUpdate();
    }
}
