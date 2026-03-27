package com.mystic.lib.plugin;

import com.mystic.lib.MysticLib;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registry for Mystic plugins that depend on MysticLib.
 * 
 * Plugins register themselves during onEnable() and their info
 * is displayed together after the startup banner.
 */
public class PluginRegistry {

    private final MysticLib lib;
    private final List<MysticPlugin> registeredPlugins;

    public PluginRegistry(@NotNull MysticLib lib) {
        this.lib = lib;
        this.registeredPlugins = new CopyOnWriteArrayList<>();
    }

    /**
     * Registers a Mystic plugin with the library.
     * The plugin's info will be displayed in the startup log.
     * 
     * @param plugin The plugin info to register
     */
    public void register(@NotNull MysticPlugin plugin) {
        registeredPlugins.add(plugin);

        // If banner already printed, show this plugin's info immediately
        if (lib.isBannerPrinted()) {
            lib.getMysticLogger().printPluginInfo(
                    plugin.version(),
                    plugin.description(),
                    plugin.loadTimeMs());
        }
    }

    /**
     * Registers a Mystic plugin with basic info.
     * 
     * @param name        Plugin name
     * @param version     Plugin version
     * @param description Short description
     * @param loadTimeMs  Load time in milliseconds
     */
    public void register(@NotNull String name, @NotNull String version,
            @NotNull String description, long loadTimeMs) {
        register(new MysticPlugin(name, version, description, loadTimeMs));
    }

    /**
     * Unregisters a plugin by name.
     * 
     * @param name The plugin name to unregister
     */
    public void unregister(@NotNull String name) {
        registeredPlugins.removeIf(p -> p.name().equalsIgnoreCase(name));
    }

    /**
     * Gets all registered plugins.
     * 
     * @return Unmodifiable list of registered plugins
     */
    @NotNull
    public List<MysticPlugin> getRegisteredPlugins() {
        return Collections.unmodifiableList(new ArrayList<>(registeredPlugins));
    }

    /**
     * Clears all registered plugins.
     */
    public void clear() {
        registeredPlugins.clear();
    }

    /**
     * Checks if a plugin is registered.
     * 
     * @param name The plugin name
     * @return true if registered
     */
    public boolean isRegistered(@NotNull String name) {
        return registeredPlugins.stream()
                .anyMatch(p -> p.name().equalsIgnoreCase(name));
    }
}
