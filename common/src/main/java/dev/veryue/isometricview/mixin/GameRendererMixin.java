package dev.veryue.isometricview.mixin;

import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Shadow @Final private Minecraft minecraft;
    @Shadow
    @Final
    private Camera mainCamera;
    @Shadow private boolean renderBlockOutline;

    @Inject(method = "update", at = @At("RETURN"))
    private void isometricvues$captureView(CallbackInfo callback) {
        if (IsometricCamera.controlsPlayerLook(minecraft) && !mainCamera.isPanoramicMode()) {
            IsometricCamera.captureView(minecraft.level, mainCamera);
        }
    }

    @Inject(method = "shouldRenderBlockOutline", at = @At("HEAD"), cancellable = true)
    private void isometricvues$showCursorOutline(CallbackInfoReturnable<Boolean> callback) {
        if (IsometricCamera.controlsPlayerLook(minecraft) && !mainCamera.isPanoramicMode()) {
            callback.setReturnValue(renderBlockOutline && !minecraft.options.hideGui);
        }
    }
}
