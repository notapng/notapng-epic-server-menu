package dev.notapng.epicservermenu.gui;

import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class MenuSounds {

    private final JavaPlugin plugin;

    public MenuSounds(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void click(Player player) {
        play(player, Sound.UI_BUTTON_CLICK, 0.6F, 1.0F);
    }

    public void toggle(Player player, boolean enabled) {
        play(player, Sound.BLOCK_NOTE_BLOCK_PLING, 0.7F, enabled ? 1.6F : 0.7F);
    }

    public void page(Player player) {
        play(player, Sound.ITEM_BOOK_PAGE_TURN, 0.8F, 1.0F);
    }

    public void deny(Player player) {
        play(player, Sound.BLOCK_NOTE_BLOCK_BASS, 0.7F, 0.6F);
    }

    private void play(Player player, Sound sound, float volume, float pitch) {
        boolean enabled;
        synchronized (plugin.getConfig()) {
            enabled = plugin.getConfig().getBoolean("menu.sounds", true);
        }
        if (enabled) {
            player.playSound(player.getLocation(), sound, SoundCategory.MASTER, volume, pitch);
        }
    }
}
