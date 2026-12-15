package dev.notapng.epicservermenu.listeners;

import dev.notapng.epicservermenu.NotapngEpicServerMenuPlugin;
import dev.notapng.epicservermenu.UpdateChecker;
import dev.notapng.epicservermenu.features.Feature;
import dev.notapng.epicservermenu.features.FeatureManager;
import dev.notapng.epicservermenu.messages.ConfiguredMessages;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class PlayerJoinListener implements Listener {

    private final NotapngEpicServerMenuPlugin plugin;
    private final FeatureManager features;

    public PlayerJoinListener(NotapngEpicServerMenuPlugin plugin, FeatureManager features) {
        this.plugin = plugin;
        this.features = features;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPlayedBefore() && features.isEnabled(Feature.FIRST_JOIN_RECIPES)) {
            boolean commandSucceeded = Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                    "recipe give " + player.getName() + " *");
            if (!commandSucceeded) {
                plugin.getLogger().warning("Alle Rezepte konnten " + player.getName()
                        + " beim ersten Beitritt nicht gegeben werden.");
            }
        }

        String customMessage = plugin.getConfig().getString("join-message");
        if (customMessage != null && !customMessage.isEmpty()) {
            player.sendMessage(ConfiguredMessages.component(
                    plugin, "join-message", "&aWillkommen, %player%!", Map.of("player", player.getName())));
        } else {
            player.sendMessage(ConfiguredMessages.component(
                    plugin, "join-message", "&eWillkommen auf dem Server, %player%!",
                    Map.of("player", player.getName())));
        }

        String broadcastMessage = plugin.getConfig().getString(
                "join-broadcast-message", "&6%player% hat den Server betreten!");
        event.joinMessage(broadcastMessage == null || broadcastMessage.isEmpty()
                ? null
                : ConfiguredMessages.component(plugin, "join-broadcast-message",
                        "&6%player% hat den Server betreten!", Map.of("player", player.getName())));

        String latestVersion = plugin.getAvailableUpdateVersion();
        if (player.isOp() && latestVersion != null) {
            player.sendMessage(ConfiguredMessages.component(plugin,
                    "update-check.operator-join-message",
                    "&eEs gibt eine neue Version: %latest% (installiert: %current%). Download: %url%",
                    Map.of(
                            "latest", latestVersion,
                            "current", plugin.getPluginMeta().getVersion(),
                            "url", UpdateChecker.DEFAULT_LATEST_RELEASE)));
        }
    }
}