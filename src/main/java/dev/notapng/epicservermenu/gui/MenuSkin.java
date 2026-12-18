package dev.notapng.epicservermenu.gui;

import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import org.bukkit.plugin.java.JavaPlugin;

/** Decides per menu whether the Nexo background texture or the item-based fallback design is used. */
public final class MenuSkin {

    public record Look(boolean textured, Component title) {
    }

    private final JavaPlugin plugin;
    private volatile boolean nexoFailed;

    public MenuSkin(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public Look look(MenuTexture texture, Component fallbackTitle, Component texturedTitle) {
        if (!texturesEnabled()) {
            return new Look(false, fallbackTitle);
        }
        try {
            Component title = NexoGlyphs.backgroundTitle(texture, texturedTitle);
            if (title != null) {
                return new Look(true, title);
            }
        } catch (LinkageError | RuntimeException failure) {
            nexoFailed = true;
            plugin.getLogger().log(Level.WARNING,
                    "Nexo-Menütexturen sind nicht verfügbar; das Standarddesign wird verwendet.", failure);
        }
        return new Look(false, fallbackTitle);
    }

    private boolean texturesEnabled() {
        if (nexoFailed || !plugin.getServer().getPluginManager().isPluginEnabled("Nexo")) {
            return false;
        }
        synchronized (plugin.getConfig()) {
            return plugin.getConfig().getBoolean("menu.nexo.textures", true);
        }
    }
}
