package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.features.timeperday.TimePerDayManager;
import dev.notapng.epicservermenu.gui.MenuSkin;
import dev.notapng.epicservermenu.gui.MenuSounds;
import dev.notapng.epicservermenu.gui.MenuTexture;
import dev.notapng.epicservermenu.listeners.ChestPunchListener;
import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** Opens the pages of the game menu: options (/menu), profile, server (/sigma) and players. */
public final class MenuService {

    private static final long REFRESH_TICKS = 20L;

    private final JavaPlugin plugin;
    private final FeatureManager features;
    private final ChestPunchListener chestPunch;
    private final TpsDisplayManager tpsDisplayManager;
    private final TimePerDayManager timePerDay;
    private final MenuSkin skin;
    private final MenuSounds sounds;

    public MenuService(
            JavaPlugin plugin,
            FeatureManager features,
            ChestPunchListener chestPunch,
            TpsDisplayManager tpsDisplayManager,
            TimePerDayManager timePerDay) {
        this.plugin = plugin;
        this.features = features;
        this.chestPunch = chestPunch;
        this.tpsDisplayManager = tpsDisplayManager;
        this.timePerDay = timePerDay;
        this.skin = new MenuSkin(plugin);
        this.sounds = new MenuSounds(plugin);
    }

    /** Every texture the menu pages use, for installing them into the Nexo resource pack. */
    public static List<MenuTexture> textures() {
        return List.of(SigmaMenu.TEXTURE, PlayerMenu.TEXTURE, ProfileMenu.TEXTURE,
                PlayerListMenu.TEXTURE, PlayerActionMenu.TEXTURE);
    }

    public void openServerMenu(Player player) {
        open(new SigmaMenu(this, player));
    }

    public void openPersonalMenu(Player player) {
        open(new PlayerMenu(this, player));
    }

    public void openProfileMenu(Player player) {
        open(new ProfileMenu(this, player));
    }

    public void openPlayerList(Player player, int page) {
        open(new PlayerListMenu(this, player, page));
    }

    public void openPlayerActions(Player player, UUID target, int returnPage) {
        open(new PlayerActionMenu(this, player, target, returnPage));
    }

    public void open(Player player, MenuTab tab) {
        switch (tab) {
            case OPTIONS -> openPersonalMenu(player);
            case PROFILE -> openProfileMenu(player);
            case SERVER -> openServerMenu(player);
            case PLAYERS -> openPlayerList(player, 0);
        }
    }

    /** Switching inventories inside a click event is unsafe, so the next page opens one tick later. */
    public void openLater(Player player, MenuTab tab) {
        later(player, () -> open(player, tab));
    }

    public void later(Player player, Runnable action) {
        player.getScheduler().run(plugin, task -> action.run(), null);
    }

    public void close(Player player) {
        later(player, player::closeInventory);
    }

    private void open(MenuPage page) {
        page.render();
        page.viewer().openInventory(page.getInventory());
        if (page.refreshesAutomatically()) {
            scheduleRefresh(page);
        }
    }

    /** Re-renders a live page every second until the player closes it or switches to another page. */
    private void scheduleRefresh(MenuPage page) {
        Player viewer = page.viewer();
        viewer.getScheduler().runDelayed(plugin, task -> {
            if (viewer.getOpenInventory().getTopInventory() != page.getInventory()) {
                return;
            }
            page.render();
            scheduleRefresh(page);
        }, null, REFRESH_TICKS);
    }

    public JavaPlugin plugin() {
        return plugin;
    }

    public MenuSkin skin() {
        return skin;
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

    public TimePerDayManager timePerDay() {
        return timePerDay;
    }

    public MenuSounds sounds() {
        return sounds;
    }
}
