package dev.veryue.isometricview.mixin;

import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @ModifyArgs(
            method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V")
    )
    private void isometricvues$setCameraAngle(Args angles) {
        if (IsometricCamera.isActive()) {
            angles.setAll(IsometricCamera.updateCamera(), IsometricCamera.pitch());
        }
    }

    @ModifyArg(
            method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F")
    )
    private float isometricvues$setCameraDistance(float distance) {
        return IsometricCamera.isActive() ? distance * (IsometricCamera.distance() / 4.0F) : distance;
    }
}
