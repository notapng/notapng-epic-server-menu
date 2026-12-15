package dev.notapng.epicservermenu.commands;

import java.util.function.Consumer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class FlyCommand implements CommandExecutor {

    private final JavaPlugin plugin;

    public FlyCommand(JavaPlugin plugin) {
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
            boolean isFlying = player.getAllowFlight();
            player.setAllowFlight(!isFlying);
            String state = isFlying ? "§cdeaktiviert" : "§aaktiviert";
            player.sendMessage("§aFliegen " + state + "!");
            if (sender != player) {
                reply.accept("§aFliegen für " + player.getName() + " " + state + "!");
            }
        }, reply);
        return true;
    }
}