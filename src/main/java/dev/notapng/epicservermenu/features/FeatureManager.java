package dev.notapng.epicservermenu.features;

import org.bukkit.plugin.java.JavaPlugin;

public class FeatureManager {

    private final JavaPlugin plugin;

    public FeatureManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled(Feature feature) {
        synchronized (plugin.getConfig()) {
            return plugin.getConfig().getBoolean(path(feature), feature.defaultEnabled());
        }
    }

    public void setEnabled(Feature feature, boolean enabled) {
        synchronized (plugin.getConfig()) {
            plugin.getConfig().set(path(feature), enabled);
            plugin.saveConfig();
        }
    }

    public boolean toggle(Feature feature) {
        synchronized (plugin.getConfig()) {
            boolean enabled = !plugin.getConfig().getBoolean(path(feature), feature.defaultEnabled());
            plugin.getConfig().set(path(feature), enabled);
            plugin.saveConfig();
            return enabled;
        }
    }

    public boolean isCreeperDamageEnabled() {
        synchronized (plugin.getConfig()) {
            return plugin.getConfig().getBoolean("features.no-creeper-grief-damage", true);
        }
    }

    public boolean toggleCreeperDamage() {
        synchronized (plugin.getConfig()) {
            boolean enabled = !plugin.getConfig().getBoolean("features.no-creeper-grief-damage", true);
            plugin.getConfig().set("features.no-creeper-grief-damage", enabled);
            plugin.saveConfig();
            return enabled;
        }
    }

    private static String path(Feature feature) {
        return "features." + feature.id();
    }
}
