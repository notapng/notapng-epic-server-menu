package de.ayont.lpc.chat;

import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

public final class ItemPlaceholder implements Listener {
    private static final Pattern ITEM_PATTERN = Pattern.compile("\\[item]", Pattern.CASE_INSENSITIVE);
    private final Map<UUID, Component> heldItems = new ConcurrentHashMap<>();

    public static boolean containsToken(String text) {
        return ITEM_PATTERN.matcher(text).find();
    }

    public Component apply(Player player, Component message) {
        Component item = heldItems.get(player.getUniqueId());
        return item == null ? message : message.replaceText(config -> config.match(ITEM_PATTERN).replacement(item));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        capture(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        heldItems.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeldSlotChange(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        capture(player, player.getInventory().getItem(event.getNewSlot()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryChange(PlayerInventorySlotChangeEvent event) {
        Player player = event.getPlayer();
        if (event.getSlot() == player.getInventory().getHeldItemSlot()) {
            capture(player, event.getNewItemStack());
        }
    }

    public void capture(Player player) {
        capture(player, player.getInventory().getItemInMainHand());
    }

    // Read the inventory on the player's region thread, not from AsyncChatEvent.
    private void capture(Player player, ItemStack item) {
        UUID id = player.getUniqueId();
        if (item == null || item.isEmpty()) {
            heldItems.remove(id);
            return;
        }
        Component label = ComponentSanitizer.stripInteractive(item.effectiveName());
        heldItems.put(id, label.hoverEvent(item));
    }
}
