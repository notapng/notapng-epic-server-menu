package dev.notapng.epicservermenu.commands;

import dev.notapng.epicservermenu.gui.MenuItems;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.java.JavaPlugin;

public final class ServerControlCommand implements TabExecutor, Listener {

    private static final Set<String> NAMESPACES = Set.of(
            "", "minecraft", "bukkit", "spigot", "notapng-epic-server-menu");
    private final JavaPlugin plugin;

    public ServerControlCommand(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    private enum Action {
        STOP("stop", "Server stoppen?"),
        RESTART("restart", "Server neu starten?");

        private final String permission;
        private final String title;

        Action(String id, String title) {
            this.permission = "notapng-epic-server-menu." + id;
            this.title = title;
        }

        private static Action fromLabel(String label) {
            String[] parts = label.toLowerCase(Locale.ROOT).split(":", -1);
            if (parts.length > 2 || !NAMESPACES.contains(parts.length == 2 ? parts[0] : "")) {
                return null;
            }
            return switch (parts[parts.length - 1]) {
                case "stop", "stopserver" -> STOP;
                case "restart", "restartserver" -> RESTART;
                default -> null;
            };
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Action action = Action.fromLabel(command.getName());
        if (action == null) {
            return false;
        }
        return request(sender, action, args.length);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        String[] parts = event.getMessage().substring(1).trim().split("\\s+");
        Action action = Action.fromLabel(parts[0]);
        if (action != null) {
            // Also protect built-in/namespaced commands when Bukkit owns the unqualified label.
            event.setCancelled(true);
            request(event.getPlayer(), action, parts.length - 1);
        }
    }

    private boolean request(CommandSender sender, Action action, int argumentCount) {
        if (!sender.hasPermission(action.permission)) {
            sender.sendMessage("§cDafuer fehlt dir die Berechtigung.");
            return true;
        }
        if (argumentCount != 0) {
            sender.sendMessage("§cDieser Befehl hat keine Argumente.");
            return true;
        }
        if (sender instanceof Player player) {
            player.getScheduler().run(plugin, task -> {
                if (player.hasPermission(action.permission)) {
                    player.openInventory(new Confirmation(player, action).getInventory());
                }
            }, null);
        } else if (sender instanceof ConsoleCommandSender || sender instanceof RemoteConsoleCommandSender) {
            execute();
        } else {
            sender.sendMessage("§cNur Spieler und Serverkonsole koennen diesen Befehl nutzen.");
        }
        return true;
    }

    private void execute() {
        // The external server service handles starting again for both commands.
        plugin.getServer().getGlobalRegionScheduler().run(plugin, task -> plugin.getServer().shutdown());
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof Confirmation confirmation)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)
                || !confirmation.owner.equals(player.getUniqueId())
                || event.getClickedInventory() != confirmation.inventory
                || confirmation.consumed
                || event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT) {
            return;
        }
        int slot = event.getSlot();
        if (slot != 11 && slot != 15) {
            return;
        }
        confirmation.consumed = true;
        player.getScheduler().run(plugin, task -> {
            if (player.getOpenInventory().getTopInventory() != confirmation.inventory) {
                return;
            }
            player.closeInventory();
            if (slot == 11 && player.hasPermission(confirmation.action.permission)) {
                execute();
            }
        }, null);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof Confirmation) {
            event.setCancelled(true);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }

    private final class Confirmation implements InventoryHolder {
        private final UUID owner;
        private final Action action;
        private final Inventory inventory;
        private boolean consumed;

        private Confirmation(Player player, Action action) {
            this.owner = player.getUniqueId();
            this.action = action;
            this.inventory = plugin.getServer().createInventory(this, 27, Component.text(action.title));
            inventory.setItem(11, MenuItems.item(Material.LIME_CONCRETE,
                    MenuItems.title("Ja", NamedTextColor.GREEN), List.of(), false));
            inventory.setItem(15, MenuItems.item(Material.RED_CONCRETE,
                    MenuItems.title("Nein", NamedTextColor.RED), List.of(), false));
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
