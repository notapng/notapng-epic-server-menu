package dev.notapng.epicservermenu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PluginDataMigrationTest {

    @TempDir
    Path tempDir;

    @Test
    void migratesLegacyFolderIntoAnEmptyNewDataFolder() throws IOException {
        Path legacyDataFolder = Files.createDirectory(tempDir.resolve("AllInOnePlugin"));
        Files.writeString(legacyDataFolder.resolve("config.yml"), "setting: legacy\n");
        Path dataFolder = Files.createDirectory(tempDir.resolve("notapng-epic-server-menu"));

        NotapngEpicServerMenuPlugin.migrateLegacyDataFolder(dataFolder, Logger.getLogger("test"));

        assertEquals("setting: legacy\n", Files.readString(dataFolder.resolve("config.yml")));
        assertFalse(Files.exists(legacyDataFolder));
    }

    @Test
    void preservesAnExistingNewDataFolder() throws IOException {
        Path legacyDataFolder = Files.createDirectory(tempDir.resolve("AllInOnePlugin"));
        Files.writeString(legacyDataFolder.resolve("config.yml"), "setting: legacy\n");
        Path dataFolder = Files.createDirectory(tempDir.resolve("notapng-epic-server-menu"));
        Files.writeString(dataFolder.resolve("config.yml"), "setting: current\n");

        NotapngEpicServerMenuPlugin.migrateLegacyDataFolder(dataFolder, Logger.getLogger("test"));

        assertEquals("setting: current\n", Files.readString(dataFolder.resolve("config.yml")));
        assertTrue(Files.exists(legacyDataFolder.resolve("config.yml")));
    }
}
