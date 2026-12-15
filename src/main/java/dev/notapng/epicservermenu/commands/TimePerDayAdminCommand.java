package dev.notapng.epicservermenu.commands;

import dev.notapng.epicservermenu.features.timeperday.TimePerDayManager;
import dev.notapng.epicservermenu.features.timeperday.TimePerDaySnapshot;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class TimePerDayAdminCommand implements TabExecutor {

    private final JavaPlugin plugin;
    private final TimePerDayManager manager;

    public TimePerDayAdminCommand(JavaPlugin plugin, TimePerDayManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(TimePerDayManager.ADMIN_PERMISSION)) {
            sender.sendMessage(error(
                    "Dafuer benoetigst du die Berechtigung "
                            + TimePerDayManager.ADMIN_PERMISSION + "."));
            return true;
        }
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "set" -> setLimit(sender, args);
            case "info" -> showInfo(sender, args);
            case "setlevel" -> setLevel(sender, args);
            case "addlevel" -> addLevel(sender, args);
            case "reset" -> resetEverything(sender, args);
            case "resetplayer" -> resetPlayer(sender, args);
            case "setdefault" -> setDefault(sender, args);
            case "whitelist" -> setWhitelist(sender, args);
            case "reload" -> reload(sender, args);
            default -> sendHelp(sender);
        }
        return true;
    }

    private void setLimit(CommandSender sender, String[] args) {
        if (args.length != 3) {
            sender.sendMessage(error("Verwendung: /tpdadmin set <Spieler> <Minuten>"));
            return;
        }
        OfflinePlayer target = findPlayer(sender, args[1]);
        if (target == null) {
            return;
        }
        Long minutes = positiveLong(sender, args[2]);
        if (minutes == null) {
            return;
        }
        manager.setLimit(target.getUniqueId(), minutes * 60L);
        sender.sendMessage(Component.text(
                "Tageslimit fuer " + playerName(target) + " auf " + minutes
                        + " Minuten gesetzt.",
                NamedTextColor.GREEN));
    }

    private void showInfo(CommandSender sender, String[] args) {
        if (args.length > 2) {
            sender.sendMessage(error("Verwendung: /tpdadmin info [Spieler]"));
            return;
        }
        OfflinePlayer target;
        if (args.length == 2) {
            target = findPlayer(sender, args[1]);
            if (target == null) {
                return;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(error("Verwendung: /tpdadmin info <Spieler>"));
            return;
        }

        Player onlineTarget = target.getPlayer();
        if (onlineTarget != null && sender != onlineTarget) {
            Consumer<Component> reply = CommandTarget.createComponentReply(
                    plugin, sender, onlineTarget);
            String targetName = playerName(target);
            ScheduledTask task = onlineTarget.getScheduler().run(plugin, scheduledTask -> {
                TimePerDaySnapshot onlineSnapshot = manager.getSnapshot(onlineTarget);
                double progressLevel = manager.getProgressLevel(onlineTarget);
                sendPlayerInfo(reply, targetName, onlineSnapshot, progressLevel);
            }, () -> reply.accept(error(
                    "Spieler " + targetName + " ist nicht mehr verfuegbar.")));
            if (task == null) {
                reply.accept(error("Spieler " + targetName + " ist nicht mehr verfuegbar."));
            }
            return;
        }

        if (onlineTarget != null) {
            sendPlayerInfo(
                    sender::sendMessage,
                    playerName(target),
                    manager.getSnapshot(onlineTarget),
                    manager.getProgressLevel(onlineTarget));
            return;
        }

        TimePerDaySnapshot snapshot = manager.getSnapshot(target.getUniqueId(), false);
        sendPlayerInfo(
                sender::sendMessage,
                playerName(target),
                snapshot,
                snapshot.totalLevel() + snapshot.sessionPoints());
    }

    private void setLevel(CommandSender sender, String[] args) {
        if (args.length != 3) {
            sender.sendMessage(error("Verwendung: /tpdadmin setlevel <Spieler> <Level>"));
            return;
        }
        OfflinePlayer target = findPlayer(sender, args[1]);
        Double level = finiteDouble(sender, args[2], true);
        if (target == null || level == null) {
            return;
        }
        manager.setTotalLevel(target.getUniqueId(), level);
        sender.sendMessage(Component.text(
                "Gesamtlevel von " + playerName(target) + " auf "
                        + TimePerDayManager.formatLevel(level) + " gesetzt.",
                NamedTextColor.GREEN));
    }

    private void addLevel(CommandSender sender, String[] args) {
        if (args.length != 3) {
            sender.sendMessage(error("Verwendung: /tpdadmin addlevel <Spieler> <Level>"));
            return;
        }
        OfflinePlayer target = findPlayer(sender, args[1]);
        Double amount = finiteDouble(sender, args[2], false);
        if (target == null || amount == null) {
            return;
        }
        manager.addTotalLevel(target.getUniqueId(), amount);
        sender.sendMessage(Component.text(
                "Gesamtlevel von " + playerName(target) + " um "
                        + TimePerDayManager.formatLevel(amount) + " erhoeht.",
                NamedTextColor.GREEN));
    }

    private void resetEverything(CommandSender sender, String[] args) {
        if (args.length != 1) {
            sender.sendMessage(error("Verwendung: /tpdadmin reset"));
            return;
        }
        manager.resetEverything();
        sender.sendMessage(Component.text(
                "TimePerDay-Zeiten, Limits, Levels und Spielerzustaende wurden global zurueckgesetzt.",
                NamedTextColor.GREEN));
    }

    private void resetPlayer(CommandSender sender, String[] args) {
        if (args.length != 2) {
            sender.sendMessage(error("Verwendung: /tpdadmin resetplayer <Spieler>"));
            return;
        }
        OfflinePlayer target = findPlayer(sender, args[1]);
        if (target == null) {
            return;
        }
        manager.resetPlayerTime(target.getUniqueId());
        sender.sendMessage(Component.text(
                "Heutige TimePerDay-Spielzeit fuer " + playerName(target)
                        + " wurde zurueckgesetzt.",
                NamedTextColor.GREEN));
    }

    private void setDefault(CommandSender sender, String[] args) {
        if (args.length != 2) {
            sender.sendMessage(error("Verwendung: /tpdadmin setdefault <Minuten>"));
            return;
        }
        Long minutes = positiveLong(sender, args[1]);
        if (minutes == null) {
            return;
        }
        manager.setDefaultLimitSeconds(minutes * 60L);
        sender.sendMessage(Component.text(
                "Standard-Spielzeitlimit auf " + minutes + " Minuten/Tag gesetzt.",
                NamedTextColor.GREEN));
    }

    private void setWhitelist(CommandSender sender, String[] args) {
        if (args.length != 3) {
            sender.sendMessage(error(
                    "Verwendung: /tpdadmin whitelist <add|remove> <Spieler>"));
            return;
        }
        OfflinePlayer target = findPlayer(sender, args[2]);
        if (target == null) {
            return;
        }
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "add" -> manager.setWhitelisted(target.getUniqueId(), true);
            case "remove" -> manager.setWhitelisted(target.getUniqueId(), false);
            default -> {
                sender.sendMessage(error(
                        "Verwendung: /tpdadmin whitelist <add|remove> <Spieler>"));
                return;
            }
        }
        boolean whitelisted = manager.isWhitelisted(target.getUniqueId());
        sender.sendMessage(Component.text(
                playerName(target) + (whitelisted
                        ? " wurde zur TimePerDay-Whitelist hinzugefuegt."
                        : " wurde von der TimePerDay-Whitelist entfernt."),
                whitelisted ? NamedTextColor.GREEN : NamedTextColor.YELLOW));
    }

    private void reload(CommandSender sender, String[] args) {
        if (args.length != 1) {
            sender.sendMessage(error("Verwendung: /tpdadmin reload"));
            return;
        }
        plugin.reloadConfig();
        manager.reload();
        sender.sendMessage(Component.text(
                "TimePerDay-Konfiguration und Daten wurden neu geladen.", NamedTextColor.GREEN));
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(TimePerDayManager.ADMIN_PERMISSION)) {
            return List.of();
        }
        if (args.length == 1) {
            return filter(List.of(
                    "set", "info", "setlevel", "addlevel", "reset", "resetplayer",
                    "setdefault", "whitelist", "reload"), args[0]);
        }
        if (args.length == 2) {
            return switch (args[0].toLowerCase(Locale.ROOT)) {
                case "set", "info", "setlevel", "addlevel", "resetplayer" ->
                        knownPlayerNames(args[1]);
                case "whitelist" -> filter(List.of("add", "remove"), args[1]);
                default -> List.of();
            };
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("whitelist")) {
            return knownPlayerNames(args[2]);
        }
        return List.of();
    }

    private OfflinePlayer findPlayer(CommandSender sender, String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online;
        }
        OfflinePlayer target = Arrays.stream(Bukkit.getOfflinePlayers())
                .filter(player -> player != null
                        && playerName(player).equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
        if (target == null) {
            sender.sendMessage(error("Spieler '" + name + "' nicht gefunden."));
        }
        return target;
    }

    private Long positiveLong(CommandSender sender, String value) {
        try {
            long parsed = Long.parseLong(value);
            if (parsed < 1L || parsed > Integer.MAX_VALUE) {
                throw new NumberFormatException();
            }
            return parsed;
        } catch (NumberFormatException exception) {
            sender.sendMessage(error("Ungueltige Minuten-Angabe: " + value));
            return null;
        }
    }

    private Double finiteDouble(CommandSender sender, String value, boolean allowZero) {
        try {
            double parsed = Double.parseDouble(value);
            if (!Double.isFinite(parsed) || parsed < 0.0D || !allowZero && parsed == 0.0D) {
                throw new NumberFormatException();
            }
            return parsed;
        } catch (NumberFormatException exception) {
            sender.sendMessage(error("Ungueltiger Level-Wert: " + value));
            return null;
        }
    }

    private List<String> knownPlayerNames(String prefix) {
        String normalized = prefix.toLowerCase(Locale.ROOT);
        return Arrays.stream(Bukkit.getOfflinePlayers())
                .map(OfflinePlayer::getName)
                .filter(name -> name != null && name.toLowerCase(Locale.ROOT).startsWith(normalized))
                .distinct()
                .collect(Collectors.toList());
    }

    private static List<String> filter(List<String> values, String prefix) {
        return values.stream()
                .filter(value -> value.startsWith(prefix.toLowerCase(Locale.ROOT)))
                .toList();
    }

    private static String playerName(OfflinePlayer player) {
        String name = player.getName();
        return name == null ? player.getUniqueId().toString() : name;
    }

    private static Component error(String message) {
        return Component.text(message, NamedTextColor.RED);
    }

    private static Component info(String label, String value) {
        return Component.text(label + ": ", NamedTextColor.GRAY)
                .append(Component.text(value, NamedTextColor.WHITE));
    }

    private static void sendPlayerInfo(
            Consumer<Component> reply,
            String targetName,
            TimePerDaySnapshot snapshot,
            double progressLevel) {
        reply.accept(Component.text(
                "--- Spielzeitinfo: " + targetName + " ---", NamedTextColor.GOLD));
        reply.accept(info("Gespielt heute", TimePerDayManager.formatTime(snapshot.played())));
        reply.accept(info("Tageslimit", snapshot.unlimited()
                ? "Unbegrenzt" : TimePerDayManager.formatTime(snapshot.limit())));
        reply.accept(info("Verbleibend", snapshot.unlimited()
                ? "Unbegrenzt" : TimePerDayManager.formatTime(snapshot.remaining())));
        reply.accept(info(
                "Session-Punkte", TimePerDayManager.formatLevel(snapshot.sessionPoints())));
        reply.accept(info(
                "Gesamtlevel", TimePerDayManager.formatLevel(snapshot.totalLevel())));
        reply.accept(info(
                "Progress-Level", TimePerDayManager.formatLevel(progressLevel)));
        reply.accept(info("Whitelist (unbegrenzt)", snapshot.whitelisted() ? "Ja" : "Nein"));
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("=== TimePerDay Befehle ===", NamedTextColor.GOLD));
        help(sender, "/tpdadmin set <Spieler> <Minuten>", "Individuelles Tageslimit setzen");
        help(sender, "/tpdadmin info [Spieler]", "Spielzeitinfo anzeigen");
        help(sender, "/tpdadmin setlevel <Spieler> <Level>", "Gesamtlevel setzen");
        help(sender, "/tpdadmin addlevel <Spieler> <Level>", "Gesamtlevel erhoehen");
        help(sender, "/tpdadmin reset", "Alle TimePerDay-Werte und Spielerzustaende resetten");
        help(sender, "/tpdadmin resetplayer <Spieler>", "Heutige Spielzeit zuruecksetzen");
        help(sender, "/tpdadmin setdefault <Minuten>", "Standard-Tageslimit setzen");
        help(sender, "/tpdadmin whitelist <add|remove> <Spieler>", "Whitelist verwalten");
        help(sender, "/tpdadmin reload", "Konfiguration und Daten neu laden");
    }

    private static void help(CommandSender sender, String command, String description) {
        sender.sendMessage(Component.text(command, NamedTextColor.YELLOW)
                .append(Component.text(" - " + description, NamedTextColor.GRAY)));
    }
}
