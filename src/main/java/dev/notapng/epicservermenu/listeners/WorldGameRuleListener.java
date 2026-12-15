package dev.notapng.epicservermenu.listeners;

import dev.notapng.epicservermenu.features.FeatureManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;

public class WorldGameRuleListener implements Listener {

    private final FeatureManager features;

    public WorldGameRuleListener(FeatureManager features) {
        this.features = features;
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        features.applyConfiguredGameRules(event.getWorld());
    }
}
