package com.mystic.lib.logging;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.util.logging.Level;

/**
 * Custom logger with RGB gradient support for console output.
 * 
 * Provides:
 * - Beautiful RGB gradients in console
 * - Color-coded log levels
 * - Plugin info display formatting
 */
public class MysticLogger {

    // ANSI codes for console
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";

    // Predefined ANSI colors
    private static final String RED = "\u001B[38;2;255;85;85m";
    private static final String GREEN = "\u001B[38;2;85;255;85m";
    private static final String YELLOW = "\u001B[38;2;255;255;85m";
    private static final String CYAN = "\u001B[38;2;72;191;255m";
    private static final String WHITE = "\u001B[38;2;255;255;255m";
    private static final String GRAY = "\u001B[38;2;170;170;170m";
    private static final String DARK_GRAY = "\u001B[38;2;85;85;85m";

    // Mystic gradient colors (Blue #3E91FF -> Lavender #C3C8FF)
    private static final Color[] MYSTIC_COLORS = {
            new Color(0x3E, 0x91, 0xFF),
            new Color(0x56, 0x9B, 0xFF),
            new Color(0x6E, 0xA5, 0xFF),
            new Color(0x87, 0xAF, 0xFF),
            new Color(0x9F, 0xB9, 0xFF),
            new Color(0xC3, 0xC8, 0xFF)
    };

    private final JavaPlugin plugin;
    private final java.util.logging.Logger bukkitLogger;
    private String pluginName = "MysticLib";

    public MysticLogger(@NotNull JavaPlugin plugin) {
        this.plugin = plugin;
        this.bukkitLogger = plugin.getLogger();
        this.pluginName = plugin.getName();
    }

    /**
     * Creates a logger for a dependent plugin.
     */
    public MysticLogger(@NotNull JavaPlugin plugin, @NotNull String displayName) {
        this.plugin = plugin;
        this.bukkitLogger = plugin.getLogger();
        this.pluginName = displayName;
    }

    // =========================================================================
    // PLUGIN INFO DISPLAY
    // =========================================================================

    /**
     * Prints formatted plugin info in the startup log.
     * 
     * @param version     Plugin version
     * @param description Short description
     * @param loadTimeMs  Load time in milliseconds
     */
    public void printPluginInfo(@NotNull String version, @NotNull String description, long loadTimeMs) {
        String name = gradientText(pluginName, MYSTIC_COLORS);
        String pipe = DARK_GRAY + " | " + RESET;
        String prefix = "  " + name + pipe;

        sendConsole(prefix + WHITE + "v" + version + RESET);
        if (!description.isEmpty()) {
            sendConsole(prefix + GRAY + description + RESET);
        }
    }

    /**
     * Prints a success message with checkmark.
     */
    public void printSuccess(@NotNull String version, @NotNull String message, long loadTimeMs) {
        String name = gradientText(pluginName, MYSTIC_COLORS);
        String pipe = DARK_GRAY + " | " + RESET;
        String prefix = "  " + name + pipe;

        sendConsole(prefix + WHITE + "v" + version + RESET);
        sendConsole(prefix + GREEN + "✓ " + WHITE + message + RESET);
        sendConsole(prefix + GRAY + "Load time: " + WHITE + loadTimeMs + "ms" + RESET);
    }

    // =========================================================================
    // STANDARD LOGGING
    // =========================================================================

    public void info(@NotNull String message) {
        String name = gradientText(pluginName, MYSTIC_COLORS);
        String pipe = DARK_GRAY + " | " + RESET;
        sendConsole("  " + name + pipe + WHITE + message + RESET);
    }

    public void warn(@NotNull String message) {
        String name = gradientText(pluginName, MYSTIC_COLORS);
        String pipe = DARK_GRAY + " | " + RESET;
        sendConsole("  " + name + pipe + YELLOW + "⚠ " + message + RESET);
    }

    public void error(@NotNull String message) {
        String name = gradientText(pluginName, MYSTIC_COLORS);
        String pipe = DARK_GRAY + " | " + RESET;
        sendConsole("  " + name + pipe + RED + "✗ " + message + RESET);
    }

    public void success(@NotNull String message) {
        String name = gradientText(pluginName, MYSTIC_COLORS);
        String pipe = DARK_GRAY + " | " + RESET;
        sendConsole("  " + name + pipe + GREEN + "✓ " + WHITE + message + RESET);
    }

    public void error(@NotNull String message, @NotNull Throwable throwable) {
        error(message);
        bukkitLogger.log(Level.SEVERE, message, throwable);
    }

    public void debug(@NotNull String message) {
        bukkitLogger.fine(message);
    }

    // =========================================================================
    // GRADIENT TEXT GENERATION
    // =========================================================================

    /**
     * Creates a gradient text string for console output using ANSI colors.
     */
    @NotNull
    public String gradientText(@NotNull String text, @NotNull Color[] colors) {
        if (text.isEmpty() || colors.length < 2)
            return text;

        StringBuilder result = new StringBuilder();
        result.append(BOLD);

        int length = text.length();

        for (int i = 0; i < length; i++) {
            char c = text.charAt(i);
            float ratio = (float) i / Math.max(1, length - 1);
            Color color = interpolateColor(colors, ratio);
            result.append(colorToAnsi(color)).append(c);
        }

        result.append(RESET);
        return result.toString();
    }

    /**
     * Interpolates between multiple colors.
     */
    @NotNull
    private Color interpolateColor(@NotNull Color[] colors, float ratio) {
        if (ratio <= 0)
            return colors[0];
        if (ratio >= 1)
            return colors[colors.length - 1];

        float scaledRatio = ratio * (colors.length - 1);
        int index = (int) scaledRatio;
        float localRatio = scaledRatio - index;

        if (index >= colors.length - 1) {
            return colors[colors.length - 1];
        }

        Color c1 = colors[index];
        Color c2 = colors[index + 1];

        int r = Math.round(c1.getRed() + (c2.getRed() - c1.getRed()) * localRatio);
        int g = Math.round(c1.getGreen() + (c2.getGreen() - c1.getGreen()) * localRatio);
        int b = Math.round(c1.getBlue() + (c2.getBlue() - c1.getBlue()) * localRatio);

        return new Color(
                Math.max(0, Math.min(255, r)),
                Math.max(0, Math.min(255, g)),
                Math.max(0, Math.min(255, b)));
    }

    /**
     * Converts a Color to ANSI escape code.
     */
    @NotNull
    private String colorToAnsi(@NotNull Color color) {
        return String.format("\u001B[38;2;%d;%d;%dm", color.getRed(), color.getGreen(), color.getBlue());
    }

    // =========================================================================
    // UTILITY METHODS
    // =========================================================================

    /**
     * Sends a raw message to console.
     */
    private void sendConsole(@NotNull String message) {
        Bukkit.getConsoleSender().sendMessage(message);
    }

    /**
     * Gets the Bukkit logger.
     */
    @NotNull
    public java.util.logging.Logger getBukkitLogger() {
        return bukkitLogger;
    }

    /**
     * Gets the Mystic gradient colors.
     */
    @NotNull
    public static Color[] getMysticColors() {
        return MYSTIC_COLORS.clone();
    }
}
