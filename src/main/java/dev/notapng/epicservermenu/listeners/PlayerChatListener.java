package dev.notapng.epicservermenu.listeners;

import dev.notapng.epicservermenu.NotapngEpicServerMenuPlugin;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class PlayerChatListener implements Listener {

    private final NotapngEpicServerMenuPlugin plugin;

    public PlayerChatListener(NotapngEpicServerMenuPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncChatEvent event) {
        String playerName = event.getPlayer().getName();
        String plainMessage = PlainTextComponentSerializer.plainText().serialize(event.message());
        plugin.getLogger().info(() -> playerName + " schrieb: " + plainMessage);
    }
}