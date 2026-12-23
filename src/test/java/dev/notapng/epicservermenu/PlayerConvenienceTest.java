package dev.notapng.epicservermenu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.notapng.epicservermenu.commands.EnderChestCommand;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PlayerConvenienceTest {

    private InventoryTestServer server;
    private NotapngEpicServerMenuPlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock(new InventoryTestServer());
        plugin = MockBukkit.load(NotapngEpicServerMenuPlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void enderChestRequiresPhysicalOpeningAndUsesTheRealInventory() {
        PlayerMock player = server.addPlayer();
        player.performCommand("ec");
        server.getScheduler().performTicks(2);
        assertNotSame(player.getEnderChest(), player.getOpenInventory().getTopInventory());
        player.openInventory(player.getEnderChest());
        player.closeInventory();
        player.performCommand("ec");
        server.getScheduler().performTicks(2);
        assertNotSame(player.getEnderChest(), player.getOpenInventory().getTopInventory());

        player.setStatistic(Statistic.ENDERCHEST_OPENED, 1);
        player.getEnderChest().setItem(0, new ItemStack(Material.DIAMOND, 3));
        player.performCommand("ec");
        server.getScheduler().performTicks(2);
        assertSame(player.getEnderChest(), player.getOpenInventory().getTopInventory());
        assertEquals(3, player.getOpenInventory().getItem(0).getAmount());
        player.getOpenInventory().getTopInventory().setItem(1, new ItemStack(Material.EMERALD));
        assertEquals(Material.EMERALD, player.getEnderChest().getItem(1).getType());
        player.closeInventory();

        // A new command instance has no in-memory unlock state; player data retains the unlock.
        player.setStatistic(Statistic.ENDERCHEST_OPENED, 0);
        plugin.getCommand("ec").setExecutor(new EnderChestCommand(plugin));
        player.performCommand("ec");
        server.getScheduler().performTicks(2);
        assertSame(player.getEnderChest(), player.getOpenInventory().getTopInventory());
        PlayerMock other = server.addPlayer();
        other.performCommand("ec");
        server.getScheduler().performTicks(2);
        assertNotSame(other.getEnderChest(), other.getOpenInventory().getTopInventory());
    }

    @Test
    void lobbyAndSpawnSendVelocityConnectRequestsForTheCallingPlayer() throws Exception {
        List<byte[]> requests = new ArrayList<>();
        PlayerMock player = new PlayerMock(server, "Traveller") {
            @Override
            public void sendPluginMessage(Plugin source, String channel, byte[] message) {
                assertSame(plugin, source);
                assertEquals("BungeeCord", channel);
                assertTrue(server.getMessenger().isOutgoingChannelRegistered(source, channel));
                requests.add(message.clone());
            }
        };
        server.addPlayer(player);
        for (String command : List.of("lobby", "spawn")) {
            assertTrue(player.performCommand(command));
        }
        server.getScheduler().performTicks(2);
        assertEquals(2, requests.size());
        for (byte[] request : requests) {
            try (var input = new DataInputStream(new ByteArrayInputStream(request))) {
                assertEquals("Connect", input.readUTF());
                assertEquals("lobby", input.readUTF());
                assertEquals(0, input.available());
            }
        }
        assertTrue(server.dispatchCommand(server.getConsoleSender(), "lobby"));
        assertFalse(player.performCommand("lobby anything"));
        server.getScheduler().performTicks(2);
        assertEquals(2, requests.size());
    }
}
