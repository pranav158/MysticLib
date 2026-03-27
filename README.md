<p align="center">
  <h1 align="center">🔮 MysticLib</h1>
  <p align="center">
    Core shared library for all Mystic Minecraft plugins — provides database pooling, logging, plugin registry, and utilities.
  </p>
  <p align="center">
    <a href="#features">Features</a> •
    <a href="#requirements">Requirements</a> •
    <a href="#installation">Installation</a> •
    <a href="#configuration">Configuration</a> •
    <a href="#for-developers">Developer Guide</a> •
    <a href="#building">Building</a>
  </p>
</p>

---

## Features

- 🗄️ **Shared Database Pool** — HikariCP connection pool shared across all Mystic plugins. Configure once, use everywhere.
- 📝 **Logging** — console output with log levels (`info`, `warn`, `error`, `success`).
- 📋 **Plugin Registry** — Centralized startup display showing all registered Mystic plugins with version and load time.

## Requirements

| Requirement | Version |
|-------------|---------|
| Paper / Purpur | 1.21.x+ |
| Java | 21+ |
| MySQL / MariaDB | 5.7+ / 10.2+ (*optional, runs in memory-only mode if disabled*) |

## Installation

1. Download the latest `MysticLib-x.x.x.jar` from [Releases](../../releases).
2. Place it in your server's `plugins/` folder.
3. Start the server — MysticLib loads first automatically (`load: STARTUP`).
4. Configure database settings in `plugins/MysticLib/config.yml`.
5. Restart the server.

## Configuration

The default config is generated at `plugins/MysticLib/config.yml`:

> **Note:** All Mystic plugins (MysticPlaceholders, etc.) share this single connection pool. You only configure the database once here.

## Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/mysticlib reload` | Reload configuration | `mysticlib.admin` |
| `/mysticlib status` | Show database status and registered plugins | `mysticlib.admin` |

**Aliases:** `/mlib`


### API Reference

| Class | Key Methods |
|-------|-------------|
| `MysticLib` | `getInstance()`, `getDatabaseManager()`, `getPluginRegistry()`, `isDatabaseEnabled()` |
| `DatabaseManager` | `getConnection()`, `executeAsync()`, `queryAsync()`, `isConnected()`, `shutdown()` |
| `PluginRegistry` | `register()`, `unregister()`, `getRegisteredPlugins()`, `isRegistered()` |
| `MysticLogger` | `info()`, `warn()`, `error()`, `success()`, `printPluginInfo()` |
| `ColorUtil` | `gradient()`, `mysticGradient()`, `parse()`, `gradientComponent()`, `legacyToMiniMessage()` |

## Project Structure

```
MysticLib/
├── src/main/java/com/mystic/lib/
│   ├── MysticLib.java                 # Main plugin class
│   ├── database/
│   │   └── DatabaseManager.java       # HikariCP connection pool
│   ├── logging/
│   │   └── MysticLogger.java          # RGB gradient console logger
│   ├── plugin/
│   │   ├── MysticPlugin.java          # Plugin metadata record
│   │   └── PluginRegistry.java        # Centralized plugin registry
│   └── util/
│       └── ColorUtil.java             # Color/gradient utilities
├── src/main/resources/
│   ├── config.yml                     # Database + startup config
│   └── plugin.yml                     # Plugin descriptor
├── pom.xml
├── LICENSE
└── README.md
```

## Building

```bash
mvn clean package
```

The compiled JAR (with shaded HikariCP + MySQL Connector) will be at `target/MysticLib-1.0.0.jar`.

> The shade plugin relocates `com.zaxxer.hikari` → `com.mystic.lib.hikari` and `com.mysql` → `com.mystic.lib.mysql` to avoid classpath conflicts.

## Dependent Plugins

- [**MysticPlaceholders**](https://github.com/pranav158/MysticPlaceholders) — Custom placeholders with PlaceholderAPI & Skript integration

## License

This project is licensed under the [MIT License](LICENSE).

## Author

**MysticFOX** — [mysticfox.dev](https://mysticfox.dev)
