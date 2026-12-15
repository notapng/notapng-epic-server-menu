package dev.notapng.epicservermenu.commands;

import dev.notapng.epicservermenu.listeners.BoomDamageListener;
import java.util.function.Consumer;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class JumpscareCommand implements CommandExecutor {

    private final JavaPlugin plugin;
    private final BoomDamageListener damageListener;

    public JumpscareCommand(JavaPlugin plugin, BoomDamageListener damageListener) {
        this.plugin = plugin;
        this.damageListener = damageListener;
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
            Location location = player.getLocation();
            World world = location.getWorld();
            if (world == null) {
                reply.accept("§cDer Standort von " + player.getName() + " konnte nicht ermittelt werden.");
                return;
            }
            if (!damageListener.createExplosion(world, location, 3.0f, false)) {
                reply.accept("§cDer Jumpscare bei " + player.getName() + " konnte nicht ausgelöst werden.");
                return;
            }
            player.sendMessage("§cBOOM!");
            if (sender != player) {
                reply.accept("§aJumpscare bei " + player.getName() + " ausgelöst.");
            }
        }, reply);
        return true;
    }
}
