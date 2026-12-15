package dev.notapng.epicservermenu.features;

import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

public class FeatureManager {

    private final JavaPlugin plugin;

    public FeatureManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isEnabled(Feature feature) {
        synchronized (plugin.getConfig()) {
            return isEnabledInConfig(feature);
        }
    }

    public void setEnabled(Feature feature, boolean enabled) {
        synchronized (plugin.getConfig()) {
            plugin.getConfig().set(path(feature), enabled);
            plugin.saveConfig();
        }
        applyFeatureState(feature, enabled);
    }

    public boolean toggle(Feature feature) {
        boolean enabled;
        synchronized (plugin.getConfig()) {
            enabled = !isEnabledInConfig(feature);
            plugin.getConfig().set(path(feature), enabled);
            plugin.saveConfig();
        }
        applyFeatureState(feature, enabled);
        return enabled;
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

    public void applyConfiguredGameRules() {
        Boolean enabled = configuredKeepInventory();
        if (enabled == null) {
            return;
        }
        for (World world : plugin.getServer().getWorlds()) {
            applyKeepInventory(world, enabled);
        }
    }

    public void applyConfiguredGameRules(World world) {
        Boolean enabled = configuredKeepInventory();
        if (enabled != null) {
            applyKeepInventory(world, enabled);
        }
    }

    private void applyFeatureState(Feature feature, boolean enabled) {
        if (feature != Feature.KEEP_INVENTORY) {
            return;
        }
        for (World world : plugin.getServer().getWorlds()) {
            applyKeepInventory(world, enabled);
        }
    }

    private static void applyKeepInventory(World world, boolean enabled) {
        if (!world.setGameRule(GameRules.KEEP_INVENTORY, enabled)) {
            throw new IllegalStateException(
                    "Could not set keepInventory for world '" + world.getName() + "'");
        }
    }

    private Boolean configuredKeepInventory() {
        synchronized (plugin.getConfig()) {
            String path = path(Feature.KEEP_INVENTORY);
            if (!plugin.getConfig().contains(path, true)) {
                return null;
            }
            return plugin.getConfig().getBoolean(path, Feature.KEEP_INVENTORY.defaultEnabled());
        }
    }

    private boolean isEnabledInConfig(Feature feature) {
        String path = path(feature);
        if (feature == Feature.KEEP_INVENTORY
                && !plugin.getConfig().contains(path, true)) {
            boolean foundWorld = false;
            for (World world : plugin.getServer().getWorlds()) {
                foundWorld = true;
                if (!Boolean.TRUE.equals(
                        world.getGameRuleValue(GameRules.KEEP_INVENTORY))) {
                    return false;
                }
            }
            return foundWorld;
        }
        return plugin.getConfig().getBoolean(path, feature.defaultEnabled());
    }

    private static String path(Feature feature) {
        return "features." + feature.id();
    }
}
