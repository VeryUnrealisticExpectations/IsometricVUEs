package dev.veryue.isometricview.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.List;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Unique private static final int OUT_OF_REACH_OUTLINE_COLOR = 0xFF0000;
    @Unique private static final int BLOCK_IN_REACH_OUTLINE_COLOR = 0x00FF00;
    @Unique
    private static final int OCCLUDED_BLOCK_OUTLINE_COLOR = 0x808080;
    @Unique private static final int ENTITY_IN_REACH_OUTLINE_COLOR = 0xFF8080;
    @Unique private static final float INTERACTION_FACE_ALPHA = 0.08F;
    @Unique private static final double INTERACTION_FACE_OFFSET = 0.002;

    @Shadow @Final private Minecraft minecraft;

    @ModifyVariable(method = "renderLevel", at = @At("STORE"), ordinal = 0)
    private HitResult isometricvues$useCursorBlockForOutline(HitResult interactionHit) {
        BlockHitResult target = IsometricCamera.getCursorBlockTarget(minecraft);
        return target != null ? target : interactionHit;
    }

    @ModifyArgs(
            method = "renderHitOutline",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderShape(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/phys/shapes/VoxelShape;DDDFFFF)V"))
    private void isometricvues$colorBlockOutline(Args args) {
        BlockHitResult target = IsometricCamera.getCursorBlockTarget(minecraft);
        if (target != null) {
            HitResult interactionHit = minecraft.hitResult;
            int color = OUT_OF_REACH_OUTLINE_COLOR;
            if (IsometricCamera.isCursorBlockOccluded()) {
                color = OCCLUDED_BLOCK_OUTLINE_COLOR;
            } else if (IsometricCamera.isSameBlock(target, interactionHit)) {
                color = BLOCK_IN_REACH_OUTLINE_COLOR;
            }
            args.set(6, FastColor.ARGB32.red(color) / 255.0F);
            args.set(7, FastColor.ARGB32.green(color) / 255.0F);
            args.set(8, FastColor.ARGB32.blue(color) / 255.0F);
            args.set(9, 0.85F);
            if (color == BLOCK_IN_REACH_OUTLINE_COLOR && interactionHit instanceof BlockHitResult blockHit) {
                isometricvues$tintInteractionFace(args.get(0), args.get(2), blockHit, args.get(3), args.get(4), args.get(5));
            }
        }
    }

    @Unique
    private void isometricvues$tintInteractionFace(PoseStack pose, VoxelShape shape, BlockHitResult hit,
                                                  double x, double y, double z) {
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

        RenderType layer = RenderType.debugStructureQuads();
        BufferBuilder buffer = Tesselator.getInstance().begin(layer.mode(), layer.format());
        x += face.getStepX() * INTERACTION_FACE_OFFSET;
        y += face.getStepY() * INTERACTION_FACE_OFFSET;
        z += face.getStepZ() * INTERACTION_FACE_OFFSET;
        for (AABB box : boxes) {
            double plane = positive ? box.max(axis) : box.min(axis);
            if (plane == facePlane) {
                LevelRenderer.renderFace(pose, buffer, face,
                        (float)(x + box.minX), (float)(y + box.minY), (float)(z + box.minZ),
                        (float)(x + box.maxX), (float)(y + box.maxY), (float)(z + box.maxZ),
                        0.0F, 1.0F, 0.0F, INTERACTION_FACE_ALPHA);
            }
        }
        layer.draw(buffer.buildOrThrow());
    }

    @Redirect(
            method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;shouldEntityAppearGlowing(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean isometricvues$outlineCursorEntity(Minecraft client, Entity entity, DeltaTracker deltaTracker,
                                                       boolean renderBlockOutline) {
        return (renderBlockOutline && IsometricCamera.isCursorEntity(client, entity))
                || client.shouldEntityAppearGlowing(entity);
    }

    @Redirect(
            method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getTeamColor()I"))
    private int isometricvues$colorEntityOutlineByReach(Entity entity, DeltaTracker deltaTracker,
                                                       boolean renderBlockOutline) {
        if (renderBlockOutline && IsometricCamera.isCursorEntity(minecraft, entity)) {
            boolean reachable = minecraft.hitResult instanceof EntityHitResult hit && hit.getEntity().is(entity);
            return reachable ? ENTITY_IN_REACH_OUTLINE_COLOR : OUT_OF_REACH_OUTLINE_COLOR;
        }

        return entity.getTeamColor();
    }
}
