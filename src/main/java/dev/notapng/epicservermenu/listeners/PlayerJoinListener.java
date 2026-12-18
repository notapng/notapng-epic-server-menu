package dev.notapng.epicservermenu.listeners;

import dev.notapng.epicservermenu.NotapngEpicServerMenuPlugin;
import dev.notapng.epicservermenu.UpdateChecker;
import dev.notapng.epicservermenu.features.Feature;
import dev.notapng.epicservermenu.features.FeatureManager;
import dev.notapng.epicservermenu.messages.ConfiguredMessages;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Recipe;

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
            giveAllRecipes(player);
        }

        String customMessage;
        String broadcastMessage;
        String enabledFeatures;
        synchronized (plugin.getConfig()) {
            customMessage = plugin.getConfig().getString("join-message");
            broadcastMessage = plugin.getConfig().getString(
                    "join-broadcast-message", "&6%player% hat den Server betreten!");
            enabledFeatures = Arrays.stream(Feature.values())
                    .filter(features::isEnabled)
                    .map(Feature::displayName)
                    .collect(Collectors.joining(", "));
        }
        Map<String, String> playerPlaceholder = Map.of("player", player.getName());
        Component welcome = customMessage == null || customMessage.isEmpty()
                ? ConfiguredMessages.component(plugin, "join-message",
                        "&eWillkommen auf dem Server, %player%!", playerPlaceholder)
                : ConfiguredMessages.component(plugin, "join-message",
                        "&aWillkommen, %player%!", playerPlaceholder);
        if (!enabledFeatures.isEmpty()) {
            Component featureSummary = ConfiguredMessages.component(plugin, "messages.join-active-features",
                    "&7Aktive Serverfunktionen: &a%features%", Map.of("features", enabledFeatures));
            if (!featureSummary.equals(Component.empty())) {
                welcome = Component.empty().append(welcome).append(Component.newline()).append(featureSummary);
            }
        }
        player.sendMessage(welcome);

        event.joinMessage(broadcastMessage == null || broadcastMessage.isEmpty()
                ? null
                : ConfiguredMessages.component(plugin, "join-broadcast-message",
                        "&6%player% hat den Server betreten!", playerPlaceholder));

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

    private void giveAllRecipes(Player player) {
        String playerName = player.getName();
        plugin.getServer().getGlobalRegionScheduler().run(plugin, task -> {
            List<NamespacedKey> recipeKeys = new ArrayList<>();
            Iterator<Recipe> recipes = plugin.getServer().recipeIterator();
            while (recipes.hasNext()) {
                if (recipes.next() instanceof Keyed keyedRecipe) {
                    recipeKeys.add(keyedRecipe.getKey());
                }
            }
            List<NamespacedKey> allRecipeKeys = List.copyOf(recipeKeys);
            Runnable retired = () -> plugin.getLogger().warning(
                    "Alle Rezepte konnten " + playerName + " beim ersten Beitritt nicht gegeben werden.");
            ScheduledTask scheduledTask = player.getScheduler().run(
                    plugin, entityTask -> player.discoverRecipes(allRecipeKeys), retired);
            if (scheduledTask == null) {
                retired.run();
            }
        });
    }
}