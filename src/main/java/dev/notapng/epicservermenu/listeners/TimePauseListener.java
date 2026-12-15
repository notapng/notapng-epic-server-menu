package dev.notapng.epicservermenu.listeners;

import dev.notapng.epicservermenu.features.FeatureManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class TimePauseListener implements Listener {

    private final FeatureManager features;

    public TimePauseListener(FeatureManager features) {
        this.features = features;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        features.reconcileTimePause(event.getPlayer(), event.getPlayer().getGameMode());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        features.reconcileTimePauseAfterQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        features.reconcileTimePause(event.getPlayer(), event.getNewGameMode());
    }
}
