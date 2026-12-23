package dev.notapng.epicservermenu.commands;

import java.util.List;
import org.bukkit.NamespacedKey;
import org.bukkit.Statistic;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class EnderChestCommand implements TabExecutor {

    private final JavaPlugin plugin;
    private final NamespacedKey unlocked;

    public EnderChestCommand(JavaPlugin plugin) {
        this.plugin = plugin;
        this.unlocked = new NamespacedKey(plugin, "enderchest-unlocked");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 0) {
            return false;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Dieser Befehl ist nur fuer Spieler verfuegbar.");
            return true;
        }
        player.getScheduler().run(plugin, task -> {
            // The vanilla statistic counts real block openings, including those before installation.
            boolean opened = player.getStatistic(Statistic.ENDERCHEST_OPENED) > 0
                    || player.getPersistentDataContainer().getOrDefault(unlocked, PersistentDataType.BOOLEAN, false);
            if (!opened) {
                player.sendMessage("§cOeffne zuerst mindestens einmal eine echte Enderchest.");
                return;
            }
            player.getPersistentDataContainer().set(unlocked, PersistentDataType.BOOLEAN, true);
            player.openInventory(player.getEnderChest());
        }, null);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
