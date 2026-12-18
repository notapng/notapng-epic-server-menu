package dev.notapng.epicservermenu.commands;

import dev.notapng.epicservermenu.features.MenuService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MenuCommand implements CommandExecutor {

    private final MenuService menus;

    public MenuCommand(MenuService menus) {
        this.menus = menus;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Nur Spieler können ihr Menü öffnen.", NamedTextColor.RED));
            return true;
        }
        if (args.length != 0) {
            return false;
        }

        menus.openPersonalMenu(player);
        return true;
    }
}
