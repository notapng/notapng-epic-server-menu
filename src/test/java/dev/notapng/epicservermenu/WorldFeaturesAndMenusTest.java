package dev.notapng.epicservermenu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.notapng.epicservermenu.features.Feature;
import dev.notapng.epicservermenu.features.FeatureManager;
import dev.notapng.epicservermenu.features.MenuPage;
import dev.notapng.epicservermenu.features.MenuTab;
import dev.notapng.epicservermenu.features.SigmaMenu;
import java.util.HashSet;
import org.bukkit.GameRules;
import org.bukkit.WorldCreator;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.world.WorldLoadEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class WorldFeaturesAndMenusTest {

    private InventoryTestServer server;
    private NotapngEpicServerMenuPlugin plugin;
    private PlayerMock admin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock(new InventoryTestServer());
        plugin = MockBukkit.load(NotapngEpicServerMenuPlugin.class);
        admin = server.addPlayer();
        admin.setOp(true);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void timePauseDefaultsOffButAnExplicitExistingSettingIsPreserved() {
        FeatureManager features = new FeatureManager(plugin);
        WorldMock world = server.addSimpleWorld("time-default");
        assertFalse(features.isEnabled(Feature.TIME_PAUSE));
        features.applyConfiguredGameRules(world);
        assertTrue(world.getGameRuleValue(GameRules.ADVANCE_TIME));
        plugin.getConfig().set("features.time-pause", null);
        assertFalse(features.isEnabled(Feature.TIME_PAUSE));
        plugin.getConfig().set("features.time-pause", true);
        assertTrue(features.isEnabled(Feature.TIME_PAUSE));
    }

    @Test
    void sleepVoteAppliesConfiguredPercentagesToExistingAndLaterWorlds() {
        WorldMock world = server.addSimpleWorld("sleep-existing");
        world.setGameRule(GameRules.PLAYERS_SLEEPING_PERCENTAGE, 80);
        FeatureManager features = new FeatureManager(plugin);
        features.applyConfiguredGameRules();
        server.getScheduler().performTicks(2);
        assertEquals(80, world.getGameRuleValue(GameRules.PLAYERS_SLEEPING_PERCENTAGE));

        admin.performCommand("sigma sleep-vote 37");
        admin.performCommand("sigma sleep-vote on");
        server.getScheduler().performTicks(2);
        assertEquals(37, world.getGameRuleValue(GameRules.PLAYERS_SLEEPING_PERCENTAGE));
        WorldMock loaded = new WorldMock(new WorldCreator("sleep-loaded"));
        server.addWorld(loaded);
        server.getPluginManager().callEvent(new WorldLoadEvent(loaded));
        server.getScheduler().performTicks(2);
        assertEquals(37, loaded.getGameRuleValue(GameRules.PLAYERS_SLEEPING_PERCENTAGE));

        for (String invalid : new String[] {"0", "101", "999999999999999"}) {
            admin.performCommand("sigma sleep-vote " + invalid);
        }
        assertEquals(37, features.sleepingPercentage());
        plugin.reloadConfig();
        assertTrue(features.isEnabled(Feature.SLEEP_VOTE));
        assertEquals(37, features.sleepingPercentage());

        admin.performCommand("sigma sleep-vote off");
        server.getScheduler().performTicks(2);
        assertEquals(100, world.getGameRuleValue(GameRules.PLAYERS_SLEEPING_PERCENTAGE));
        assertEquals(100, loaded.getGameRuleValue(GameRules.PLAYERS_SLEEPING_PERCENTAGE));
    }

    @Test
    void vanillaMenusKeepAllTabsAndExposeEveryFeatureWithoutOverlappingSlots() {
        MockBukkit.createMockPlugin("Nexo");
        plugin.getConfig().set("menu.nexo.textures", true);
        admin.performCommand("sigma");
        SigmaMenu menu = assertInstanceOf(SigmaMenu.class, admin.getOpenInventory().getTopInventory().getHolder(false));
        assertFalse(menu.isTextured());
        var occupied = new HashSet<Integer>();
        for (Feature feature : Feature.values()) {
            int icon = SigmaMenu.slotOf(feature);
            int lamp = SigmaMenu.lampSlotOf(feature);
            assertTrue(occupied.add(icon));
            assertTrue(occupied.add(lamp));
            assertTrue(icon >= 9 && lamp < 45);
            assertEquals(feature.icon(), menu.getInventory().getItem(icon).getType());
            assertEquals(feature, menu.featureAt(icon));
            assertEquals(feature, menu.featureAt(lamp));
        }
        for (MenuTab tab : MenuTab.values()) {
            MenuPage current = (MenuPage) admin.getOpenInventory().getTopInventory().getHolder(false);
            current.click(tab.firstSlot(), ClickType.LEFT);
            server.getScheduler().performOneTick();
            MenuPage page = assertInstanceOf(MenuPage.class, admin.getOpenInventory().getTopInventory().getHolder(false));
            assertFalse(page.isTextured());
        }
    }

    @Test
    void sigmaTogglesNewFeaturesAndCyclesSleepingPercentageAndDamage() {
        FeatureManager features = new FeatureManager(plugin);
        admin.performCommand("sigma");
        for (Feature feature : new Feature[] {Feature.LPC, Feature.NO_PHANTOMS, Feature.SLEEP_VOTE,
                Feature.NO_GHAST_GRIEF, Feature.NO_WITHER_GRIEF}) {
            boolean before = features.isEnabled(feature);
            click(feature, ClickType.LEFT);
            assertEquals(!before, features.isEnabled(feature));
        }
        click(Feature.SLEEP_VOTE, ClickType.RIGHT);
        assertEquals(75, features.sleepingPercentage());
        assertTrue(features.isEnabled(Feature.SLEEP_VOTE));
        click(Feature.SLEEP_VOTE, ClickType.RIGHT);
        click(Feature.SLEEP_VOTE, ClickType.RIGHT);
        assertEquals(1, features.sleepingPercentage());
        for (Feature feature : new Feature[] {Feature.NO_GHAST_GRIEF, Feature.NO_WITHER_GRIEF}) {
            click(feature, ClickType.RIGHT);
            assertFalse(features.isMobDamageEnabled(feature));
            assertTrue(features.isEnabled(feature));
        }
        plugin.reloadConfig();
        assertFalse(features.isEnabled(Feature.LPC));
        assertEquals(1, features.sleepingPercentage());
    }

    private void click(Feature feature, ClickType click) {
        var event = new InventoryClickEvent(admin.getOpenInventory(), InventoryType.SlotType.CONTAINER,
                SigmaMenu.slotOf(feature), click, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
    }
}
