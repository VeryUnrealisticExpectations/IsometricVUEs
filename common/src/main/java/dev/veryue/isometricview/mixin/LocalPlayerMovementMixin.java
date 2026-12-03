package dev.veryue.isometricview.mixin;

import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMovementMixin {

    @Redirect(
            method = "hasEnoughImpulseToStartSprinting",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/player/Input;forwardImpulse:F")
    )
    private float isometricvues$readSprintImpulse(Input input) {
        LocalPlayer player = (LocalPlayer)(Object)this;
        return IsometricCamera.canSprintInAnyDirection(player)
                ? IsometricCamera.sprintImpulse(input)
                : input.forwardImpulse;
    }

    @Redirect(
            method = {"aiStep", "hasEnoughImpulseToStartSprinting"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/Input;hasForwardImpulse()Z"),
            require = 2
    )
    private boolean isometricvues$hasSprintInput(Input input) {
        LocalPlayer player = (LocalPlayer)(Object)this;
        return IsometricCamera.canSprintInAnyDirection(player)
                ? IsometricCamera.sprintImpulse(input) > 1.0E-5F
                : input.hasForwardImpulse();
    }

    @Redirect(
            method = "updateAutoJump",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getYRot()F")
    )
    private float isometricvues$useScreenAutoJumpYaw(LocalPlayer player) {
        return IsometricCamera.movementYaw(player, player.getYRot());
    }

    @Redirect(
            method = "updateAutoJump",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getForward()Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 isometricvues$useScreenAutoJumpDirection(LocalPlayer player) {
        return IsometricCamera.controlsPlayerMovement(player)
                ? Vec3.directionFromRotation(0.0F, IsometricCamera.YAW)
                : player.getForward();
    }
}
