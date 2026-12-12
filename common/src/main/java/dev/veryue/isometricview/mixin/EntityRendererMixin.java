package dev.veryue.isometricview.mixin;

import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Unique
    private static final int IN_REACH_OUTLINE_COLOR = 0xFFFF8080;
    @Unique
    private static final int OUT_OF_REACH_OUTLINE_COLOR = 0xFFFF0000;

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void isometricvues$outlineCursorEntity(Entity entity, EntityRenderState state, float partialTick,
                                                   CallbackInfo callback) {
        Minecraft client = Minecraft.getInstance();
        if (!client.options.hideGui && IsometricCamera.isCursorEntity(client, entity)) {
            boolean reachable = client.hitResult instanceof EntityHitResult hit && hit.getEntity().is(entity);
            state.outlineColor = reachable ? IN_REACH_OUTLINE_COLOR : OUT_OF_REACH_OUTLINE_COLOR;
        }
    }

    @Redirect(
            method = "shouldRender",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;shouldRender(DDD)Z")
    )
    private boolean isometricvues$checkEntityRenderDistance(Entity entity, double x, double y, double z) {
        return IsometricCamera.shouldRenderEntity(entity, x, y, z);
    }
}
