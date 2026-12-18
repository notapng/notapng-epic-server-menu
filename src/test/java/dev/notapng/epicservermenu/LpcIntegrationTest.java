package dev.notapng.epicservermenu;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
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
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LpcIntegrationTest {

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void luckPermsServiceEnablesChatRenderingWithoutPlaceholderApi() {
        var server = MockBukkit.mock();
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

    private static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }
}
