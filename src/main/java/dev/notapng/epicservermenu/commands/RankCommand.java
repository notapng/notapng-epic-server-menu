package dev.notapng.epicservermenu.commands;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.model.user.UserManager;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.InheritanceNode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class RankCommand implements TabExecutor {
    private static final String PERMISSION = "notapng-epic-server-menu.rank";
    private static final String USAGE = "/rank add <Gruppe> <Spieler> | /rank remove <Gruppe> <Spieler>"
            + " | /rank list [Spieler] | /rank create";
    private static final List<String> ACTIONS = List.of("add", "remove", "list", "create");

    private final JavaPlugin plugin;
    private final RankPackImport rankPack;

    public RankCommand(JavaPlugin plugin) {
        this.plugin = plugin;
        this.rankPack = new RankPackImport(plugin.getLogger());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!isAllowed(sender)) {
            sender.sendMessage(error("Nur OPs und die Serverkonsole dürfen /rank verwenden."));
            return true;
        }
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        boolean change = action.equals("add") || action.equals("remove");
        boolean valid = switch (action) {
            case "add", "remove" -> args.length == 3;
            case "list" -> args.length <= 2;
            case "create" -> args.length == 1;
            default -> false;
        };
        if (!valid) {
            sender.sendMessage(Component.text(USAGE, NamedTextColor.YELLOW));
            return true;
        }
        LuckPerms luckPerms = luckPerms();
        if (luckPerms == null) {
            sender.sendMessage(error("LuckPerms ist nicht aktiv oder seine API ist nicht verfügbar."));
            return true;
        }
        if (action.equals("create")) {
            replyTo(sender, "Rank-Pack", rankPack.run(luckPerms, sender.getName()).thenApply(message -> () -> message));
        } else if (change) {
            Group group = luckPerms.getGroupManager().getGroup(args[1].toLowerCase(Locale.ROOT));
            if (group == null) {
                sender.sendMessage(error("Unbekannte Gruppe: " + args[1] + ". Nutze /rank list."));
                return true;
            }
            String issuer = sender.getName();
            String playerName = args[2];
            withUser(sender, luckPerms.getUserManager(), playerName, user -> changeGroup(
                    luckPerms, user, playerName, group.getName(), action.equals("add"), issuer)
                    .thenApply(message -> () -> message));
        } else if (args.length == 1) {
            sender.sendMessage(RankList.render(plugin, sender, luckPerms.getGroupManager(),
                    "Verfügbare Gruppen: ", groupNames(luckPerms).sorted().toList()));
        } else {
            String playerName = args[1];
            withUser(sender, luckPerms.getUserManager(), playerName, user -> {
                List<String> names = user.data().toCollection().stream()
                        .filter(NodeType.INHERITANCE::matches)
                        .map(NodeType.INHERITANCE::cast)
                        .filter(node -> node.getValue() && !node.hasExpired())
                        .map(InheritanceNode::getGroupName)
                        .distinct()
                        .sorted()
                        .toList();
                return CompletableFuture.completedFuture(() -> RankList.render(
                        plugin, sender, luckPerms.getGroupManager(), "Direkte Gruppen von " + playerName + ": ", names));
            });
        }
        return true;
    }

    private void withUser(CommandSender sender, UserManager users, String name,
            Function<User, CompletableFuture<Supplier<Component>>> operation) {
        Player online = plugin.getServer().getPlayerExact(name);
        var id = online == null ? users.lookupUniqueId(name)
                : CompletableFuture.completedFuture(online.getUniqueId());
        replyTo(sender, name, id.thenCompose(uuid -> uuid == null
                ? CompletableFuture.completedFuture(() -> error("LuckPerms kennt keinen Spieler namens " + name + "."))
                : users.loadUser(uuid).thenCompose(operation)));
    }

    private void replyTo(CommandSender sender, String subject, CompletableFuture<Supplier<Component>> response) {
        var reply = CommandTarget.createDeferredComponentReply(plugin, sender, null);
        response.whenComplete((message, failure) -> {
            if (failure != null) {
                plugin.getLogger().log(Level.WARNING, "/rank fehlgeschlagen für " + subject, failure);
                reply.accept(() -> error("LuckPerms-Vorgang fehlgeschlagen. Details stehen im Serverlog."));
            } else {
                reply.accept(message);
            }
        });
    }

    private CompletableFuture<Component> changeGroup(LuckPerms luckPerms, User user, String playerName, String group,
            boolean add, String issuer) {
        InheritanceNode node = luckPerms.getNodeBuilderRegistry().forInheritance().group(group).build();
        var result = add ? user.data().add(node) : user.data().remove(node);
        if (!result.wasSuccessful()) {
            String message = switch (result) {
                case FAIL_ALREADY_HAS -> playerName + " hat die Gruppe " + group + " bereits direkt und global.";
                case FAIL_LACKS -> playerName + " hat die Gruppe " + group + " nicht dauerhaft, direkt und global.";
                default -> "LuckPerms konnte die Gruppe " + group + " für " + playerName + " nicht ändern.";
            };
            return CompletableFuture.completedFuture(error(message));
        }
        return luckPerms.getUserManager().saveUser(user).thenApply(ignored -> {
            String change = add ? " hinzugefügt." : " entfernt.";
            plugin.getLogger().info(() -> "/rank: " + issuer + " hat bei " + playerName + " die Gruppe "
                    + group + change);
            return Component.text("Gruppe " + group + " bei " + playerName + change, NamedTextColor.GREEN);
        });
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!isAllowed(sender)) {
            return List.of();
        }
        LuckPerms luckPerms = luckPerms();
        if (luckPerms == null) {
            return List.of();
        }
        if (args.length == 1) {
            return matching(ACTIONS.stream(), args[0]);
        }
        if (args.length < 2) {
            return List.of();
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        boolean change = action.equals("add") || action.equals("remove");
        if (change && args.length == 2) {
            return matching(groupNames(luckPerms), args[1]);
        }
        if ((change && args.length == 3) || (action.equals("list") && args.length == 2)) {
            return matching(plugin.getServer().getOnlinePlayers().stream().map(Player::getName),
                    args[args.length - 1]);
        }
        return List.of();
    }

    private LuckPerms luckPerms() {
        return plugin.getServer().getPluginManager().isPluginEnabled("LuckPerms")
                ? plugin.getServer().getServicesManager().load(LuckPerms.class) : null;
    }

    private static boolean isAllowed(CommandSender sender) {
        return (sender instanceof ConsoleCommandSender || sender instanceof Player player && player.isOp())
                && sender.hasPermission(PERMISSION);
    }

    private static Stream<String> groupNames(LuckPerms luckPerms) {
        return luckPerms.getGroupManager().getLoadedGroups().stream().map(Group::getName);
    }

    private static List<String> matching(Stream<String> names, String input) {
        String prefix = input.toLowerCase(Locale.ROOT);
        return names.filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix)).sorted().toList();
    }

    private static Component error(String message) {
        return Component.text(message, NamedTextColor.RED);
    }
}
