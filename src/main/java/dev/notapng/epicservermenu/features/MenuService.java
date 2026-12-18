package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.commands.SigmaCommand;
import dev.notapng.epicservermenu.gui.MenuSkin;
import dev.notapng.epicservermenu.gui.MenuSounds;
import dev.notapng.epicservermenu.listeners.ChestPunchListener;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Opens and refreshes the server menu (/sigma) and the personal menu (/menu). */
public final class MenuService {

    private final JavaPlugin plugin;
    private final FeatureManager features;
    private final ChestPunchListener chestPunch;
    private final TpsDisplayManager tpsDisplayManager;
    private final MenuSkin skin;
    private final MenuSounds sounds;

    public MenuService(
            JavaPlugin plugin,
            FeatureManager features,
            ChestPunchListener chestPunch,
            TpsDisplayManager tpsDisplayManager) {
        this.plugin = plugin;
        this.features = features;
        this.chestPunch = chestPunch;
        this.tpsDisplayManager = tpsDisplayManager;
        this.skin = new MenuSkin(plugin);
        this.sounds = new MenuSounds(plugin);
    }

    public void openServerMenu(Player player) {
        player.openInventory(new SigmaMenu(features, skin, player).getInventory());
    }

    public void openPersonalMenu(Player player) {
        PlayerMenu menu = new PlayerMenu(player, skin, player.hasPermission(SigmaCommand.PERMISSION));
        renderPersonalMenu(menu, player);
        player.openInventory(menu.getInventory());
    }

    /** Switching inventories inside a click event is unsafe, so the next menu opens one tick later. */
    public void switchTo(Player player, boolean serverMenu) {
        player.getScheduler().run(plugin, task -> {
            if (serverMenu) {
                openServerMenu(player);
            } else {
                openPersonalMenu(player);
            }
        }, null);
    }

    public void close(Player player) {
        player.getScheduler().run(plugin, task -> player.closeInventory(), null);
    }

    public void renderPersonalMenu(PlayerMenu menu, Player player) {
        menu.render(chestPunch.isEnabledFor(player), chestPunch.isSoundEnabledFor(player),
                tpsDisplayManager.isEnabledFor(player), tpsDisplayManager.modeFor(player));
    }

    public FeatureManager features() {
        return features;
    }

    public ChestPunchListener chestPunch() {
        return chestPunch;
    }

    public TpsDisplayManager tpsDisplayManager() {
        return tpsDisplayManager;
    }

    public MenuSounds sounds() {
        return sounds;
    }
}
