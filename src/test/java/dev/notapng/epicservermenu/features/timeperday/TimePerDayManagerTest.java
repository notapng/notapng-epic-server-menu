package dev.notapng.epicservermenu.features.timeperday;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.notapng.epicservermenu.NotapngEpicServerMenuPlugin;
import dev.notapng.epicservermenu.features.Feature;
import dev.notapng.epicservermenu.features.FeatureManager;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class TimePerDayManagerTest {

    private ServerMock server;
    private NotapngEpicServerMenuPlugin plugin;
    private TimePerDayManager manager;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(NotapngEpicServerMenuPlugin.class);
        manager = plugin.getTimePerDayManager();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void disabledFeatureDoesNotCountOrExposeThePlayerCommand() {
        PlayerMock player = server.addPlayer("Player");
        clearMessages(player);

        manager.tickOnlinePlayers();
        runPlayerTasks();

        assertEquals(0L, manager.getPlayedToday(player.getUniqueId()));
        assertTrue(player.performCommand("notapng-epic-server-menu:tpd"));
        assertEquals(Component.text(
                "TimePerDay ist auf diesem Server deaktiviert.", NamedTextColor.RED),
                player.nextComponentMessage());
        assertNull(player.nextComponentMessage());
    }

    @Test
    void enabledFeatureCountsAndKicksExactlyAtTheLimit() {
        PlayerMock player = server.addPlayer("Limited");
        clearMessages(player);
        plugin.getConfig().set("features.time-per-day", true);
        manager.setLimit(player.getUniqueId(), 1L);

        manager.tickOnlinePlayers();
        runPlayerTasks();

        assertEquals(1L, manager.getPlayedToday(player.getUniqueId()));
        assertFalse(player.isOnline());
    }

    @Test
    void whitelistAndPermissionBypassDoNotConsumeTime() {
        PlayerMock whitelisted = server.addPlayer("Whitelisted");
        PlayerMock permitted = server.addPlayer("Permitted");
        clearMessages(whitelisted);
        clearMessages(permitted);
        plugin.getConfig().set("features.time-per-day", true);
        manager.setWhitelisted(whitelisted.getUniqueId(), true);
        permitted.addAttachment(plugin, TimePerDayManager.BYPASS_PERMISSION, true);

        manager.tickOnlinePlayers();
        runPlayerTasks();

        assertEquals(0L, manager.getPlayedToday(whitelisted.getUniqueId()));
        assertEquals(0L, manager.getPlayedToday(permitted.getUniqueId()));
        assertTrue(whitelisted.isOnline());
        assertTrue(permitted.isOnline());
        assertTrue(manager.getSnapshot(whitelisted).unlimited());
        assertTrue(manager.getSnapshot(permitted).unlimited());
    }

    @Test
    void adminCommandsManageLimitsProgressionAndWhitelist() {
        PlayerMock admin = server.addPlayer("Admin");
        admin.setOp(true);
        PlayerMock target = server.addPlayer("Target");
        clearMessages(admin);

        assertTrue(admin.performCommand(
                "notapng-epic-server-menu:tpdadmin set Target 15"));
        assertEquals(15L * 60L, manager.getLimit(target.getUniqueId()));

        assertTrue(admin.performCommand(
                "notapng-epic-server-menu:tpdadmin addlevel Target 2.5"));
        assertEquals(2.5D, manager.getTotalLevel(target.getUniqueId()));

        assertTrue(admin.performCommand(
                "notapng-epic-server-menu:tpdadmin whitelist add Target"));
        assertTrue(manager.isWhitelisted(target.getUniqueId()));

        clearMessages(admin);
        assertTrue(admin.performCommand("notapng-epic-server-menu:tpdadmin info Target"));
        runPlayerTasks();
        assertEquals(Component.text(
                "--- Spielzeitinfo: Target ---", NamedTextColor.GOLD),
                admin.nextComponentMessage());
        assertNotNull(admin.nextComponentMessage());
    }

    @Test
    void timeoutFinalizesInventoryAndExperienceProgression() {
        PlayerMock player = server.addPlayer("Progression");
        clearMessages(player);
        plugin.getConfig().set("features.time-per-day", true);
        player.getInventory().addItem(new ItemStack(Material.DIAMOND, 2));
        player.setLevel(3);
        manager.setLimit(player.getUniqueId(), 60L);

        assertEquals(1.0D, manager.getSessionPoints(player));
        assertTrue(manager.forceTimeoutForDebug(player));

        assertEquals(1.0D, manager.getTotalLevel(player.getUniqueId()));
        assertFalse(player.isOnline());
    }

    @Test
    void dailyResetFinalizesProgressAndResetsThePlayerState() {
        PlayerMock player = server.addPlayer("ResetPlayer");
        clearMessages(player);
        plugin.getConfig().set("features.time-per-day", true);
        plugin.getConfig().set("time-per-day.reset-player-on-day", true);
        player.setGameMode(GameMode.CREATIVE);
        player.setLevel(4);
        player.getInventory().addItem(new ItemStack(Material.DIAMOND, 2));
        player.getEnderChest().addItem(new ItemStack(Material.COAL, 10));
        manager.setPlayedToday(player.getUniqueId(), 7L);

        manager.forceDayOverForDebug();
        plugin.getConfig().set("features.time-per-day", false);
        runPlayerTasks();

        assertEquals(0L, manager.getPlayedToday(player.getUniqueId()));
        assertEquals(1.5D, manager.getTotalLevel(player.getUniqueId()));
        assertEquals(GameMode.SURVIVAL, player.getGameMode());
        assertEquals(0, player.getLevel());
        assertTrue(player.getInventory().isEmpty());
        assertTrue(player.getEnderChest().isEmpty());
    }

    @Test
    void disabledDailyResetDoesNotAlterPlayerState() {
        PlayerMock player = server.addPlayer("DisabledReset");
        player.getInventory().addItem(new ItemStack(Material.DIAMOND));
        manager.setPlayedToday(player.getUniqueId(), 5L);

        manager.forceDayOverForDebug();
        runPlayerTasks();

        assertEquals(0L, manager.getPlayedToday(player.getUniqueId()));
        assertTrue(player.getInventory().containsAtLeast(
                new ItemStack(Material.DIAMOND), 1));
    }

    @Test
    void pendingDailyResetSurvivesAFeatureToggleAndRunsOnlyOnce() {
        PlayerMock player = server.addPlayer("PendingReset");
        player.getInventory().addItem(new ItemStack(Material.DIAMOND));
        manager.pendingDayOverReset.add(player.getUniqueId());
        plugin.getConfig().set("features.time-per-day", true);

        manager.handlePlayerJoin(player);
        plugin.getConfig().set("features.time-per-day", false);
        runPlayerTasks();

        assertTrue(manager.pendingDayOverReset.contains(player.getUniqueId()));
        assertTrue(player.getInventory().containsAtLeast(
                new ItemStack(Material.DIAMOND), 1));

        plugin.getConfig().set("features.time-per-day", true);
        manager.handlePlayerJoin(player);
        runPlayerTasks();

        assertFalse(manager.pendingDayOverReset.contains(player.getUniqueId()));
        assertTrue(player.getInventory().isEmpty());
        assertEquals(0.2D, manager.getTotalLevel(player.getUniqueId()));
    }

    @Test
    void progressionGrantsTheHighestDailyKitOnlyOnce() {
        PlayerMock player = server.addPlayer("KitPlayer");
        UUID uuid = player.getUniqueId();
        manager.setTotalLevel(uuid, 25.0D);

        assertTrue(manager.grantDailyKit(player));
        assertTrue(player.getInventory().containsAtLeast(
                new ItemStack(Material.STONE_SWORD), 1));
        assertTrue(player.getInventory().containsAtLeast(
                new ItemStack(Material.BREAD), 6));
        assertFalse(manager.grantDailyKit(player));
    }

    @Test
    void timeLimitWhitelistAndProgressionSurviveReloads() {
        UUID uuid = UUID.randomUUID();
        manager.setPlayedToday(uuid, 9L);
        manager.setLimit(uuid, 1800L);
        manager.setWhitelisted(uuid, true);
        manager.setTotalLevel(uuid, 12.5D);
        manager.forceSave();

        TimePerDayManager reloaded =
                new TimePerDayManager(plugin, new FeatureManager(plugin));
        reloaded.load();

        assertEquals(9L, reloaded.getPlayedToday(uuid));
        assertEquals(1800L, reloaded.getLimit(uuid));
        assertTrue(reloaded.isWhitelisted(uuid));
        assertEquals(12.5D, reloaded.getTotalLevel(uuid));
    }

    @Test
    void sigmaFeatureCanBeToggledWithoutOtherFeatureSideEffects() {
        PlayerMock admin = server.addPlayer("Admin");
        admin.setOp(true);

        assertTrue(admin.performCommand(
                "notapng-epic-server-menu:sigma time-per-day on"));

        assertTrue(plugin.getConfig().getBoolean("features.time-per-day"));
        assertTrue(plugin.getConfig().getBoolean("features.chest-punch"));
        assertEquals(Material.RECOVERY_COMPASS, Feature.TIME_PER_DAY.icon());
    }

    private void runPlayerTasks() {
        server.getScheduler().performTicks(2);
    }

    private static void clearMessages(PlayerMock player) {
        while (player.nextComponentMessage() != null) {
            // Drain messages unrelated to the assertion.
        }
    }
}
