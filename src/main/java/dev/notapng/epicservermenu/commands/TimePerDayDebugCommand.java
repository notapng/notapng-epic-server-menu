package dev.notapng.epicservermenu.commands;

import dev.notapng.epicservermenu.features.timeperday.TimePerDayManager;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class TimePerDayDebugCommand implements TabExecutor {

    private final JavaPlugin plugin;
    private final TimePerDayManager manager;

    public TimePerDayDebugCommand(JavaPlugin plugin, TimePerDayManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(TimePerDayManager.DEBUG_PERMISSION)) {
            sender.sendMessage(Component.text(
                    "Dafuer benoetigst du die Berechtigung "
                            + TimePerDayManager.DEBUG_PERMISSION + ".", NamedTextColor.RED));
            return true;
        }
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }
        String subcommand = args[0].toLowerCase(Locale.ROOT);
        if (subcommand.equals("allow")) {
            if (args.length != 1) {
                sender.sendMessage(Component.text(
                        "Verwendung: /tpddebug allow", NamedTextColor.RED));
                return true;
            }
            plugin.getConfig().set("time-per-day.debug-enabled", true);
            plugin.saveConfig();
            sender.sendMessage(Component.text("TimePerDay-Debugmodus aktiviert.", NamedTextColor.GREEN));
            return true;
        }
        if (!plugin.getConfig().getBoolean("time-per-day.debug-enabled", false)) {
            sender.sendMessage(Component.text(
                    "Debugmodus nicht aktiv. Zuerst /tpddebug allow ausfuehren.",
                    NamedTextColor.RED));
            return true;
        }

        switch (subcommand) {
            case "dayover" -> {
                if (args.length != 1) {
                    sender.sendMessage(Component.text(
                            "Verwendung: /tpddebug dayover", NamedTextColor.RED));
                    return true;
                }
                manager.forceDayOverForDebug();
                sender.sendMessage(Component.text(
                        "TimePerDay-Tageswechsel ausgeloest.", NamedTextColor.GREEN));
            }
            case "warn" -> sendWarning(sender, args);
            case "timeout" -> forceTimeout(sender, args);
            default -> sendHelp(sender);
        }
        return true;
    }

    private void sendWarning(CommandSender sender, String[] args) {
        if (args.length != 3) {
            sender.sendMessage(Component.text(
                    "Verwendung: /tpddebug warn <Spieler> <Sekunden>", NamedTextColor.RED));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text(
                    "Spieler '" + args[1] + "' ist nicht online.", NamedTextColor.RED));
            return;
        }
        final long seconds;
        try {
            seconds = Long.parseLong(args[2]);
            if (seconds < 0L) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException exception) {
            sender.sendMessage(Component.text(
                    "Ungueltige Sekunden-Angabe: " + args[2], NamedTextColor.RED));
            return;
        }
        target.getScheduler().run(plugin, task ->
                manager.sendWarningForDebug(target, seconds), null);
        sender.sendMessage(Component.text(
                "Warnung an " + target.getName() + " gesendet.", NamedTextColor.GREEN));
    }

    private void forceTimeout(CommandSender sender, String[] args) {
        if (args.length != 2) {
            sender.sendMessage(Component.text(
                    "Verwendung: /tpddebug timeout <Spieler>", NamedTextColor.RED));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text(
                    "Spieler '" + args[1] + "' ist nicht online.", NamedTextColor.RED));
            return;
        }
        if (!manager.isEnabled()) {
            sender.sendMessage(Component.text(
                    "TimePerDay ist auf diesem Server deaktiviert.", NamedTextColor.RED));
            return;
        }
        Consumer<String> reply = CommandTarget.createReply(plugin, sender, target);
        ScheduledTask task = target.getScheduler().run(plugin, scheduledTask -> {
            boolean triggered = manager.forceTimeoutForDebug(target);
            reply.accept(triggered
                    ? "Debug-Timeout fuer " + target.getName() + " ausgeloest."
                    : "Timeout nicht ausgeloest: Spieler ist whitelisted oder hat Bypass.");
        }, () -> reply.accept(
                "Spieler " + target.getName() + " ist nicht mehr verfuegbar."));
        if (task == null) {
            reply.accept("Spieler " + target.getName() + " ist nicht mehr verfuegbar.");
        }
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(TimePerDayManager.DEBUG_PERMISSION)) {
            return List.of();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return List.of("allow", "dayover", "warn", "timeout").stream()
                    .filter(value -> value.startsWith(prefix))
                    .toList();
        }
        if (args.length == 2
                && (args[0].equalsIgnoreCase("warn") || args[0].equalsIgnoreCase("timeout"))) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .filter(player -> player != null)
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .toList();
        }
        return List.of();
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("=== TimePerDay Debug ===", NamedTextColor.GOLD));
        sender.sendMessage(Component.text(
                "/tpddebug allow - Debugmodus aktivieren", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text(
                "/tpddebug dayover - Tageswechsel ausloesen", NamedTextColor.YELLOW));
        sender.sendMessage(Component.text(
                "/tpddebug warn <Spieler> <Sekunden> - Warnung senden",
                NamedTextColor.YELLOW));
        sender.sendMessage(Component.text(
                "/tpddebug timeout <Spieler> - Timeout simulieren", NamedTextColor.YELLOW));
    }
}
