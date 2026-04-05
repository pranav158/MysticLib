package com.mystic.lib.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.jetbrains.annotations.NotNull;

import java.awt.Color;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Comprehensive RGB and color utility class.
 * 
 * Supports:
 * - Legacy Minecraft RGB format (§x§R§R§G§G§B§B)
 * - Hex colors (#RRGGBB)
 * - Gradient generation
 * - MiniMessage parsing
 * - Console ANSI colors
 */
public final class ColorUtil {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final Pattern HEX_PATTERN = Pattern.compile("#([A-Fa-f0-9]{6})");

    // ANSI color codes for console
    public static final String ANSI_RESET = "\u001B[0m";
    public static final String ANSI_BOLD = "\u001B[1m";

    /**
     * The official Mystic gradient colors.
     * Gradient: Blue (#3E91FF) -> Lavender (#C3C8FF)
     */
    public static final Color[] MYSTIC_GRADIENT = {
            new Color(0x3E, 0x91, 0xFF),
            new Color(0x56, 0x9B, 0xFF),
            new Color(0x6E, 0xA5, 0xFF),
            new Color(0x87, 0xAF, 0xFF),
            new Color(0x9F, 0xB9, 0xFF),
            new Color(0xC3, 0xC8, 0xFF)
    };

    private ColorUtil() {
    }

    // =========================================================================
    // GRADIENT GENERATION
    // =========================================================================

    /**
     * Generates a gradient string in legacy Minecraft format.
     */
    @NotNull
    public static String gradient(@NotNull String text, @NotNull Color... colors) {
        if (colors.length < 2 || text.isEmpty())
            return text;

        StringBuilder result = new StringBuilder();
        int length = text.length();

        for (int i = 0; i < length; i++) {
            char c = text.charAt(i);
            float ratio = (float) i / Math.max(1, length - 1);
            Color color = interpolateColors(colors, ratio);
            result.append(toLegacyRGB(color)).append(c);
        }

        return result.toString();
    }

    /**
     * Generates a gradient using the Mystic colors.
     */
    @NotNull
    public static String mysticGradient(@NotNull String text) {
        return gradient(text, MYSTIC_GRADIENT);
    }

    // =========================================================================
    // COLOR INTERPOLATION
    // =========================================================================

    @NotNull
    private static Color interpolateColors(@NotNull Color[] colors, float ratio) {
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

        return interpolate(colors[index], colors[index + 1], localRatio);
    }

    @NotNull
    private static Color interpolate(@NotNull Color c1, @NotNull Color c2, float ratio) {
        int r = Math.round(c1.getRed() + (c2.getRed() - c1.getRed()) * ratio);
        int g = Math.round(c1.getGreen() + (c2.getGreen() - c1.getGreen()) * ratio);
        int b = Math.round(c1.getBlue() + (c2.getBlue() - c1.getBlue()) * ratio);

        return new Color(
                Math.max(0, Math.min(255, r)),
                Math.max(0, Math.min(255, g)),
                Math.max(0, Math.min(255, b)));
    }

    // =========================================================================
    // COLOR FORMAT CONVERSION
    // =========================================================================

    /**
     * Converts a Color to legacy Minecraft RGB format (§x§R§R§G§G§B§B).
     */
    @NotNull
    public static String toLegacyRGB(@NotNull Color color) {
        String hex = String.format("%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
        StringBuilder result = new StringBuilder("§x");
        for (char c : hex.toCharArray()) {
            result.append("§").append(c);
        }
        return result.toString();
    }

    /**
     * Converts a hex string to legacy Minecraft RGB format.
     */
    @NotNull
    public static String hexToLegacy(@NotNull String hex) {
        hex = hex.replace("#", "").toUpperCase();
        StringBuilder result = new StringBuilder("§x");
        for (char c : hex.toCharArray()) {
            result.append("§").append(c);
        }
        return result.toString();
    }

    /**
     * Parses a hex string to a Color.
     */
    @NotNull
    public static Color parseHex(@NotNull String hex) {
        hex = hex.replace("#", "");
        return new Color(
                Integer.parseInt(hex.substring(0, 2), 16),
                Integer.parseInt(hex.substring(2, 4), 16),
                Integer.parseInt(hex.substring(4, 6), 16));
    }

    /**
     * Converts a Color to hex string.
     */
    @NotNull
    public static String toHex(@NotNull Color color) {
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }

    // =========================================================================
    // CONSOLE ANSI COLORS
    // =========================================================================

    /**
     * Converts a Color to ANSI escape code.
     */
    @NotNull
    public static String toAnsi(@NotNull Color color) {
        return "\u001B[38;2;" + color.getRed() + ";" + color.getGreen() + ";" + color.getBlue() + "m";
    }

    /**
     * Creates a gradient string with ANSI colors for console.
     */
    @NotNull
    public static String ansiGradient(@NotNull String text, @NotNull Color... colors) {
        if (colors.length < 2 || text.isEmpty())
            return text;

        StringBuilder result = new StringBuilder();
        int length = text.length();

        for (int i = 0; i < length; i++) {
            char c = text.charAt(i);
            float ratio = (float) i / Math.max(1, length - 1);
            Color color = interpolateColors(colors, ratio);
            result.append(toAnsi(color)).append(c);
        }

        result.append(ANSI_RESET);
        return result.toString();
    }

    /**
     * Creates a Mystic gradient for console.
     */
    @NotNull
    public static String mysticAnsiGradient(@NotNull String text) {
        return ansiGradient(text, MYSTIC_GRADIENT);
    }

    // =========================================================================
    // MINIMESSAGE HELPERS
    // =========================================================================

    /**
     * Parses a MiniMessage string to a Component.
     */
    @NotNull
    public static Component parse(@NotNull String miniMessage) {
        return MINI_MESSAGE.deserialize(miniMessage);
    }

    /**
     * Creates a gradient Component.
     */
    @NotNull
    public static Component gradientComponent(@NotNull String text, @NotNull String... hexColors) {
        if (hexColors.length < 2) {
            return Component.text(text);
        }

        StringBuilder gradientTag = new StringBuilder("<gradient:");
        for (int i = 0; i < hexColors.length; i++) {
            if (i > 0)
                gradientTag.append(":");
            gradientTag.append(hexColors[i]);
        }
        gradientTag.append(">").append(text).append("</gradient>");

        return MINI_MESSAGE.deserialize(gradientTag.toString());
    }

    /**
     * Translates hex colors in a string to legacy format.
     */
    @NotNull
    public static String translateHexColors(@NotNull String text) {
        Matcher matcher = HEX_PATTERN.matcher(text);
        StringBuffer buffer = new StringBuffer();

        while (matcher.find()) {
            String hex = matcher.group(1);
            String replacement = hexToLegacy(hex);
            matcher.appendReplacement(buffer, replacement);
        }

        matcher.appendTail(buffer);
        return buffer.toString();
    }

    /**
     * Translates legacy color codes (&) to section symbols (§).
     */
    @NotNull
    public static String translateAlternateColorCodes(@NotNull String text) {
        char[] chars = text.toCharArray();

        for (int i = 0; i < chars.length - 1; i++) {
            if (chars[i] == '&' && "0123456789AaBbCcDdEeFfKkLlMmNnOoRr".indexOf(chars[i + 1]) > -1) {
                chars[i] = '§';
                chars[i + 1] = Character.toLowerCase(chars[i + 1]);
            }
        }

        return new String(chars);
    }

    /**
     * Fully translates a string with both hex and legacy color codes.
     */
    @NotNull
    public static String translateAll(@NotNull String text) {
        text = translateHexColors(text);
        text = translateAlternateColorCodes(text);
        return text;
    }

    /**
     * Converts legacy color codes (&0-f, &k-r) to MiniMessage format.
     * Also converts hex colors (#RRGGBB) to MiniMessage.
     * 
     * @param text Text with legacy codes
     * @return Text with MiniMessage format
     */
    @NotNull
    public static String legacyToMiniMessage(@NotNull String text) {
        // Convert hex colors first (#RRGGBB or &#RRGGBB)
        // Use negative lookbehind to avoid replacing hex codes inside MiniMessage tags
        // Don't replace if preceded by colon (as in gradient:#RRGGBB or color:#RRGGBB)
        text = text.replaceAll("&#([0-9A-Fa-f]{6})", "<color:#$1>");
        text = text.replaceAll("(?<![:#])#([0-9A-Fa-f]{6})", "<color:#$1>");

        // Convert legacy color codes
        text = text.replace("&0", "<black>").replace("§0", "<black>");
        text = text.replace("&1", "<dark_blue>").replace("§1", "<dark_blue>");
        text = text.replace("&2", "<dark_green>").replace("§2", "<dark_green>");
        text = text.replace("&3", "<dark_aqua>").replace("§3", "<dark_aqua>");
        text = text.replace("&4", "<dark_red>").replace("§4", "<dark_red>");
        text = text.replace("&5", "<dark_purple>").replace("§5", "<dark_purple>");
        text = text.replace("&6", "<gold>").replace("§6", "<gold>");
        text = text.replace("&7", "<gray>").replace("§7", "<gray>");
        text = text.replace("&8", "<dark_gray>").replace("§8", "<dark_gray>");
        text = text.replace("&9", "<blue>").replace("§9", "<blue>");
        text = text.replace("&a", "<green>").replace("§a", "<green>");
        text = text.replace("&b", "<aqua>").replace("§b", "<aqua>");
        text = text.replace("&c", "<red>").replace("§c", "<red>");
        text = text.replace("&d", "<light_purple>").replace("§d", "<light_purple>");
        text = text.replace("&e", "<yellow>").replace("§e", "<yellow>");
        text = text.replace("&f", "<white>").replace("§f", "<white>");

        // Convert formatting codes
        text = text.replace("&k", "<obfuscated>").replace("§k", "<obfuscated>");
        text = text.replace("&l", "<bold>").replace("§l", "<bold>");
        text = text.replace("&m", "<strikethrough>").replace("§m", "<strikethrough>");
        text = text.replace("&n", "<underlined>").replace("§n", "<underlined>");
        text = text.replace("&o", "<italic>").replace("§o", "<italic>");
        text = text.replace("&r", "<reset>").replace("§r", "<reset>");

        return text;
    }
}
