package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.listeners.ChestPunchListener;
import dev.notapng.epicservermenu.messages.ConfiguredMessages;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class PlayerMenuListener implements Listener {

    private final JavaPlugin plugin;
    private final MenuService menus;

    public PlayerMenuListener(JavaPlugin plugin, MenuService menus) {
        this.plugin = plugin;
        this.menus = menus;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof PlayerMenu menu)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() != menu.getInventory()
                || !(event.getWhoClicked() instanceof Player player)
                || !menu.getOwnerId().equals(player.getUniqueId())) {
            return;
        }

        int slot = event.getSlot();
        if (slot == PlayerMenu.CLOSE_SLOT) {
            menus.sounds().click(player);
            menus.close(player);
            return;
        }
        if (slot == PlayerMenu.BACK_SLOT && menu.canOpenServerMenu()) {
            menus.sounds().page(player);
            menus.switchTo(player, true);
            return;
        }

        PlayerMenu.Setting setting = PlayerMenu.settingAt(slot);
        if (setting == null) {
            return;
        }
        ChestPunchListener chestPunch = menus.chestPunch();
        TpsDisplayManager tpsDisplayManager = menus.tpsDisplayManager();
        switch (setting) {
            case TPS_DISPLAY -> {
                if (event.getClick() == ClickType.LEFT) {
                    boolean enabled = tpsDisplayManager.toggleFor(player);
                    refresh(menu, player, enabled);
                    String key = enabled ? "personal-tps-enabled" : "personal-tps-disabled";
                    String fallback = enabled
                            ? "&7Die TPS-Anzeige ist jetzt &aan&7."
                            : "&7Die TPS-Anzeige ist jetzt &caus&7.";
                    player.sendMessage(ConfiguredMessages.component(
                            plugin, "messages." + key, fallback, Map.of()));
                } else if (event.getClick() == ClickType.RIGHT) {
                    TpsDisplayMode mode = tpsDisplayManager.cycleModeFor(player);
                    menus.renderPersonalMenu(menu, player);
                    menus.sounds().click(player);
                    player.sendMessage(ConfiguredMessages.component(
                            plugin, "messages.personal-tps-mode",
                            "&7Die TPS-Anzeige nutzt jetzt den Modus &b%mode%&7.",
                            Map.of("mode", mode.label())));
                }
            }
            case CHEST_PUNCH -> {
                boolean enabled = chestPunch.toggleFor(player);
                refresh(menu, player, enabled);
                String key = enabled ? "personal-chest-punch-enabled" : "personal-chest-punch-disabled";
                String fallback = enabled
                        ? "&7ChestPunch ist für dich jetzt &aan&7."
                        : "&7ChestPunch ist für dich jetzt &caus&7.";
                player.sendMessage(ConfiguredMessages.component(
                        plugin, "messages." + key, fallback, Map.of()));
            }
            case SOUND -> {
                boolean enabled = chestPunch.toggleSoundFor(player);
                refresh(menu, player, enabled);
                String key = enabled ? "personal-sound-enabled" : "personal-sound-disabled";
                String fallback = enabled
                        ? "&7Der ChestPunch-Sound ist für dich jetzt &aan&7."
                        : "&7Der ChestPunch-Sound ist für dich jetzt &caus&7.";
                player.sendMessage(ConfiguredMessages.component(
                        plugin, "messages." + key, fallback, Map.of()));
            }
        }
    }

    private void refresh(PlayerMenu menu, Player player, boolean enabled) {
        menus.renderPersonalMenu(menu, player);
        menus.sounds().toggle(player, enabled);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof PlayerMenu) {
            event.setCancelled(true);
        }
    }
}
