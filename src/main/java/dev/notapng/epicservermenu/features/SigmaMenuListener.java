package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.commands.SigmaCommand;
import dev.notapng.epicservermenu.messages.ConfiguredMessages;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class SigmaMenuListener implements Listener {

    private final JavaPlugin plugin;
    private final MenuService menus;

    public SigmaMenuListener(JavaPlugin plugin, MenuService menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof SigmaMenu menu)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() != menu.getInventory()
                || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getSlot();
        if (slot == SigmaMenu.CLOSE_SLOT) {
            menus.sounds().click(player);
            menus.close(player);
            return;
        }
        if (slot == SigmaMenu.PERSONAL_SLOT) {
            menus.sounds().page(player);
            menus.switchTo(player, false);
            return;
        }

        Feature feature = menu.featureAt(slot);
        if (feature == null) {
            return;
        }
        if (!player.hasPermission(SigmaCommand.PERMISSION)) {
            player.closeInventory();
            return;
        }

        FeatureManager features = menus.features();
        if (feature == Feature.NO_CREEPER_GRIEF && event.isRightClick()) {
            boolean damageEnabled = features.toggleCreeperDamage();
            menu.render();
            menus.sounds().toggle(player, damageEnabled);
            String key = damageEnabled ? "creeper-damage-enabled" : "creeper-damage-disabled";
            String fallback = damageEnabled
                    ? "&7Creeper-Schaden ist jetzt &aaktiviert&7."
                    : "&7Creeper-Schaden ist jetzt &cdeaktiviert&7.";
            player.sendMessage(ConfiguredMessages.component(
                    plugin, "messages." + key, fallback, Map.of()));
            return;
        }

        boolean enabled = features.toggle(feature);
        menu.render();
        menus.sounds().toggle(player, enabled);
        player.sendMessage(SigmaCommand.stateMessage(plugin, feature, enabled));
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof SigmaMenu) {
            event.setCancelled(true);
        }
    }
}
