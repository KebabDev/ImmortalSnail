package com.kebab.immortalsnail;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

public final class SnailConfig {
    public enum Mode { GLOBAL, PER_PLAYER }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("immortalsnail.properties");
    private static Mode mode = Mode.GLOBAL;
    private static double speed = 0.055;
    private static boolean breakArmor = true;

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
            speed = parseSpeed(properties.getProperty("speed"), 0.055);
            breakArmor = Boolean.parseBoolean(properties.getProperty("break_armor", "true"));
        } catch (IOException exception) {
            System.err.println("[Immortal Snail] Could not read config: " + exception.getMessage());
            return;
        }
        save();
    }

    public static Mode getMode() {
        return mode;
    }

    public static void setMode(Mode newMode) {
        mode = newMode;
        save();
    }

    /** Movement speed in blocks per tick. Values are clamped to a safe range. */
    public static double getSpeed() {
        return speed;
    }

    public static boolean shouldBreakArmor() {
        return breakArmor;
    }

    private static double parseSpeed(String value, double fallback) {
        if (value == null) return fallback;
        try {
            double parsed = Double.parseDouble(value);
            if (!Double.isFinite(parsed)) return fallback;
            return Math.max(0.01, Math.min(0.25, parsed));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(FILE)) {
                writer.write("# Immortal Snail configuration\n");
                writer.write("\n# --- Movement ---\n");
                writer.write("# Speed in blocks per tick (0.01-0.25)\n");
                writer.write("speed=" + speed + "\n");
                writer.write("\n# --- Snail behavior ---\n");
                writer.write("# global = one snail follows the nearest player; per_player = one snail per player\n");
                writer.write("mode=" + (mode == Mode.PER_PLAYER ? "per_player" : "global") + "\n");
                writer.write("\n# --- Player interaction ---\n");
                writer.write("# true = the fatal hit can break armor; false = armor stays intact\n");
                writer.write("break_armor=" + breakArmor + "\n");
            }
        } catch (IOException exception) {
            System.err.println("[Immortal Snail] Could not save config: " + exception.getMessage());
        }
    }
}
