package dev.veryue.isometricview.config;

import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.util.List;

public interface ServerCameraConfig {
    String DISALLOWED_DIMENSIONS_KEY = "disallowedDimensions";

    List<Identifier> disallowedDimensions();

    void saveDisallowedDimensions(List<Identifier> dimensions) throws IOException;
}
