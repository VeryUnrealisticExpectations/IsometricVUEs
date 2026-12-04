package dev.veryue.isometricview.config;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class IsometricConfigScreen extends OptionsSubScreen {

    public static final Component TITLE = Component.translatable("options.isometricvues.title");

    private final IsometricConfig config = IsometricConfig.get();
    private Button zoomKeyButton;
    private boolean rebindingZoom;

    public IsometricConfigScreen(Screen lastScreen, Options options) {
        super(lastScreen, options, TITLE);
    }

    @Override
    protected void addOptions() {
        list.addBig(config.fov());
        list.addBig(config.distance());
        list.addBig(config.fullZoomDistance());
        zoomKeyButton = Button.builder(zoomKeyLabel(), button -> {
            rebindingZoom = true;
            button.setMessage(zoomKeyLabel());
        }).tooltip(Tooltip.create(Component.translatable("options.isometricvues.zoom_key.tooltip"))).build();
        list.addSmall(zoomKeyButton, null);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (rebindingZoom) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                finishRebindingZoom();
            } else if (key != GLFW.GLFW_KEY_UNKNOWN) {
                config.setZoomKey(InputConstants.Type.KEYSYM.getOrCreate(key));
                finishRebindingZoom();
            }
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (rebindingZoom) {
            config.setZoomKey(InputConstants.Type.MOUSE.getOrCreate(button));
            finishRebindingZoom();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    private Component zoomKeyLabel() {
        if (rebindingZoom) {
            return Component.translatable("options.isometricvues.zoom_key.rebinding");
        }
        Component keyName = config.usesDefaultZoomKey()
                ? Component.translatable("options.isometricvues.either_shift")
                : config.zoomKey().getDisplayName();
        return Options.genericValueLabel(Component.translatable("options.isometricvues.zoom_key"), keyName);
    }

    private void finishRebindingZoom() {
        rebindingZoom = false;
        zoomKeyButton.setMessage(zoomKeyLabel());
    }

    @Override
    public void removed() {
        config.save();
        super.removed();
    }
}
