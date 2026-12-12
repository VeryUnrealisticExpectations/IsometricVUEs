package dev.veryue.isometricview.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMovementMixin {

    @WrapMethod(method = "raycastHitResult")
    private HitResult isometricvues$pickAlongCursor(float partialTick, Entity cameraEntity, Operation<HitResult> original) {
        Minecraft client = Minecraft.getInstance();
        if (!IsometricCamera.controlsPlayerLook(client) || client.gameRenderer.getMainCamera().isPanoramicMode()) {
            return original.call(partialTick, cameraEntity);
        }

        HitResult target = IsometricCamera.aimAtCursor(client, partialTick);
        HitResult reachable = original.call(partialTick, cameraEntity);
        return IsometricCamera.keepCursorTarget(client.player, target, reachable);
    }

    @Redirect(
            method = {"aiStep", "canStartSprinting", "shouldStopRunSprinting", "shouldStopSwimSprinting"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;hasForwardImpulse()Z"),
            require = 4
    )
    private boolean isometricvues$hasSprintInput(ClientInput input) {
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
                ? IsometricCamera.movementDirection()
                : player.getForward();
    }
}
