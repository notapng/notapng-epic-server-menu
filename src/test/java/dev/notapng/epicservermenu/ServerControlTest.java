package dev.notapng.epicservermenu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ServerControlTest {

    private InventoryTestServer server;
    private NotapngEpicServerMenuPlugin plugin;
    private PlayerMock admin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock(new InventoryTestServer());
        plugin = MockBukkit.load(NotapngEpicServerMenuPlugin.class);
        admin = server.addPlayer("Admin");
        admin.setOp(true);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @ParameterizedTest
    @ValueSource(strings = {"stop", "stopserver", "restart", "restartserver"})
    void everyCommandStopsOnlyAfterConfirmation(String command) {
        assertTrue(admin.performCommand("notapng-epic-server-menu:" + command));
        server.getScheduler().performTicks(2);
        InventoryView view = admin.getOpenInventory();
        assertEquals(27, view.getTopInventory().getSize());
        assertEquals(Material.LIME_CONCRETE, view.getItem(11).getType());
        assertEquals(Material.RED_CONCRETE, view.getItem(15).getType());
        for (int slot = 0; slot < 27; slot++) {
            if (slot != 11 && slot != 15) {
                assertNull(view.getItem(slot));
            }
        }
        assertEquals(0, server.shutdowns);
        click(view, 11, ClickType.LEFT);
        click(view, 11, ClickType.LEFT);
        server.getScheduler().performTicks(3);
        assertEquals(1, server.shutdowns);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/stop", "/stopserver", "/restart", "/restartserver",
            "/minecraft:stop", "/bukkit:restart", "/spigot:restart", "/notapng-epic-server-menu:stop"})
    void interceptsBuiltInAndNamespacedPlayerCommands(String command) {
        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(admin, command);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
        server.getScheduler().performTicks(2);
        assertEquals(27, admin.getOpenInventory().getTopInventory().getSize());
        assertEquals(0, server.shutdowns);
    }

    @Test
    void noClosingOrInventoryTransferCanConfirm() {
        admin.performCommand("stopserver");
        server.getScheduler().performTicks(2);
        InventoryView view = admin.getOpenInventory();
        click(view, 11, ClickType.SHIFT_LEFT);
        click(view, 11, ClickType.NUMBER_KEY);
        click(view, 30, ClickType.LEFT);
        InventoryDragEvent drag = new InventoryDragEvent(view, new ItemStack(Material.STONE),
                new ItemStack(Material.STONE, 2), false, Map.of(11, new ItemStack(Material.STONE)));
        server.getPluginManager().callEvent(drag);
        assertTrue(drag.isCancelled());
        server.getScheduler().performTicks(3);
        assertEquals(0, server.shutdowns);

        click(view, 15, ClickType.LEFT);
        server.getScheduler().performTicks(3);
        assertEquals(0, server.shutdowns);
        admin.performCommand("stopserver");
        server.getScheduler().performTicks(2);
        admin.closeInventory();
        server.getScheduler().performTicks(3);
        assertEquals(0, server.shutdowns);
    }

    @Test
    void permissionIsRequiredAtOpenAndConfirmation() {
        admin.setOp(false);
        admin.performCommand("stopserver");
        PlayerCommandPreprocessEvent event = new PlayerCommandPreprocessEvent(admin, "/minecraft:stop");
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
        server.getScheduler().performTicks(2);
        assertNull(admin.getOpenInventory().getTopInventory());
        assertEquals(0, server.shutdowns);

        admin.setOp(true);
        admin.performCommand("stopserver");
        server.getScheduler().performTicks(2);
        InventoryView view = admin.getOpenInventory();
        admin.setOp(false);
        click(view, 11, ClickType.LEFT);
        server.getScheduler().performTicks(3);
        assertEquals(0, server.shutdowns);
    }

    @Test
    void anotherPlayerCannotConfirmAndClosedConfirmationIsNotReused() {
        admin.performCommand("stopserver");
        server.getScheduler().performTicks(2);
        InventoryView adminView = admin.getOpenInventory();
        PlayerMock other = server.addPlayer("OtherAdmin");
        other.setOp(true);
        other.openInventory(adminView.getTopInventory());
        click(other.getOpenInventory(), 11, ClickType.LEFT);
        server.getScheduler().performTicks(3);
        assertEquals(0, server.shutdowns);

        click(adminView, 11, ClickType.LEFT);
        admin.openInventory(server.createInventory(null, 9, Component.text("Other")));
        server.getScheduler().performTicks(3);
        assertEquals(0, server.shutdowns);
    }

    @ParameterizedTest
    @ValueSource(strings = {"stop", "stopserver", "restart", "restartserver"})
    void consoleDoesNotNeedAnInventory(String command) {
        assertTrue(server.dispatchCommand(server.getConsoleSender(), "notapng-epic-server-menu:" + command));
        server.getScheduler().performTicks(2);
        assertEquals(1, server.shutdowns);
    }

    private void click(InventoryView view, int slot, ClickType type) {
        var event = new InventoryClickEvent(view, InventoryType.SlotType.CONTAINER,
                slot, type, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
    }
}
