package dev.veryue.isometricview.config;

import com.google.gson.*;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.*;
import java.util.List;

public class FabricServerCameraConfig implements ServerCameraConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Codec<List<ResourceLocation>> CODEC =
            ResourceLocation.CODEC.listOf().fieldOf(DISALLOWED_DIMENSIONS_KEY).codec();

    private final Path file;
    private volatile List<ResourceLocation> dimensions = List.of();

    public FabricServerCameraConfig(Path file) {
        this.file = file;
    }

    public void load() {
        try {
            try (Reader reader = Files.newBufferedReader(file)) {
                dimensions = CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                        .getOrThrow().stream().distinct().toList();
            } catch (NoSuchFileException exception) {
                saveDisallowedDimensions(List.of());
            }
        } catch (IOException | JsonParseException | IllegalStateException exception) {
            throw new IllegalStateException("Could not load the IsometricVUEs server config at " + file, exception);
        }
    }

    @Override
    public List<ResourceLocation> disallowedDimensions() {
        return dimensions;
    }

    @Override
    public void saveDisallowedDimensions(List<ResourceLocation> dimensions) throws IOException {
        JsonElement json = CODEC.encodeStart(JsonOps.INSTANCE, dimensions).getOrThrow();
        Files.createDirectories(file.getParent());
        Path temporaryFile = Files.createTempFile(file.getParent(), "isometricvues-server-", ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temporaryFile)) {
                writer.write(GSON.toJson(json));
                writer.write(System.lineSeparator());
            }
            try {
                Files.move(temporaryFile, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            }
            this.dimensions = dimensions.stream().toList();
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }
}
