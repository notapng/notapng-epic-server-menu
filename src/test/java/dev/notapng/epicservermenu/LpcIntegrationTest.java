package dev.notapng.epicservermenu;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.Set;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.platform.PlayerAdapter;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LpcIntegrationTest {

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void luckPermsServiceEnablesChatRenderingWithoutPlaceholderApi() {
        var server = MockBukkit.mock();
        registerLuckPerms(server);
        MockBukkit.load(NotapngEpicServerMenuPlugin.class);
        var player = server.addPlayer("Alice");
        String text = "<red>Hallo";
        Component message = Component.text(text);
        var event = new AsyncChatEvent(false, player, Set.of(player), ChatRenderer.defaultRenderer(),
                message, message, SignedMessage.system(text, message));

        server.getPluginManager().callEvent(event);

        Component rendered = event.renderer().render(player, player.displayName(), event.message(), player);
        assertEquals("[Admin] Alice » <red>Hallo", PlainTextComponentSerializer.plainText().serialize(rendered));
    }

    @Test
    void toggleDisablesChatAndConnectionHooksAndCanReenableWithoutRestart() throws IOException {
        var server = MockBukkit.mock();
        registerLuckPerms(server);
        var plugin = MockBukkit.load(NotapngEpicServerMenuPlugin.class);
        var player = server.addPlayer("Alice");
        File configFile = new File(plugin.getDataFolder(), "lpc.yml");
        var config = YamlConfiguration.loadConfiguration(configFile);
        config.set("quit-messages.enabled", true);
        config.set("quit-messages.format", "LPC quit");
        config.save(configFile);
        server.dispatchCommand(server.getConsoleSender(), "lpc reload");

        assertTrue(plugin.getConfig().getBoolean("features.lpc"));
        server.dispatchCommand(server.getConsoleSender(), "sigma lpc off");
        ChatRenderer original = ChatRenderer.defaultRenderer();
        var disabled = chat(player, original);
        server.getPluginManager().callEvent(disabled);
        assertSame(original, disabled.renderer());
        assertFalse(disabled.isCancelled());
        var quit = new PlayerQuitEvent(player, Component.text("Original quit"), PlayerQuitEvent.QuitReason.DISCONNECTED);
        server.getPluginManager().callEvent(quit);
        assertEquals(Component.text("Original quit"), quit.quitMessage());

        server.dispatchCommand(server.getConsoleSender(), "sigma lpc on");
        var enabled = chat(player, original);
        server.getPluginManager().callEvent(enabled);
        Component rendered = enabled.renderer().render(player, player.displayName(), enabled.message(), player);
        assertEquals("[Admin] Alice » Hallo", PlainTextComponentSerializer.plainText().serialize(rendered));
        quit = new PlayerQuitEvent(player, Component.text("Original quit"), PlayerQuitEvent.QuitReason.DISCONNECTED);
        server.getPluginManager().callEvent(quit);
        assertEquals("LPC quit", PlainTextComponentSerializer.plainText().serialize(quit.quitMessage()));
    }

    private static AsyncChatEvent chat(PlayerMock player, ChatRenderer renderer) {
        Component message = Component.text("Hallo");
        return new AsyncChatEvent(false, player, Set.of(player), renderer,
                message, message, SignedMessage.system("Hallo", message));
    }

    private static void registerLuckPerms(ServerMock server) {
        var luckPermsPlugin = MockBukkit.createMockPlugin("LuckPerms");
        var meta = stub(CachedMetaData.class, (proxy, method, args) -> switch (method.getName()) {
            case "getPrimaryGroup" -> "default";
            case "getPrefix" -> "<gold>[Admin]</gold> ";
            case "getSuffix", "getMetaValue" -> null;
            case "getPrefixes", "getSuffixes" -> Collections.emptySortedMap();
            default -> throw new AssertionError(method);
        });
        var adapter = stub(PlayerAdapter.class, (proxy, method, args) -> {
            if (method.getName().equals("getMetaData")) {
                return meta;
            }
            throw new AssertionError(method);
        });
        var luckPerms = stub(LuckPerms.class, (proxy, method, args) -> {
            if (method.getName().equals("getPlayerAdapter")) {
                return adapter;
            }
            throw new AssertionError(method);
        });
        server.getServicesManager().register(LuckPerms.class, luckPerms, luckPermsPlugin, ServicePriority.Normal);
    }

    private static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }
}
