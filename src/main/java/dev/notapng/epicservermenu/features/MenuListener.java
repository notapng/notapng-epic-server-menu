package dev.notapng.epicservermenu.features;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/** Routes clicks of every menu page; items can never be moved in or out of a menu. */
public class MenuListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof MenuPage page)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() != page.getInventory()
                || !(event.getWhoClicked() instanceof Player player)
                || !page.getOwnerId().equals(player.getUniqueId())) {
            return;
        }
        page.click(event.getSlot(), event.getClick());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof MenuPage) {
            event.setCancelled(true);
        }
    }
}
