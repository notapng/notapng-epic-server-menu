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

    public boolean isMobDamageEnabled(Feature feature) {
        synchronized (plugin.getConfig()) {
            return plugin.getConfig().getBoolean(path(feature) + "-damage", true);
        }
    }

    public boolean toggleMobDamage(Feature feature) {
        synchronized (plugin.getConfig()) {
            boolean enabled = !isMobDamageEnabled(feature);
            plugin.getConfig().set(path(feature) + "-damage", enabled);
            plugin.saveConfig();
            return enabled;
        }
    }

    public int sleepingPercentage() {
        synchronized (plugin.getConfig()) {
            return Math.clamp(plugin.getConfig().getInt("sleep-vote.percentage", 50), 1, 100);
        }
    }

    public void setSleepingPercentage(int percentage) {
        if (percentage < 1 || percentage > 100) {
            throw new IllegalArgumentException("Sleeping percentage must be between 1 and 100");
        }
        synchronized (plugin.getConfig()) {
            plugin.getConfig().set("sleep-vote.percentage", percentage);
            plugin.saveConfig();
        }
        scheduleSleepVote(false);
    }

    public int cycleSleepingPercentage() {
        int current = sleepingPercentage();
        int next = 1;
        for (int percentage : new int[] {1, 25, 50, 75, 100}) {
            if (percentage > current) {
                next = percentage;
                break;
            }
        }
        setSleepingPercentage(next);
        return next;
    }

    public void applyConfiguredGameRules() {
        Boolean keepInventory = configuredKeepInventory();
        for (World world : plugin.getServer().getWorlds()) {
            applyConfiguredGameRules(world, keepInventory);
        }
        scheduleSleepVote(false);
    }

    public void applyConfiguredGameRules(World world) {
        applyConfiguredGameRules(world, configuredKeepInventory());
        plugin.getServer().getGlobalRegionScheduler().run(plugin, task -> applySleepVote(world, false));
    }

    private void applyFeatureState(Feature feature, boolean enabled) {
        switch (feature) {
            case KEEP_INVENTORY -> {
                for (World world : plugin.getServer().getWorlds()) {
                    applyKeepInventory(world, enabled);
                }
            }
            case SLEEP_VOTE -> scheduleSleepVote(true);
            default -> {
            }
        }
    }

    private void scheduleSleepVote(boolean resetWhenDisabled) {
        plugin.getServer().getGlobalRegionScheduler().run(plugin, task -> {
            for (World world : plugin.getServer().getWorlds()) {
                applySleepVote(world, resetWhenDisabled);
            }
        });
    }

    private void applySleepVote(World world, boolean resetWhenDisabled) {
        boolean enabled = isEnabled(Feature.SLEEP_VOTE);
        if (enabled || resetWhenDisabled) {
            world.setGameRule(GameRules.PLAYERS_SLEEPING_PERCENTAGE, enabled ? sleepingPercentage() : 100);
        }
    }

    private static void applyConfiguredGameRules(World world, Boolean keepInventory) {
        if (keepInventory != null) {
            applyKeepInventory(world, keepInventory);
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
