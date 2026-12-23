package dev.notapng.epicservermenu.commands;

import dev.notapng.epicservermenu.features.Feature;
import dev.notapng.epicservermenu.features.FeatureManager;
import dev.notapng.epicservermenu.features.MenuService;
import dev.notapng.epicservermenu.messages.ConfiguredMessages;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class SigmaCommand implements TabExecutor {

    public static final String PERMISSION = "notapng-epic-server-menu.sigma";

    private final JavaPlugin plugin;
    private final FeatureManager features;
    private final MenuService menus;

    public SigmaCommand(JavaPlugin plugin, MenuService menus) {
        this.plugin = plugin;
        this.features = menus.features();
        this.menus = menus;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (handleUnauthorizedPlayer(sender, args)) {
            return true;
        }

        if (args.length == 0) {
            showOverview(sender);
            return true;
        }
        if (args.length > 2) {
            return false;
        }
        return toggleFeature(sender, args);
    }

    private boolean handleUnauthorizedPlayer(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player) || player.hasPermission(PERMISSION)) {
            return false;
        }
        if (args.length == 0) {
            menus.openPersonalMenu(player);
        } else {
            player.sendMessage(Component.text("Dafür benötigst du die Berechtigung "
                    + PERMISSION + ".", NamedTextColor.RED));
        }
        return true;
    }

    private void showOverview(CommandSender sender) {
        if (sender instanceof Player player) {
            menus.openServerMenu(player);
            return;
        }
        for (Feature feature : Feature.values()) {
            if (feature.commandToggleable()) {
                sender.sendMessage(stateMessage(plugin, feature, features.isEnabled(feature)));
            }
        }
    }

    private boolean toggleFeature(CommandSender sender, String[] args) {
        Feature feature = Feature.byId(args[0]);
        if (feature == null || !feature.commandToggleable()) {
            sender.sendMessage(Component.text("Unbekannte Funktion: " + args[0], NamedTextColor.RED));
            return true;
        }

        if (args.length == 1) {
            boolean enabled = features.toggle(feature);
            sender.sendMessage(stateMessage(plugin, feature, enabled));
            return true;
        }

        if (feature == Feature.SLEEP_VOTE && args[1].matches("[0-9]+")) {
            try {
                features.setSleepingPercentage(Integer.parseInt(args[1]));
                sender.sendMessage(Component.text(
                        "Schlafquote: " + features.sleepingPercentage() + " % pro Welt.", NamedTextColor.GREEN));
            } catch (IllegalArgumentException exception) {
                sender.sendMessage(Component.text("Die Schlafquote muss zwischen 1 und 100 liegen.", NamedTextColor.RED));
            }
            return true;
        }

        Boolean enabled = parseEnabled(args[1]);
        if (enabled == null) {
            return false;
        }
        features.setEnabled(feature, enabled);
        sender.sendMessage(stateMessage(plugin, feature, enabled));
        return true;
    }

    private static Boolean parseEnabled(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "on" -> true;
            case "off" -> false;
            default -> null;
        };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (sender instanceof Player player && !player.hasPermission(PERMISSION)) {
            return List.of();
        }
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            for (Feature feature : Feature.values()) {
                if (feature.commandToggleable()) {
                    options.add(feature.id());
                }
            }
        } else if (args.length == 2) {
            options.add("on");
            options.add("off");
            if (Feature.byId(args[0]) == Feature.SLEEP_VOTE) {
                options.addAll(List.of("1", "25", "50", "75", "100"));
            }
        }
        String prefix = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(option -> !option.startsWith(prefix));
        return options;
    }

    public static Component stateMessage(JavaPlugin plugin, Feature feature, boolean enabled) {
        String key = enabled ? "feature-enabled" : "feature-disabled";
        String fallback = enabled
                ? "&7%feature% ist jetzt &aaktiviert&7."
                : "&7%feature% ist jetzt &cdeaktiviert&7.";
        return ConfiguredMessages.component(plugin, "messages." + key, fallback,
                Map.of("feature", feature.displayName()));
    }
}
