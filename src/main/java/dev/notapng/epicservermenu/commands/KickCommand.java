package dev.notapng.epicservermenu.commands;

import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class KickCommand implements CommandExecutor {

    private final JavaPlugin plugin;

    public KickCommand(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length < 2) {
            return false;
        }

        Player target = CommandTarget.findPlayer(sender, args[0]);
        if (target == null) {
            return true;
        }
        String reason = String.join(" ", args).substring(args[0].length()).trim();
        Consumer<String> reply = CommandTarget.createReply(plugin, sender, target);
        CommandTarget.runOnTarget(plugin, sender, target, args[0], player -> {
            player.kick(Component.text("Du wurdest vom Server gekickt: " + reason, NamedTextColor.RED));
            if (sender != player) {
                reply.accept("§aSpieler " + player.getName() + " wurde gekickt.");
            }
        }, reply);
        return true;
    }
}