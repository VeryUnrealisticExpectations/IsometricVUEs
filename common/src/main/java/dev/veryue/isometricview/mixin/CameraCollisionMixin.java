package dev.veryue.isometricview.mixin;

import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraCollisionMixin {

    @Unique private static final double CAMERA_CLEARANCE = 0.2;
    @Unique private static final float MAX_EXTRA_DISTANCE = 16.0F;
    @Unique private static final float DISTANCE_STEP = 0.5F;
    @Unique private float isometricvues$shoulderOffset;

    @Shadow
    private Level level;

    @Shadow
    public abstract Vec3 position();

    @Shadow
    public abstract Vector3fc forwardVector();

    @Shadow
    public abstract Vector3fc leftVector();

    @Shadow
    public abstract boolean isPanoramicMode();

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void isometricvues$setWorldFov(CallbackInfoReturnable<Float> callback) {
        if (IsometricCamera.isActive() && !isPanoramicMode()) {
            callback.setReturnValue(IsometricCamera.verticalFov());
        }
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void isometricvues$shiftWorldFraming(CameraRenderState state, float partialTick, CallbackInfo callback) {
        isometricvues$shiftProjection(state.projectionMatrix);
    }

    @Inject(method = "createProjectionMatrixForCulling", at = @At("RETURN"))
    private void isometricvues$shiftFrustum(CallbackInfoReturnable<Matrix4f> callback) {
        isometricvues$shiftProjection(callback.getReturnValue());
    }

    @Unique
    private void isometricvues$shiftProjection(Matrix4f projection) {
        if (IsometricCamera.isActive() && !isPanoramicMode()) {
            projection.m21(projection.m21() - IsometricCamera.VERTICAL_OFFSET);
        }
    }

    @Inject(method = "getMaxZoom", at = @At("HEAD"), cancellable = true)
    private void isometricvues$keepDetachedDistance(float distance, CallbackInfoReturnable<Float> callback) {
        isometricvues$shoulderOffset = 0.0F;
        if (!IsometricCamera.isActive() || !(level instanceof ClientLevel clientLevel)) {
            return;
        }

        Vec3 anchor = position();
        Vec3 backwards = new Vec3(forwardVector()).reverse();
        float shoulderOffset = IsometricCamera.shoulderOffset();
        Vec3 right = shoulderOffset > 0.0F ? new Vec3(leftVector()).scale(-shoulderOffset) : Vec3.ZERO;
        // Only the viewpoint needs clearance. Terrain between it and the player shouldn't change the framing.
        for (float candidate = distance; candidate <= distance + MAX_EXTRA_DISTANCE; candidate += DISTANCE_STEP) {
            Vec3 viewpoint = anchor.add(backwards.scale(candidate));
            if (shoulderOffset > 0.0F && isometricvues$hasCameraClearance(clientLevel, viewpoint.add(right))) {
                isometricvues$shoulderOffset = shoulderOffset;
                callback.setReturnValue(candidate);
                return;
            }
            if (isometricvues$hasCameraClearance(clientLevel, viewpoint)) {
                callback.setReturnValue(candidate);
                return;
            }
        }
    }

    @ModifyArg(
            method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;move(FFF)V", ordinal = 0),
            index = 2
    )
    private float isometricvues$applyShoulderOffset(float horizontal) {
        return horizontal + isometricvues$shoulderOffset;
    }

    @Unique
    private boolean isometricvues$hasCameraClearance(ClientLevel level, Vec3 position) {
        AABB bounds = AABB.ofSize(position, CAMERA_CLEARANCE * 2.0, CAMERA_CLEARANCE * 2.0, CAMERA_CLEARANCE * 2.0);
        int minChunkX = SectionPos.posToSectionCoord(bounds.minX);
        int maxChunkX = SectionPos.posToSectionCoord(bounds.maxX);
        int minChunkZ = SectionPos.posToSectionCoord(bounds.minZ);
        int maxChunkZ = SectionPos.posToSectionCoord(bounds.maxZ);
        for (int x = minChunkX; x <= maxChunkX; x++) {
            for (int z = minChunkZ; z <= maxChunkZ; z++) {
                if (!level.getChunkSource().hasChunk(x, z)) {
                    return false;
                }
            }
        }
        return !level.getBlockCollisions(null, bounds).iterator().hasNext();
    }
}
