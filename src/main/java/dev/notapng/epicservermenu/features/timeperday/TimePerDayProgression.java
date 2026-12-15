package dev.notapng.epicservermenu.features.timeperday;

import java.util.HashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

final class TimePerDayProgression {

    private final TimePerDayManager manager;

    TimePerDayProgression(TimePerDayManager manager) {
        this.manager = manager;
    }

    void reloadSpawnKits() {
        NavigableMap<Integer, Map<Material, Integer>> kits = new TreeMap<>();
        var root = manager.plugin.getConfig().getConfigurationSection(
                "time-per-day.progression.spawn-kits");
        if (root != null) {
            for (String levelKey : root.getKeys(false)) {
                int level;
                try {
                    level = Integer.parseInt(levelKey);
                } catch (NumberFormatException exception) {
                    manager.plugin.getLogger().warning(
                            "Ungueltige TimePerDay-Kit-Stufe in config.yml: " + levelKey);
                    continue;
                }

                var section = root.getConfigurationSection(levelKey);
                if (section == null) {
                    continue;
                }

                Map<Material, Integer> kit = new HashMap<>();
                for (String materialKey : section.getKeys(false)) {
                    Material material = Material.matchMaterial(materialKey);
                    if (material == null) {
                        manager.plugin.getLogger().warning(
                                "Ungueltiges Material im TimePerDay-Kit "
                                        + level + ": " + materialKey);
                        continue;
                    }
                    kit.put(material, Math.max(1, section.getInt(materialKey, 1)));
                }
                if (!kit.isEmpty()) {
                    kits.put(level, kit);
                }
            }
        }
        manager.spawnKits = kits;
    }

    int getBestKitLevelFor(double level) {
        int best = 0;
        for (Integer threshold : manager.spawnKits.keySet()) {
            if (level >= threshold) {
                best = threshold;
            }
        }
        return best;
    }

    boolean grantDailyKit(Player player) {
        UUID uuid = player.getUniqueId();
        if (manager.isExempt(player)) {
            return false;
        }
        if (manager.currentDate.equals(manager.lastKitClaimDate.getOrDefault(uuid, ""))) {
            return false;
        }

        int kitLevel = getBestKitLevelFor(manager.getTotalLevel(uuid));
        if (kitLevel <= 0) {
            return false;
        }
        Map<Material, Integer> kit = manager.spawnKits.get(kitLevel);
        if (kit == null || kit.isEmpty()) {
            return false;
        }

        for (Map.Entry<Material, Integer> entry : kit.entrySet()) {
            player.getInventory().addItem(new ItemStack(entry.getKey(), entry.getValue()))
                    .values()
                    .forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
        }
        manager.lastKitClaimDate.put(uuid, manager.currentDate);
        manager.markDirty();
        return true;
    }

    double finalizeSessionProgress(Player player) {
        if (manager.isExempt(player)) {
            if (manager.sessionPoints.remove(player.getUniqueId()) != null) {
                manager.markDirty();
            }
            return 0.0D;
        }
        return finalizeSessionProgress(
                player.getUniqueId(), calculateInventorySessionPoints(player));
    }

    double finalizeSessionProgress(UUID uuid) {
        return finalizeSessionProgress(uuid, manager.sessionPoints.getOrDefault(uuid, 0.0D));
    }

    double finalizeSessionProgress(UUID uuid, double gained) {
        if (gained > 0.0D) {
            manager.totalLevel.merge(uuid, gained, Double::sum);
        }
        manager.sessionPoints.remove(uuid);
        manager.markDirty();
        return gained;
    }

    double calculateInventorySessionPoints(Player player) {
        if (manager.isExempt(player)) {
            return 0.0D;
        }
        double itemPoints = calculateItemPoints(player.getInventory().getStorageContents())
                + calculateItemPoints(player.getInventory().getArmorContents())
                + calculateItemPoints(new ItemStack[]{player.getInventory().getItemInOffHand()})
                + calculateItemPoints(player.getEnderChest().getContents());
        return itemPoints + player.getLevel() * readExperienceLevelFactor();
    }

    private double calculateItemPoints(ItemStack[] contents) {
        double total = 0.0D;
        for (ItemStack item : contents) {
            if (item == null || item.getType() == Material.AIR) {
                continue;
            }
            double itemLevel = readItemLevel(item.getType());
            if (itemLevel > 0.0D) {
                total += itemLevel * item.getAmount();
            }
        }
        return total;
    }

    private double readItemLevel(Material material) {
        String path = "time-per-day.progression.items." + material.name();
        if (manager.plugin.getConfig().isConfigurationSection(path)) {
            return Math.max(0.0D, manager.plugin.getConfig()
                    .getDouble(path + ".level", 0.0D));
        }
        return 0.0D;
    }

    private double readExperienceLevelFactor() {
        return Math.max(0.0D, manager.plugin.getConfig().getDouble(
                "time-per-day.progression.items.EXPERIENCE.level-per-level", 0.2D));
    }
}
