package dev.notapng.epicservermenu.commands;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

final class CommandTarget {

    private CommandTarget() {
    }

    static Player findPlayer(CommandSender sender, String name) {
        Player target = Bukkit.getPlayer(name);
        if (target == null) {
            sender.sendMessage("§cSpieler nicht gefunden.");
        }
        return target;
    }

    static Consumer<String> createReply(JavaPlugin plugin, CommandSender sender, Player target) {
        if (sender == target) {
            return message -> sender.sendMessage(message);
        }
        if (sender instanceof Player player) {
            return message -> player.getScheduler().run(
                    plugin, task -> player.sendMessage(message), () -> { });
        }
        if (sender instanceof BlockCommandSender blockSender) {
            Location location = blockSender.getBlock().getLocation();
            return message -> plugin.getServer().getRegionScheduler().run(
                    plugin, location, task -> sender.sendMessage(message));
        }
        return message -> plugin.getServer().getGlobalRegionScheduler().run(
                plugin, task -> sender.sendMessage(message));
    }

    static Consumer<Component> createComponentReply(
            JavaPlugin plugin, CommandSender sender, Player target) {
        var reply = createDeferredComponentReply(plugin, sender, target);
        return message -> reply.accept(() -> message);
    }

    static Consumer<Supplier<Component>> createDeferredComponentReply(
            JavaPlugin plugin, CommandSender sender, Player target) {
        if (sender == target) {
            return message -> sender.sendMessage(message.get());
        }
        if (sender instanceof Player player) {
            return message -> player.getScheduler().run(
                    plugin, task -> player.sendMessage(message.get()), () -> { });
        }
        if (sender instanceof BlockCommandSender blockSender) {
            Location location = blockSender.getBlock().getLocation();
            return message -> plugin.getServer().getRegionScheduler().run(
                    plugin, location, task -> sender.sendMessage(message.get()));
        }
        return message -> plugin.getServer().getGlobalRegionScheduler().run(
                plugin, task -> sender.sendMessage(message.get()));
    }

    static void runOnTarget(
            JavaPlugin plugin,
            CommandSender sender,
            Player target,
            String targetName,
            Consumer<Player> action,
            Consumer<String> reply) {
        if (sender == target) {
            action.accept(target);
            return;
        }

        Runnable retired = () -> reply.accept("§cSpieler " + targetName + " ist nicht mehr verfügbar.");
        if (target.getScheduler().run(plugin, task -> action.accept(target), retired) == null) {
            retired.run();
        }
    }
}
