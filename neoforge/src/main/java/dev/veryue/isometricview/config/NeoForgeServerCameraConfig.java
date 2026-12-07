package dev.veryue.isometricview.config;

import com.electronwill.nightconfig.core.io.WritingException;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.io.IOException;
import java.util.List;

public class NeoForgeServerCameraConfig implements ServerCameraConfig {
    private final ModConfigSpec spec;
    private final ModConfigSpec.ConfigValue<List<? extends String>> dimensions;

    public NeoForgeServerCameraConfig() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        dimensions = builder.comment("Dimensions where the isometric camera is disabled, such as minecraft:the_nether.")
                .defineListAllowEmpty(DISALLOWED_DIMENSIONS_KEY, List.of(), () -> "minecraft:overworld",
                        entry -> entry instanceof String name && ResourceLocation.tryParse(name) != null);
        spec = builder.build();
    }

    public ModConfigSpec spec() {
        return spec;
    }

    @Override
    public List<ResourceLocation> disallowedDimensions() {
        return dimensions.get().stream().map(ResourceLocation::parse).distinct().toList();
    }

    @Override
    public void saveDisallowedDimensions(List<ResourceLocation> dimensions) throws IOException {
        List<? extends String> previous = this.dimensions.get();
        this.dimensions.set(dimensions.stream().map(ResourceLocation::toString).toList());
        try {
            this.dimensions.save();
        } catch (WritingException exception) {
            this.dimensions.set(previous);
            throw new IOException(exception);
        }
    }
}
