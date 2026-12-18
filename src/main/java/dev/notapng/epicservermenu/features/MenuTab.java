package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.commands.SigmaCommand;
import dev.notapng.epicservermenu.gui.MenuTexture;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The navigation tabs in the top row of every menu page; each tab covers two slots. */
public enum MenuTab {
    OPTIONS(0, "OPTIONEN", "Optionen", Material.COMPARATOR, null,
            "ChestPunch, Sound und TPS-Anzeige nur für dich."),
    PROFILE(2, "PROFIL", "Profil", Material.CLOCK, null,
            "Spielzeit, Level und Kit von TimePerDay."),
    SERVER(4, "SERVER", "Server", Material.NETHER_STAR, SigmaCommand.PERMISSION,
            "Serverweite Funktionen verwalten."),
    PLAYERS(6, "SPIELER", "Spieler", Material.PLAYER_HEAD, MenuPage.MOD_PERMISSION,
            "Spieler heilen, sättigen, fliegen lassen oder kicken.");

    public static final int CLOSE_SLOT = 8;

    private final int firstSlot;
    private final String label;
    private final String displayName;
    private final Material icon;
    private final String permission;
    private final String description;

    MenuTab(int firstSlot, String label, String displayName, Material icon, String permission, String description) {
        this.firstSlot = firstSlot;
        this.label = label;
        this.displayName = displayName;
        this.icon = icon;
        this.permission = permission;
        this.description = description;
    }

    public int firstSlot() {
        return firstSlot;
    }

    public String displayName() {
        return displayName;
    }

    public Material icon() {
        return icon;
    }

    public String description() {
        return description;
    }

    public boolean canOpen(Player player) {
        return permission == null || player.hasPermission(permission);
    }

    public static MenuTab bySlot(int slot) {
        for (MenuTab tab : values()) {
            if (slot == tab.firstSlot || slot == tab.firstSlot + 1) {
                return tab;
            }
        }
        return null;
    }

    /** Texture elements of the tab bar with {@code active} drawn as the selected tab. */
    public static List<MenuTexture.Element> elements(MenuTab active) {
        List<MenuTexture.Element> elements = new ArrayList<>();
        for (MenuTab tab : values()) {
            elements.add(new MenuTexture.Tab(tab.firstSlot, tab.firstSlot + 1, tab.label, tab == active));
        }
        elements.add(new MenuTexture.CloseTab(CLOSE_SLOT));
        return elements;
    }
}
