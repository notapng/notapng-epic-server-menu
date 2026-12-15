package dev.notapng.epicservermenu.commands;

import dev.notapng.epicservermenu.features.timeperday.TimePerDayManager;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

public final class TimePerDayCommand implements TabExecutor {

    private final TimePerDayManager manager;

    public TimePerDayCommand(TimePerDayManager manager) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text(
                    "Dieser Befehl kann nur von Spielern genutzt werden.", NamedTextColor.RED));
            return true;
        }
        if (!manager.isEnabled()) {
            player.sendMessage(Component.text(
                    "TimePerDay ist auf diesem Server deaktiviert.", NamedTextColor.RED));
            return true;
        }
        if (!player.hasPermission(TimePerDayManager.USE_PERMISSION)) {
            player.sendMessage(Component.text(
                    "Dafuer benoetigst du die Berechtigung "
                            + TimePerDayManager.USE_PERMISSION + ".", NamedTextColor.RED));
            return true;
        }

        if (args.length == 0 || args.length == 1 && args[0].equalsIgnoreCase("time")) {
            player.sendMessage(manager.buildProfileMessage(player));
            return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("settings")) {
            manager.toggleShowActionBar(player.getUniqueId());
            boolean enabled = manager.isShowActionBarEnabled(player.getUniqueId());
            player.sendMessage(Component.text(
                    "Die TimePerDay-Actionbar ist jetzt " + (enabled ? "aktiviert." : "deaktiviert."),
                    enabled ? NamedTextColor.GREEN : NamedTextColor.RED));
            return true;
        }

        player.sendMessage(Component.text(
                "Verwendung: /tpd [time|settings]", NamedTextColor.RED));
        return true;
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(TimePerDayManager.USE_PERMISSION) || args.length != 1) {
            return List.of();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        return List.of("time", "settings").stream()
                .filter(value -> value.startsWith(prefix))
                .toList();
    }
}
