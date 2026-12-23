package de.ayont.lpc.listener;

import de.ayont.lpc.LPC;
import de.ayont.lpc.chat.ChatFormatService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Replaces the vanilla join / quit / first-join / death messages with operator-authored MiniMessage
 * templates. No player chat text
 * is involved; the death cause is injected as a pre-built component via a placeholder.
 */
public class ConnectionListener implements Listener {

    private final LPC plugin;
    private final ChatFormatService service;

    public ConnectionListener(LPC plugin) {
        this.plugin = plugin;
        this.service = plugin.getChatFormatService();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.isEnabled() || !plugin.getConfig().getBoolean("join-messages.enabled", false)) {
            return;
        }
        Player player = event.getPlayer();
        boolean firstJoin = !player.hasPlayedBefore()
                && plugin.getConfig().getBoolean("join-messages.first-join.enabled", false);
        String template = firstJoin
                ? plugin.getConfig().getString("join-messages.first-join.format", "")
                : plugin.getConfig().getString("join-messages.format", "");

        event.joinMessage(renderOrNull(player, template));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (!plugin.isEnabled() || !plugin.getConfig().getBoolean("quit-messages.enabled", false)) {
            return;
        }
        event.quitMessage(renderOrNull(event.getPlayer(), plugin.getConfig().getString("quit-messages.format", "")));
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (!plugin.isEnabled() || !plugin.getConfig().getBoolean("death-messages.enabled", false)) {
            return;
        }
        Player player = event.getEntity();
        String template = plugin.getConfig().getString("death-messages.format", "");
        boolean showVanilla = plugin.getConfig().getBoolean("death-messages.show-vanilla-cause", true);

        Component vanilla = event.deathMessage();
        Component cause = showVanilla && vanilla != null ? vanilla : Component.empty();

        Component message = template == null || template.isEmpty()
                ? null
                : service.renderTemplate(player, template, player.displayName(),
                        Placeholder.component("death-message", cause));

        event.deathMessage(message);
    }

    private Component renderOrNull(Player player, String template) {
        if (template == null || template.isEmpty()) {
            return null; // suppress the message
        }
        return service.renderTemplate(player, template, player.displayName());
    }
}
