package com.mystic.lib.plugin;

import org.jetbrains.annotations.NotNull;

/**
 * Record representing a registered Mystic plugin.
 * 
 * @param name        The plugin name
 * @param version     The plugin version
 * @param description Short description of the plugin
 * @param loadTimeMs  Time taken to load in milliseconds
 */
public record MysticPlugin(
        @NotNull String name,
        @NotNull String version,
        @NotNull String description,
        long loadTimeMs) {
    /**
     * Creates a MysticPlugin with the given parameters.
     */
    public MysticPlugin {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Plugin name cannot be null or blank");
        }
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("Plugin version cannot be null or blank");
        }
        if (description == null) {
            description = "";
        }
        if (loadTimeMs < 0) {
            loadTimeMs = 0;
        }
    }
}
