package dev.veryue.isometricview.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Unique
    private static final int OUT_OF_REACH_OUTLINE_COLOR = 0xD9FF0000;
    @Unique
    private static final int BLOCK_IN_REACH_OUTLINE_COLOR = 0xD900FF00;
    @Unique
    private static final int OCCLUDED_BLOCK_OUTLINE_COLOR = 0xD9808080;
    @Unique private static final float INTERACTION_FACE_ALPHA = 0.08F;
    @Unique private static final double INTERACTION_FACE_OFFSET = 0.002;

    @Shadow @Final private Minecraft minecraft;

    @ModifyExpressionValue(
            method = "extractBlockOutline",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;hitResult:Lnet/minecraft/world/phys/HitResult;"))
    private HitResult isometricvues$useCursorBlockForOutline(HitResult interactionHit) {
        BlockHitResult target = IsometricCamera.getCursorBlockTarget(minecraft);
        return target != null ? target : interactionHit;
    }

    @ModifyArg(
            method = "renderBlockOutline",
            at = @At(value = "INVOKE", ordinal = 1,
                    target = "Lnet/minecraft/client/renderer/LevelRenderer;renderHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;DDDLnet/minecraft/client/renderer/state/level/BlockOutlineRenderState;IF)V"),
            index = 6)
    private int isometricvues$colorBlockOutline(int color) {
        BlockHitResult target = IsometricCamera.getCursorBlockTarget(minecraft);
        if (target == null) {
            return color;
        }
        if (IsometricCamera.isCursorBlockOccluded()) {
            return OCCLUDED_BLOCK_OUTLINE_COLOR;
        }
        return IsometricCamera.isSameBlock(target, minecraft.hitResult)
                ? BLOCK_IN_REACH_OUTLINE_COLOR : OUT_OF_REACH_OUTLINE_COLOR;
    }

    @Inject(method = "renderBlockOutline", at = @At("TAIL"))
    private void isometricvues$tintInteractionFace(MultiBufferSource.BufferSource buffers, PoseStack pose,
                                                   boolean translucent, LevelRenderState level, CallbackInfo callback) {
        BlockOutlineRenderState state = level.blockOutlineRenderState;
        if (state == null || state.isTranslucent() != translucent || !(minecraft.hitResult instanceof BlockHitResult hit)) {
            return;
        }

        BlockHitResult target = IsometricCamera.getCursorBlockTarget(minecraft);
        if (target == null || !IsometricCamera.isSameBlock(target, hit) || !state.pos().equals(hit.getBlockPos())) {
            return;
        }

        VoxelShape shape = state.shape();
        if (shape.isEmpty()) {
            return;
        }

        Direction face = hit.getDirection();
        Direction.Axis axis = face.getAxis();
        boolean positive = face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        BlockPos pos = hit.getBlockPos();
        double hitPlane = hit.getLocation().get(axis) - axis.choose(pos.getX(), pos.getY(), pos.getZ());
        List<AABB> boxes = shape.toAabbs();
        // Interaction shapes can override the direction while keeping the selection shape's hit location.
        double facePlane = 0.0;
        double nearestDistance = Double.POSITIVE_INFINITY;
        for (AABB box : boxes) {
            double plane = positive ? box.max(axis) : box.min(axis);
            double distance = Math.abs(plane - hitPlane);
            if (distance < nearestDistance) {
                facePlane = plane;
                nearestDistance = distance;
            }
        }

        RenderType layer = RenderTypes.debugQuads();
        VertexConsumer buffer = buffers.getBuffer(layer);
        Vec3 camera = level.cameraRenderState.pos;
        double x = pos.getX() - camera.x + face.getStepX() * INTERACTION_FACE_OFFSET;
        double y = pos.getY() - camera.y + face.getStepY() * INTERACTION_FACE_OFFSET;
        double z = pos.getZ() - camera.z + face.getStepZ() * INTERACTION_FACE_OFFSET;
        FaceInfo info = FaceInfo.fromFacing(face);
        for (AABB box : boxes) {
            double plane = positive ? box.max(axis) : box.min(axis);
            if (plane == facePlane) {
                Vector3f min = new Vector3f((float) (x + box.minX), (float) (y + box.minY), (float) (z + box.minZ));
                Vector3f max = new Vector3f((float) (x + box.maxX), (float) (y + box.maxY), (float) (z + box.maxZ));
                for (int i = 0; i < 4; i++) {
                    buffer.addVertex(pose.last(), info.getVertexInfo(i).select(min, max))
                            .setColor(0.0F, 1.0F, 0.0F, INTERACTION_FACE_ALPHA);
                }
            }
        }
        buffers.endBatch(layer);
    }
}
