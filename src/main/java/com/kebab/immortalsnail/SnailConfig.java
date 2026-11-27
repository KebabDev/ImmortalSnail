package com.kebab.immortalsnail;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

public final class SnailConfig {
    public enum Mode { GLOBAL, PER_PLAYER }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("immortalsnail.properties");
    private static Mode mode = Mode.GLOBAL;

    private SnailConfig() { }

    public static void load() {
        if (!Files.exists(FILE)) {
            save();
            return;
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            properties.load(reader);
            mode = "per_player".equals(properties.getProperty("mode", "global").toLowerCase(Locale.ROOT))
                    ? Mode.PER_PLAYER : Mode.GLOBAL;
        } catch (IOException exception) {
            System.err.println("[Immortal Snail] Could not read config: " + exception.getMessage());
        }
    }

    public static Mode getMode() {
        return mode;
    }

    public static void setMode(Mode newMode) {
        mode = newMode;
        save();
    }

    private static void save() {
        Properties properties = new Properties();
        properties.setProperty("mode", mode == Mode.PER_PLAYER ? "per_player" : "global");
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                properties.store(writer, "Immortal Snail settings");
            }
        } catch (IOException exception) {
            System.err.println("[Immortal Snail] Could not save config: " + exception.getMessage());
        }
    }
}
