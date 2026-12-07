package dev.veryue.isometricview.config;

import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.List;

public interface ServerCameraConfig {
    String DISALLOWED_DIMENSIONS_KEY = "disallowedDimensions";

    List<ResourceLocation> disallowedDimensions();

    void saveDisallowedDimensions(List<ResourceLocation> dimensions) throws IOException;
}
