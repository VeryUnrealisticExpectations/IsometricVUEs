package dev.veryue.isometricview.mixin;

import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Shadow @Final private Minecraft minecraft;
    @Shadow private boolean panoramicMode;

    @Shadow public abstract void pick(float partialTick);

    @Shadow
    private HitResult pick(Entity entity, double blockReach, double entityReach, float partialTick) {
        throw new AssertionError();
    }

    @Shadow
    private boolean shouldRenderBlockOutline() {
        throw new AssertionError();
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void isometricvues$setWorldFov(Camera camera, float partialTick, boolean useFovSetting,
                                          CallbackInfoReturnable<Double> callback) {
        if (useFovSetting && !panoramicMode && IsometricCamera.isActive()) {
            callback.setReturnValue(IsometricCamera.VERTICAL_FOV);
        }
    }

    @Inject(method = "getProjectionMatrix", at = @At("RETURN"))
    private void isometricvues$shiftWorldFraming(double fov, CallbackInfoReturnable<Matrix4f> callback) {
        if (!panoramicMode && IsometricCamera.isActive()) {
            Matrix4f projection = callback.getReturnValue();
            // Shift the image upward without moving the camera's collision origin.
            projection.m21(projection.m21() - IsometricCamera.VERTICAL_OFFSET);
        }
    }

    @Redirect(
            method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;pick(F)V"))
    private void isometricvues$pickBeforeCameraSetup(GameRenderer renderer, float partialTick) {
        if (panoramicMode || !IsometricCamera.controlsPlayerLook(minecraft)) {
            renderer.pick(partialTick);
        }
    }

    @ModifyArgs(
            method = "renderLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;ZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"))
    private void isometricvues$pickWithWorldProjection(Args args) {
        if (!panoramicMode && IsometricCamera.controlsPlayerLook(minecraft)) {
            IsometricCamera.captureView(minecraft.level, args.get(2), args.get(5), args.get(6));
            DeltaTracker deltaTracker = args.get(0);
            pick(deltaTracker.getGameTimeDeltaPartialTick(true));
            args.set(1, shouldRenderBlockOutline());
        }
    }

    @Redirect(
            method = "pick(F)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/GameRenderer;pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;"))
    private HitResult isometricvues$pickAlongCursor(GameRenderer renderer, Entity entity, double blockReach,
                                                    double entityReach, float partialTick) {
        if (panoramicMode || !IsometricCamera.controlsPlayerLook(minecraft)) {
            return pick(entity, blockReach, entityReach, partialTick);
        }

        HitResult target = IsometricCamera.aimAtCursor(minecraft, partialTick);
        HitResult reachable = pick(entity, blockReach, entityReach, partialTick);
        return IsometricCamera.keepCursorTarget(minecraft.player, target, reachable);
    }
}
