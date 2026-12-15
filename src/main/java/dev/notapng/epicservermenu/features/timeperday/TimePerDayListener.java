package dev.notapng.epicservermenu.features.timeperday;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class TimePerDayListener implements Listener {

    private final TimePerDayManager manager;

    public TimePerDayListener(TimePerDayManager manager) {
        this.manager = manager;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        manager.handlePlayerJoin(event.getPlayer());
    }
}
