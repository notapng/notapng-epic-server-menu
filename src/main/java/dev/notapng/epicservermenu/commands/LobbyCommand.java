package dev.notapng.epicservermenu.commands;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class LobbyCommand implements TabExecutor {

    public static final String CHANNEL = "BungeeCord";
    private final JavaPlugin plugin;
    private final byte[] connectMessage;

    public LobbyCommand(JavaPlugin plugin) {
        this.plugin = plugin;
        try (var bytes = new ByteArrayOutputStream(); var message = new DataOutputStream(bytes)) {
            message.writeUTF("Connect");
            message.writeUTF("lobby");
            connectMessage = bytes.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 0) {
            return false;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Dieser Befehl ist nur fuer Spieler verfuegbar.");
            return true;
        }
        player.getScheduler().run(plugin, task -> {
            player.sendPluginMessage(plugin, CHANNEL, connectMessage);
            player.sendMessage("§7Verbindung zur Lobby angefordert.");
        }, null);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
