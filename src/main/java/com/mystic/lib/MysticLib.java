package com.mystic.lib;

import com.mystic.lib.database.DatabaseManager;
import com.mystic.lib.logging.MysticLogger;
import com.mystic.lib.plugin.MysticPlugin;
import com.mystic.lib.plugin.PluginRegistry;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * MysticLib - Core library for all Mystic plugins.
 * 
 * Provides:
 * - Shared database connection pool
 * - RGB startup banner (shown once)
 * - Plugin registration system
 * - Common logging utilities
 * 
 * All Mystic plugins should depend on this and use its services.
 */
public class MysticLib extends JavaPlugin {

    private static MysticLib instance;
    private MysticLogger logger;
    private DatabaseManager databaseManager;
    private PluginRegistry pluginRegistry;
    private boolean databaseEnabled = false;
    private boolean bannerPrinted = false;

    @Override
    public void onLoad() {
        instance = this;

        // Initialize logger early
        logger = new MysticLogger(this);

        // Initialize plugin registry
        pluginRegistry = new PluginRegistry(this);

        // Save default config
        saveDefaultConfig();
    }

    @Override
    public void onEnable() {
        long startTime = System.currentTimeMillis();

        // Print the Mystic ASCII banner (only once)
        if (getConfig().getBoolean("startup.show-banner", true)) {
            printStartupBanner();
            bannerPrinted = true;
        }

        // Initialize database
        initializeDatabase();

        long loadTime = System.currentTimeMillis() - startTime;

        // Register MysticLib itself in the registry (don't print immediately)
        String dbStatus = databaseEnabled ? "✓ Shared database connection ready" : "Database disabled";
        pluginRegistry.register("MysticLib", getPluginMeta().getVersion(), dbStatus, loadTime);

        // Schedule plugin info display AFTER all plugins have loaded
        // Using 100 ticks (5 seconds) to ensure all plugins have registered
        Bukkit.getScheduler().runTaskLater(this, this::printRegisteredPlugins, 100L);
    }

    @Override
    public void onDisable() {
        // Shutdown database
        if (databaseManager != null) {
            databaseManager.shutdown();
        }

        // Clear registry
        if (pluginRegistry != null) {
            pluginRegistry.clear();
        }

        logger.info("MysticLib disabled");

        // CRIT-4: Break static reference to allow ClassLoader GC on reload
        instance = null;
    }

    /**
     * Prints the beautiful Mystic ASCII art banner with RGB gradients.
     * This is only called once when MysticLib loads.
     */
    private void printStartupBanner() {
        // ANSI color codes for gradient effect
        String[] gradientColors = {
                "\u001B[38;2;62;145;255m", // #3E91FF
                "\u001B[38;2;86;155;255m", // #569BFF
                "\u001B[38;2;110;165;255m", // #6EA5FF
                "\u001B[38;2;135;175;255m", // #87AFFF
                "\u001B[38;2;159;185;255m", // #9FB9FF
                "\u001B[38;2;195;200;255m" // #C3C8FF
        };
        String bold = "\u001B[1m";
        String reset = "\u001B[0m";

        String[] logoLines = {
                " ██████   ██████                     █████     ███          ",
                "░░██████ ██████                     ░░███     ░░░           ",
                " ░███░█████░███  █████ ████  █████  ███████   ████   ██████ ",
                " ░███░░███ ░███ ░░███ ░███  ███░░  ░░░███░   ░░███  ███░░███",
                " ░███ ░░░  ░███  ░███ ░███ ░░█████   ░███     ░███ ░███ ░░░ ",
                " ░███      ░███  ░███ ░███  ░░░░███  ░███ ███ ░███ ░███  ███",
                " █████     █████ ░░███████  ██████   ░░█████  █████░░██████ ",
                "░░░░░     ░░░░░   ░░░░░███ ░░░░░░     ░░░░░  ░░░░░  ░░░░░░  ",
                "                  ███ ░███                                  ",
                "                 ░░██████                                   ",
                "                  ░░░░░░                                    "
        };

        Bukkit.getConsoleSender().sendMessage("");
        for (int i = 0; i < logoLines.length; i++) {
            String line = logoLines[i];
            StringBuilder coloredLine = new StringBuilder("  ");
            coloredLine.append(bold);

            // Apply gradient across the line
            for (int j = 0; j < line.length(); j++) {
                int colorIndex = (int) ((float) j / line.length() * (gradientColors.length - 1));
                coloredLine.append(gradientColors[colorIndex]).append(line.charAt(j));
            }
            coloredLine.append(reset);
            Bukkit.getConsoleSender().sendMessage(coloredLine.toString());
        }
        Bukkit.getConsoleSender().sendMessage("");
    }

    /**
     * Prints information about all registered Mystic plugins.
     */
    private void printRegisteredPlugins() {
        if (!getConfig().getBoolean("startup.show-plugins", true)) {
            return;
        }

        List<MysticPlugin> plugins = pluginRegistry.getRegisteredPlugins();
        if (plugins.isEmpty()) {
            return;
        }

        Bukkit.getConsoleSender().sendMessage("");
        for (MysticPlugin plugin : plugins) {
            logger.printPluginInfo(
                    plugin.version(),
                    plugin.description(),
                    plugin.loadTimeMs());
        }
        Bukkit.getConsoleSender().sendMessage("");
    }

    /**
     * Initializes the shared database connection pool.
     */
    private void initializeDatabase() {
        boolean enabled = getConfig().getBoolean("database.enabled", true);

        if (!enabled) {
            databaseEnabled = false;
            return;
        }

        databaseManager = new DatabaseManager(this);

        if (databaseManager.initialize()) {
            databaseEnabled = true;
        } else {
            logger.error("Failed to initialize shared database!");
            databaseEnabled = false;
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("mysticlib.admin")) {
            sender.sendMessage("§cYou don't have permission to use this command!");
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage("§b§lMysticLib §7v" + getPluginMeta().getVersion());
            sender.sendMessage("§7/mysticlib reload §8- §fReload configuration");
            sender.sendMessage("§7/mysticlib status §8- §fShow plugin status");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                reloadConfig();
                sender.sendMessage("§a§lMysticLib §7configuration reloaded!");
            }
            case "status" -> {
                sender.sendMessage("§b§lMysticLib Status");
                sender.sendMessage("§7Database: " + (databaseEnabled ? "§aConnected" : "§cDisabled"));
                sender.sendMessage("§7Registered Plugins: §f" + pluginRegistry.getRegisteredPlugins().size());
                for (MysticPlugin plugin : pluginRegistry.getRegisteredPlugins()) {
                    sender.sendMessage("  §8- §f" + plugin.name() + " §7v" + plugin.version());
                }
            }
            default -> sender.sendMessage("§cUnknown subcommand. Use /mysticlib for help.");
        }
        return true;
    }

    // =========================================================================
    // STATIC ACCESSORS
    // =========================================================================

    /**
     * Gets the MysticLib instance.
     */
    @NotNull
    public static MysticLib getInstance() {
        return instance;
    }

    /**
     * Gets the custom logger.
     */
    @NotNull
    public MysticLogger getMysticLogger() {
        return logger;
    }

    /**
     * Gets the database manager.
     */
    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    /**
     * Gets the plugin registry.
     */
    @NotNull
    public PluginRegistry getPluginRegistry() {
        return pluginRegistry;
    }

    /**
     * Checks if the shared database is enabled and connected.
     */
    public boolean isDatabaseEnabled() {
        return databaseEnabled && databaseManager != null && databaseManager.isConnected();
    }

    /**
     * Checks if the startup banner has been printed.
     */
    public boolean isBannerPrinted() {
        return bannerPrinted;
    }
}
