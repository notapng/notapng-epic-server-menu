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


    private void click(Feature feature, ClickType click) {
        var event = new InventoryClickEvent(admin.getOpenInventory(), InventoryType.SlotType.CONTAINER,
                SigmaMenu.slotOf(feature), click, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
    }
}
