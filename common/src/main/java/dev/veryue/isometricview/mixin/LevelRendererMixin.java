package dev.veryue.isometricview.mixin;

import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Unique private static final int OUT_OF_REACH_OUTLINE_COLOR = 0xFF0000;
    @Unique private static final int BLOCK_IN_REACH_OUTLINE_COLOR = 0x00FF00;
    @Unique private static final int ENTITY_IN_REACH_OUTLINE_COLOR = 0xFF8080;

    @Shadow @Final private Minecraft minecraft;

    @ModifyVariable(method = "renderLevel", at = @At("STORE"), ordinal = 0)
    private HitResult isometricvues$useCursorBlockForOutline(HitResult interactionHit) {
        BlockHitResult target = IsometricCamera.getCursorBlockTarget(minecraft);
        return target != null ? target : interactionHit;
    }

    @ModifyArgs(
            method = "renderHitOutline",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderShape(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/phys/shapes/VoxelShape;DDDFFFF)V"))
    private void isometricvues$colorOutlineByReach(Args args) {
        BlockHitResult target = IsometricCamera.getCursorBlockTarget(minecraft);
        if (target != null) {
            boolean reachable = IsometricCamera.isSameBlock(target, minecraft.hitResult);
            int color = reachable ? BLOCK_IN_REACH_OUTLINE_COLOR : OUT_OF_REACH_OUTLINE_COLOR;
            args.set(6, FastColor.ARGB32.red(color) / 255.0F);
            args.set(7, FastColor.ARGB32.green(color) / 255.0F);
            args.set(8, FastColor.ARGB32.blue(color) / 255.0F);
            args.set(9, 0.85F);
        }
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
