package dev.veryue.isometricview.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.veryue.isometricview.IsometricCamera;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {

    @Shadow
    @Final
    private static Map<String, KeyMapping> ALL;
    @Shadow
    @Final
    private static Map<InputConstants.Key, KeyMapping> MAP;

    @Inject(method = "resetMapping", at = @At("RETURN"))
    private static void isometricvues$keepSharedAction(CallbackInfo callback) {
        KeyMapping zoom = IsometricCamera.ZOOM_KEY;
        InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(zoom);
        if (zoom.isUnbound() || MAP.get(key) != zoom) {
            return;
        }

        // Vanilla only dispatches one action for a key, so gonna let the zoom mod share it
        for (KeyMapping mapping : ALL.values()) {
            if (mapping != zoom && key.equals(KeyBindingHelper.getBoundKeyOf(mapping))) {
                MAP.put(key, mapping);
            }
        }
    }

    @Inject(method = "set", at = @At("RETURN"))
    private static void isometricvues$trackSharedZoomKey(InputConstants.Key key, boolean held, CallbackInfo callback) {
        KeyMapping zoom = IsometricCamera.ZOOM_KEY;
        if (!zoom.isUnbound() && key.equals(KeyBindingHelper.getBoundKeyOf(zoom))) {
            zoom.setDown(held);
        }
    }
}
