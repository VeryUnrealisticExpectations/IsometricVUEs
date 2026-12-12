package dev.veryue.isometricview.config;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import dev.veryue.isometricview.IsometricCamera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.*;
import java.util.Properties;

public class IsometricConfig {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final OptionInstance.IntRange FOV_RANGE = new OptionInstance.IntRange(20, 70);
    private static final OptionInstance.IntRange DISTANCE_RANGE = new OptionInstance.IntRange(8, 40);
    private static final OptionInstance.IntRange ZOOM_DISTANCE_RANGE = new OptionInstance.IntRange(0, DISTANCE_RANGE.maxInclusive() - 1);
    private static final OptionInstance.IntRange CAMERA_ROTATION_RANGE = new OptionInstance.IntRange(0, 3);
    private static final String FOV_KEY = "fov";
    private static final String DISTANCE_KEY = "distance";
    private static final String FULL_ZOOM_DISTANCE_KEY = "fullZoomDistance";
    private static final String ZOOM_ON_SCREENS_KEY = "zoomOnScreens";
    private static final String CAMERA_ROTATION_KEY = "cameraQuarterTurns";
    private static final String LEGACY_ZOOM_KEY = "zoomKey";

    private static IsometricConfig instance;

    private final Path file;
    private final OptionInstance<Integer> fov;
    private final OptionInstance<Integer> distance;
    private final OptionInstance<Integer> fullZoomDistance;
    private final OptionInstance<Boolean> zoomOnScreens;
    private int cameraQuarterTurns;
    private String legacyZoomKey;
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
        int savedZoomDistance = readInt(properties, FULL_ZOOM_DISTANCE_KEY, 0, ZOOM_DISTANCE_RANGE);
        fullZoomDistance = new OptionInstance<>(
                "options.isometricvues.full_zoom_distance",
                OptionInstance.cachedConstantTooltip(Component.translatable("options.isometricvues.full_zoom_distance.tooltip")),
                (label, value) -> Options.genericValueLabel(label, value == 0
                        ? Component.translatable("options.isometricvues.zoom_auto")
                        : Component.translatable("options.isometricvues.blocks", value)),
                new OptionInstance.IntRange(0, ZOOM_DISTANCE_RANGE.maxInclusive() - 1)
                        .xmap(step -> step == 0 ? 0 : step + 1, blocks -> blocks == 0 ? 0 : blocks - 1, true),
                savedZoomDistance == 1 ? 2 : savedZoomDistance,
                value -> markChanged()
        );
        zoomOnScreens = OptionInstance.createBoolean(
                "options.isometricvues.zoom_on_screens",
                OptionInstance.cachedConstantTooltip(Component.translatable("options.isometricvues.zoom_on_screens.tooltip")),
                !"false".equalsIgnoreCase(properties.getProperty(ZOOM_ON_SCREENS_KEY, "true").strip()),
                value -> {
                    markChanged();
                    IsometricCamera.requestScreenZoomUpdate();
                }
        );
        cameraQuarterTurns = readInt(properties, CAMERA_ROTATION_KEY, 0, CAMERA_ROTATION_RANGE);
        legacyZoomKey = properties.getProperty(LEGACY_ZOOM_KEY);
    }

    public static IsometricConfig get() {
        if (instance == null) {
            Path directory = Minecraft.getInstance().gameDirectory.toPath().resolve("config");
            instance = new IsometricConfig(directory.resolve("isometricvues.properties"));
        }
        return instance;
    }

    public static void saveIfLoaded() {
        if (instance != null) {
            instance.save();
        }
    }

    public OptionInstance<Integer> fov() {
        return fov;
    }

    public OptionInstance<Integer> distance() {
        return distance;
    }

    public OptionInstance<Integer> fullZoomDistance() {
        return fullZoomDistance;
    }

    public OptionInstance<Boolean> zoomOnScreens() {
        return zoomOnScreens;
    }

    public int cameraQuarterTurns() {
        return cameraQuarterTurns;
    }

    public void setCameraRotation(int quarterTurns) {
        int rotation = Math.floorMod(quarterTurns, CAMERA_ROTATION_RANGE.maxInclusive() + 1);
        if (cameraQuarterTurns != rotation) {
            cameraQuarterTurns = rotation;
            dirty = true;
        }
    }

    public void migrateZoomKey(Options options, KeyMapping mapping) {
        if (legacyZoomKey == null) {
            return;
        }
        if (mapping.isDefault()) {
            try {
                InputConstants.Key key = InputConstants.getKey(legacyZoomKey);
                if (!key.equals(mapping.getDefaultKey())) {
                    mapping.setKey(key);
                    options.save();
                    KeyMapping.resetMapping();
                }
            } catch (IllegalArgumentException exception) {
                LOGGER.warn("Invalid IsometricVUEs zoom key: {}", legacyZoomKey);
            }
        }
        legacyZoomKey = null;
        dirty = true;
        save();
    }

    public void save() {
        if (!dirty) {
            return;
        }

        Properties properties = new Properties();
        properties.setProperty(FOV_KEY, fov.get().toString());
        properties.setProperty(DISTANCE_KEY, distance.get().toString());
        properties.setProperty(FULL_ZOOM_DISTANCE_KEY, fullZoomDistance.get().toString());
        properties.setProperty(ZOOM_ON_SCREENS_KEY, zoomOnScreens.get().toString());
        properties.setProperty(CAMERA_ROTATION_KEY, Integer.toString(cameraQuarterTurns));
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
