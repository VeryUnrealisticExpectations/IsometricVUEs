package dev.veryue.isometricview.config;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.slf4j.Logger;

public class IsometricConfig {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final OptionInstance.IntRange FOV_RANGE = new OptionInstance.IntRange(20, 70);
    private static final OptionInstance.IntRange DISTANCE_RANGE = new OptionInstance.IntRange(8, 40);
    private static final String FOV_KEY = "fov";
    private static final String DISTANCE_KEY = "distance";

    private static IsometricConfig instance;

    private final Path file;
    private final OptionInstance<Integer> fov;
    private final OptionInstance<Integer> distance;
    private boolean dirty;

    public IsometricConfig(Path file) {
        this.file = file.toAbsolutePath();
        Properties properties = load(this.file);
        fov = new OptionInstance<>(
                "options.isometricvues.fov",
                OptionInstance.noTooltip(),
                (label, value) -> Options.genericValueLabel(label, Component.translatable("options.isometricvues.degrees", value)),
                FOV_RANGE,
                readInt(properties, FOV_KEY, 35, FOV_RANGE),
                value -> markChanged()
        );
        distance = new OptionInstance<>(
                "options.isometricvues.distance",
                OptionInstance.noTooltip(),
                (label, value) -> Options.genericValueLabel(label, Component.translatable("options.isometricvues.blocks", value)),
                DISTANCE_RANGE,
                readInt(properties, DISTANCE_KEY, 20, DISTANCE_RANGE),
                value -> markChanged()
        );
    }

    public static IsometricConfig get() {
        if (instance == null) {
            Path directory = Minecraft.getInstance().gameDirectory.toPath().resolve("config");
            instance = new IsometricConfig(directory.resolve("isometricvues.properties"));
        }
        return instance;
    }

    public OptionInstance<Integer> fov() {
        return fov;
    }

    public OptionInstance<Integer> distance() {
        return distance;
    }

    public void save() {
        if (!dirty) {
            return;
        }

        Properties properties = new Properties();
        properties.setProperty(FOV_KEY, fov.get().toString());
        properties.setProperty(DISTANCE_KEY, distance.get().toString());
        try {
            Files.createDirectories(file.getParent());
            Path temporaryFile = Files.createTempFile(file.getParent(), "isometricvues-", ".tmp");
            try {
                try (Writer writer = Files.newBufferedWriter(temporaryFile)) {
                    properties.store(writer, null);
                }
                try {
                    Files.move(temporaryFile, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException exception) {
                    Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
                }
                dirty = false;
            } finally {
                Files.deleteIfExists(temporaryFile);
            }
        } catch (IOException exception) {
            LOGGER.warn("Could not save IsometricVUEs settings to {}", file, exception);
        }
    }

    private void markChanged() {
        dirty = true;
        Minecraft client = Minecraft.getInstance();
        if (client.level != null) {
            client.levelRenderer.needsUpdate();
        }
    }

    private static Properties load(Path file) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) {
            properties.load(reader);
        } catch (NoSuchFileException exception) {
            return properties;
        } catch (IOException | IllegalArgumentException exception) {
            LOGGER.warn("Could not load IsometricVUEs settings from {}", file, exception);
            properties.clear();
        }
        return properties;
    }

    private static int readInt(Properties properties, String key, int fallback, OptionInstance.IntRange range) {
        String value = properties.getProperty(key);
        if (value != null) {
            try {
                return Mth.clamp(Integer.parseInt(value.strip()), range.minInclusive(), range.maxInclusive());
            } catch (NumberFormatException exception) {
                LOGGER.warn("Invalid IsometricVUEs setting {}: {}", key, value);
            }
        }
        return fallback;
    }
}
