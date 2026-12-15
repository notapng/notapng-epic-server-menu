package dev.notapng.epicservermenu.features;

import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.entity.Player;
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
        Boolean keepInventory = configuredKeepInventory();
        boolean advanceTime = shouldAdvanceTime();
        for (World world : plugin.getServer().getWorlds()) {
            applyConfiguredGameRules(world, keepInventory, advanceTime);
        }
    }

    public void applyConfiguredGameRules(World world) {
        applyConfiguredGameRules(world, configuredKeepInventory(), shouldAdvanceTime());
    }

    public void reconcileTimePause(Player changedPlayer, GameMode resultingGameMode) {
        if (!isEnabled(Feature.TIME_PAUSE)) {
            return;
        }
        applyTimePauseState(hasOnlineSurvivalPlayer(changedPlayer, resultingGameMode));
    }

    public void reconcileTimePauseAfterQuit(Player quittingPlayer) {
        reconcileTimePause(quittingPlayer, null);
    }

    public void restoreTimeAdvancement() {
        if (isEnabled(Feature.TIME_PAUSE)) {
            applyTimePauseState(true);
        }
    }

    private void applyFeatureState(Feature feature, boolean enabled) {
        switch (feature) {
            case KEEP_INVENTORY -> {
                for (World world : plugin.getServer().getWorlds()) {
                    applyKeepInventory(world, enabled);
                }
            }
            case TIME_PAUSE -> applyTimePauseState(
                    !enabled || hasOnlineSurvivalPlayer(null, null));
            default -> {
            }
        }
    }

    private static void applyConfiguredGameRules(
            World world, Boolean keepInventory, boolean advanceTime) {
        if (keepInventory != null) {
            applyKeepInventory(world, keepInventory);
        }
        applyTimeAdvancement(world, advanceTime);
    }

    private void applyTimePauseState(boolean advanceTime) {
        for (World world : plugin.getServer().getWorlds()) {
            applyTimeAdvancement(world, advanceTime);
        }
    }

    private static void applyTimeAdvancement(World world, boolean advanceTime) {
        if (!world.setGameRule(GameRules.ADVANCE_TIME, advanceTime)) {
            throw new IllegalStateException(
                    "Could not set advanceTime for world '" + world.getName() + "'");
        }
    }

    private static void applyKeepInventory(World world, boolean enabled) {
        if (!world.setGameRule(GameRules.KEEP_INVENTORY, enabled)) {
            throw new IllegalStateException(
                    "Could not set keepInventory for world '" + world.getName() + "'");
        }
    }

    private boolean shouldAdvanceTime() {
        return !isEnabled(Feature.TIME_PAUSE)
                || hasOnlineSurvivalPlayer(null, null);
    }

    private boolean hasOnlineSurvivalPlayer(Player changedPlayer, GameMode resultingGameMode) {
        if (changedPlayer != null && resultingGameMode == GameMode.SURVIVAL) {
            return true;
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player == null
                    || changedPlayer != null
                    && player.getUniqueId().equals(changedPlayer.getUniqueId())) {
                continue;
            }
            if (player.getGameMode() == GameMode.SURVIVAL) {
                return true;
            }
        }
        return false;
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
