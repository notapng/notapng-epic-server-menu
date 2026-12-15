package dev.notapng.epicservermenu.features.timeperday;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.ConcurrentMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;

final class TimePerDayPersistence {

    static final String DATA_FILE_NAME = "time-per-day.yml";
    private static final String LEGACY_PLUGIN_FOLDER = "TimePerDayWhitelist";
    private static final String LEGACY_DATA_FILE = "playerdata.yml";

    private final TimePerDayManager manager;

    TimePerDayPersistence(TimePerDayManager manager) {
        this.manager = manager;
    }

    synchronized void load() {
        migrateLegacyData();
        clearData();

        if (!manager.dataFile.exists()) {
            return;
        }

        YamlConfiguration data = YamlConfiguration.loadConfiguration(manager.dataFile);
        manager.dataConfig = data;

        loadLongSection("playtime", manager.playedToday);
        loadLongSection("limits", manager.playerLimits);
        loadBooleanSection("whitelist", manager.whitelist);
        loadDoubleSection("session-points", manager.sessionPoints);
        loadDoubleSection("total-level", manager.totalLevel);
        loadStringSection("last-kit-claim-date", manager.lastKitClaimDate);
        loadBooleanSection("show-action-bar", manager.showActionBar);
        loadUuidSetSection("pending-dayover-reset", manager.pendingDayOverReset);

        String savedDate = data.getString("date", manager.currentDate);
        if (savedDate == null || !savedDate.equals(manager.currentDate)) {
            manager.handleDataFromPreviousDay();
        }
    }

    synchronized boolean save() {
        YamlConfiguration data = new YamlConfiguration();
        manager.dataConfig = data;
        data.set("date", manager.currentDate);
        manager.playedToday.forEach((uuid, value) ->
                data.set("playtime." + uuid, value));
        manager.playerLimits.forEach((uuid, value) ->
                data.set("limits." + uuid, value));
        manager.whitelist.forEach((uuid, value) ->
                data.set("whitelist." + uuid, value));
        manager.sessionPoints.forEach((uuid, value) ->
                data.set("session-points." + uuid, value));
        manager.totalLevel.forEach((uuid, value) ->
                data.set("total-level." + uuid, value));
        manager.lastKitClaimDate.forEach((uuid, value) ->
                data.set("last-kit-claim-date." + uuid, value));
        manager.showActionBar.forEach((uuid, value) ->
                data.set("show-action-bar." + uuid, value));
        int pendingIndex = 0;
        for (UUID uuid : manager.pendingDayOverReset) {
            data.set("pending-dayover-reset." + pendingIndex, uuid.toString());
            pendingIndex++;
        }

        try {
            data.save(manager.dataFile);
            return true;
        } catch (IOException exception) {
            manager.plugin.getLogger().log(
                    Level.SEVERE, "TimePerDay-Daten konnten nicht gespeichert werden.", exception);
            return false;
        }
    }

    static boolean migrateLegacyData(Path dataFolder, Path legacyDataFile, Logger logger)
            throws IOException {
        Path destination = dataFolder.resolve(DATA_FILE_NAME);
        if (Files.exists(destination) || !Files.isRegularFile(legacyDataFile)) {
            return false;
        }
        Files.createDirectories(dataFolder);
        Files.copy(legacyDataFile, destination);
        logger.info("TimePerDay-Spielerdaten aus " + legacyDataFile + " importiert.");
        return true;
    }

    private void migrateLegacyData() {
        Path dataFolder = manager.plugin.getDataFolder().toPath();
        Path legacyDataFile = dataFolder.resolveSibling(LEGACY_PLUGIN_FOLDER)
                .resolve(LEGACY_DATA_FILE);
        try {
            migrateLegacyData(dataFolder, legacyDataFile, manager.plugin.getLogger());
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "TimePerDay-Spielerdaten konnten nicht migriert werden: "
                            + legacyDataFile, exception);
        }
    }

    private void clearData() {
        manager.playedToday.clear();
        manager.playerLimits.clear();
        manager.whitelist.clear();
        manager.sessionPoints.clear();
        manager.totalLevel.clear();
        manager.lastKitClaimDate.clear();
        manager.showActionBar.clear();
        manager.pendingDayOverReset.clear();
        manager.dataConfig = null;
    }

    private void loadLongSection(String path, ConcurrentMap<UUID, Long> values) {
        YamlConfiguration data = manager.dataConfig;
        var section = data == null ? null : data.getConfigurationSection(path);
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            parseUuid(key, uuid -> values.put(uuid, section.getLong(key)));
        }
    }

    private void loadBooleanSection(String path, ConcurrentMap<UUID, Boolean> values) {
        YamlConfiguration data = manager.dataConfig;
        var section = data == null ? null : data.getConfigurationSection(path);
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            parseUuid(key, uuid -> values.put(uuid, section.getBoolean(key)));
        }
    }

    private void loadDoubleSection(String path, ConcurrentMap<UUID, Double> values) {
        YamlConfiguration data = manager.dataConfig;
        var section = data == null ? null : data.getConfigurationSection(path);
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            parseUuid(key, uuid -> values.put(uuid, section.getDouble(key)));
        }
    }

    private void loadStringSection(String path, ConcurrentMap<UUID, String> values) {
        YamlConfiguration data = manager.dataConfig;
        var section = data == null ? null : data.getConfigurationSection(path);
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            parseUuid(key, uuid -> values.put(uuid, section.getString(key, "")));
        }
    }

    private void loadUuidSetSection(String path, java.util.Set<UUID> values) {
        YamlConfiguration data = manager.dataConfig;
        var section = data == null ? null : data.getConfigurationSection(path);
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            String value = section.getString(key, "");
            try {
                values.add(UUID.fromString(value));
            } catch (IllegalArgumentException exception) {
                manager.plugin.getLogger().warning(
                        "Ungueltige UUID in " + DATA_FILE_NAME + " unter " + path + "." + key);
            }
        }
    }

    private void parseUuid(String value, java.util.function.Consumer<UUID> consumer) {
        try {
            consumer.accept(UUID.fromString(value));
        } catch (IllegalArgumentException exception) {
            manager.plugin.getLogger().warning(
                    "Ungueltige UUID in " + DATA_FILE_NAME + ": " + value);
        }
    }
}
