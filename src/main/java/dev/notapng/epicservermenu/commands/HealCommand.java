package dev.notapng.epicservermenu.commands;

import java.util.function.Consumer;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class HealCommand implements CommandExecutor {

    private final JavaPlugin plugin;

    public HealCommand(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 1) {
            return false;
        }

        Player target = CommandTarget.findPlayer(sender, args[0]);
        if (target == null) {
            return true;
        }

        Consumer<String> reply = CommandTarget.createReply(plugin, sender, target);
        CommandTarget.runOnTarget(plugin, sender, target, args[0], player -> {
            AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
            if (maxHealth == null) {
                reply.accept("§cDie maximale Gesundheit von " + player.getName()
                        + " konnte nicht ermittelt werden.");
                return;
            }

            player.setHealth(maxHealth.getValue());
            player.setFoodLevel(20);
            player.sendMessage("§aDu wurdest geheilt!");
            if (sender != player) {
                reply.accept("§a" + player.getName() + " wurde geheilt!");
            }
        }, reply);
        return true;
    }
}