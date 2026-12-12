package dev.veryue.isometricview.mixin;

import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @Shadow @Final private Minecraft minecraft;
    @Shadow private boolean mouseGrabbed;
    @Shadow private boolean ignoreFirstMove;
    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;
    @Unique private boolean isometricvues$freeCursor;

    @ModifyArg(
            method = "grabMouse",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/InputConstants;grabOrReleaseMouse(Lcom/mojang/blaze3d/platform/Window;IDD)V"),
            index = 1)
    private int isometricvues$cursorModeOnGrab(int mode) {
        isometricvues$freeCursor = IsometricCamera.isActive();
        return isometricvues$freeCursor ? GLFW.GLFW_CURSOR_NORMAL : mode;
    }

    @Inject(method = "handleAccumulatedMovement", at = @At("HEAD"))
    private void isometricvues$syncCursorMode(CallbackInfo callback) {
        boolean freeCursor = IsometricCamera.isActive();
        if (!mouseGrabbed || !minecraft.isWindowActive() || isometricvues$freeCursor == freeCursor) {
            return;
        }

        // Keep vanilla's gameplay grab state so clicks and screen transitions still work.
        isometricvues$freeCursor = freeCursor;
        accumulatedDX = 0.0;
        accumulatedDY = 0.0;
        ignoreFirstMove = true;
        int mode = freeCursor ? GLFW.GLFW_CURSOR_NORMAL : GLFW.GLFW_CURSOR_DISABLED;
        GLFW.glfwSetInputMode(minecraft.getWindow().handle(), GLFW.GLFW_CURSOR, mode);
    }

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void isometricvues$ignoreMouseLook(double movementTime, CallbackInfo callback) {
        if (IsometricCamera.isActive()) {
            callback.cancel();
        }
    }

    // Intercept before vanilla accumulates fractional scrolls for the hotbar.
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void isometricvues$zoomCamera(long window, double horizontal, double vertical, CallbackInfo callback) {
        if (window == minecraft.getWindow().handle() && IsometricCamera.scrollZoom(minecraft, vertical)) {
            callback.cancel();
        }
    }
}
