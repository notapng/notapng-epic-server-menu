package dev.notapng.epicservermenu.features.timeperday;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TimePerDayPersistenceTest {

    @TempDir
    Path tempDirectory;

    @Test
    void importsLegacyPlayerDataWithoutRemovingTheSource() throws IOException {
        Path pluginData = tempDirectory.resolve("notapng-epic-server-menu");
        Path legacyPluginData = tempDirectory.resolve("TimePerDayWhitelist");
        Files.createDirectories(legacyPluginData);
        Path legacyFile = legacyPluginData.resolve("playerdata.yml");
        Files.writeString(legacyFile, "date: 2026-12-15\nwhitelist: {}\n");

        assertTrue(TimePerDayPersistence.migrateLegacyData(
                pluginData, legacyFile, Logger.getLogger("test")));

        Path imported = pluginData.resolve(TimePerDayPersistence.DATA_FILE_NAME);
        assertEquals(Files.readString(legacyFile), Files.readString(imported));
        assertTrue(Files.exists(legacyFile));
        assertFalse(TimePerDayPersistence.migrateLegacyData(
                pluginData, legacyFile, Logger.getLogger("test")));
    }
}
