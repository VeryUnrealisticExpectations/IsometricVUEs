package dev.veryue.isometricview.config;

import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

public class IsometricConfigScreen extends OptionsSubScreen {

    public static final Component TITLE = Component.translatable("options.isometricvues.title");

    private final IsometricConfig config = IsometricConfig.get();

    public IsometricConfigScreen(Screen lastScreen, Options options) {
        super(lastScreen, options, TITLE);
    }

    @Override
    protected void addOptions() {
        list.addBig(config.fov());
        list.addBig(config.distance());
        list.addBig(config.fullZoomDistance());
        list.addBig(config.zoomOnScreens());
    }

    @Override
    public void removed() {
        config.save();
        super.removed();
    }
}
