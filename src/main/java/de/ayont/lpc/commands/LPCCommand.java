package de.ayont.lpc.commands;

import de.ayont.lpc.LPC;
import java.io.IOException;
import java.util.Locale;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class LPCCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("reload", "version", "help", "mute", "unmute");
    private static final List<String> TARGET_SUBCOMMANDS = List.of("mute", "unmute");
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final LPC plugin;

    public LPCCommand(LPC plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
                             @NotNull String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> handleReload(sender);
            case "version" -> handleVersion(sender);
            case "mute" -> handleMute(sender, args);
            case "unmute" -> handleUnmute(sender, args);
            default -> sendHelp(sender);
        }
        return true;
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("lpc.reload")) {
            plugin.send(sender, mini("<red>You don't have permission to do that."));
            return;
        }
        try {
            plugin.reload();
        } catch (IOException | InvalidConfigurationException exception) {
            plugin.getLogger().log(Level.WARNING, "lpc.yml konnte nicht neu geladen werden.", exception);
            plugin.send(sender, mini("<red>lpc.yml konnte nicht neu geladen werden. Details stehen im Serverlog."));
            return;
        }
        String raw = plugin.getConfig().getString("reload-message", "<green>Reloaded LPC configuration!");
        plugin.send(sender, mini(raw));
    }

    private void handleVersion(CommandSender sender) {
        plugin.send(sender, Component.text("LPC 4.4.0 in notapng-epic-server-menu " + plugin.getVersion()
                + " (" + plugin.getServer().getBukkitVersion() + ")"));
    }

    private void handleMute(CommandSender sender, String[] args) {
        if (!plugin.isEnabled()) {
            plugin.send(sender, mini("<red>LPC ist deaktiviert."));
            return;
        }
        if (!sender.hasPermission("lpc.mute")) {
            plugin.send(sender, mini("<red>You don't have permission to do that."));
            return;
        }
        if (!plugin.getMuteService().areCommandsEnabled()) {
            plugin.send(sender, mini("<red>Mute commands are disabled in the config."));
            return;
        }
        if (args.length < 2) {
            plugin.send(sender, mini("<red>Usage: /lpc mute <player> [duration e.g. 10m]"));
            return;
        }
        Player target = plugin.getServer().getPlayerExact(args[1]);
        if (target == null) {
            plugin.send(sender, mini("<red>Player <white><name></white> is not online.", "name", args[1]));
            return;
        }
        long duration;
        try {
            duration = args.length >= 3 ? parseDuration(args[2]) : 0L;
        } catch (IllegalArgumentException | ArithmeticException exception) {
            plugin.send(sender, mini("<red>Ungültige Stummschalt-Dauer. Beispiel: 10m oder 2h."));
            return;
        }
        plugin.getMuteService().mute(target.getUniqueId(), System.currentTimeMillis(), duration);
        String suffix = duration > 0 ? " for " + args[2] : " permanently";
        plugin.send(sender, mini("<green>Muted <white><name></white>" + suffix + ".", "name", target.getName()));
    }

    private void handleUnmute(CommandSender sender, String[] args) {
        if (!plugin.isEnabled()) {
            plugin.send(sender, mini("<red>LPC ist deaktiviert."));
            return;
        }
        if (!sender.hasPermission("lpc.mute")) {
            plugin.send(sender, mini("<red>You don't have permission to do that."));
            return;
        }
        if (args.length < 2) {
            plugin.send(sender, mini("<red>Usage: /lpc unmute <player>"));
            return;
        }
        Player target = plugin.getServer().getPlayerExact(args[1]);
        if (target == null) {
            plugin.send(sender, mini("<red>Player <white><name></white> is not online.", "name", args[1]));
            return;
        }
        plugin.getMuteService().unmute(target.getUniqueId());
        plugin.send(sender, mini("<green>Unmuted <white><name></white>.", "name", target.getName()));
    }

    private void sendHelp(CommandSender sender) {
        plugin.send(sender, mini("<gradient:#B754F4:#FC00FF>LPC</gradient> <gray>commands:"));
        plugin.send(sender, mini("<dark_gray>- <white>/lpc reload</white> <dark_gray>» <gray>Reload the configuration"));
        plugin.send(sender, mini("<dark_gray>- <white>/lpc version</white> <dark_gray>» <gray>Show the plugin version"));
        if (plugin.getMuteService().areCommandsEnabled()) {
            plugin.send(sender, mini("<dark_gray>- <white>/lpc mute <player> [duration]</white> <dark_gray>» <gray>Mute a player"));
            plugin.send(sender, mini("<dark_gray>- <white>/lpc unmute <player></white> <dark_gray>» <gray>Unmute a player"));
        }
    }

    /** Parses durations like {@code 30s}, {@code 10m}, {@code 2h}, {@code 1d}, or plain seconds. */
    static long parseDuration(String input) {
        String trimmed = input.trim().toLowerCase(Locale.ROOT);
        if (!trimmed.matches("[0-9]+[smhd]?")) {
            throw new IllegalArgumentException("Invalid mute duration");
        }
        char unit = trimmed.charAt(trimmed.length() - 1);
        long amount = Long.parseLong(Character.isDigit(unit) ? trimmed : trimmed.substring(0, trimmed.length() - 1));
        if (amount <= 0) {
            throw new IllegalArgumentException("Mute duration must be positive");
        }
        long duration = Math.multiplyExact(amount, switch (unit) {
            case 'm' -> 60_000L;
            case 'h' -> 3_600_000L;
            case 'd' -> 86_400_000L;
            default -> 1_000L;
        });
        Math.addExact(System.currentTimeMillis(), duration);
        return duration;
    }

    private static Component mini(String raw) {
        return MM.deserialize(raw);
    }

    private static Component mini(String raw, String key, String value) {
        return MM.deserialize(raw, Placeholder.unparsed(key, value));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                       @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return SUBCOMMANDS.stream().filter(sub -> sub.startsWith(prefix)).toList();
        }
        if (args.length == 2 && TARGET_SUBCOMMANDS.contains(args[0].toLowerCase(Locale.ROOT))) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return plugin.getServer().getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .toList();
        }
        return List.of();
    }
}
