package dev.veryue.isometricview.mixin;

import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Player.class)
public abstract class PlayerMovementMixin {

    @Redirect(
            method = "travel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getLookAngle()Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 isometricvues$keepSwimmingLevel(Player player) {
        return IsometricCamera.controlsPlayerMovement(player)
                ? Vec3.directionFromRotation(0.0F, IsometricCamera.YAW)
                : player.getLookAngle();
    }
}
