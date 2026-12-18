package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.gui.MenuItems;
import dev.notapng.epicservermenu.gui.MenuSkin;
import dev.notapng.epicservermenu.gui.MenuTexture;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class PlayerMenu implements InventoryHolder {

    public enum Setting {
        CHEST_PUNCH, SOUND, TPS_DISPLAY
    }

    public static final int ROWS = 4;
    public static final int HEADER_SLOT = 4;
    public static final int CHEST_PUNCH_SLOT = 11;
    public static final int SOUND_SLOT = 13;
    public static final int TPS_DISPLAY_SLOT = 15;
    public static final int BACK_SLOT = 27;
    public static final int CLOSE_SLOT = 31;
    private static final int LAMP_OFFSET = 9;

    public static final Component TITLE = Component.text()
            .append(Component.text("✦ ", NamedTextColor.GREEN))
            .append(Component.text("Persönliche Einstellungen", NamedTextColor.DARK_GREEN, TextDecoration.BOLD))
            .build();
    private static final Component TEXTURED_TITLE =
            Component.text("Persönliche Einstellungen", NamedTextColor.WHITE, TextDecoration.BOLD);

    public static final MenuTexture TEXTURE = new MenuTexture("notapng_player_menu", "gui/player_menu", ROWS,
            Set.of(HEADER_SLOT, CHEST_PUNCH_SLOT, SOUND_SLOT, TPS_DISPLAY_SLOT,
                    CHEST_PUNCH_SLOT + LAMP_OFFSET, SOUND_SLOT + LAMP_OFFSET, TPS_DISPLAY_SLOT + LAMP_OFFSET,
                    BACK_SLOT, CLOSE_SLOT),
            Set.of(CHEST_PUNCH_SLOT, SOUND_SLOT, TPS_DISPLAY_SLOT),
            MenuTexture.Palette.EMERALD);

    private final Player owner;
    private final boolean canOpenServerMenu;
    private final boolean textured;
    private final Inventory inventory;

    public PlayerMenu(Player owner, MenuSkin skin, boolean canOpenServerMenu) {
        this.owner = owner;
        this.canOpenServerMenu = canOpenServerMenu;
        MenuSkin.Look look = skin.look(TEXTURE, TITLE, TEXTURED_TITLE);
        this.textured = look.textured();
        this.inventory = Bukkit.createInventory(this, ROWS * 9, look.title());
    }

    public UUID getOwnerId() {
        return owner.getUniqueId();
    }

    public boolean canOpenServerMenu() {
        return canOpenServerMenu;
    }

    public boolean isTextured() {
        return textured;
    }

    /** Icons and their status lamps below share the same action. */
    public static Setting settingAt(int slot) {
        if (slot == CHEST_PUNCH_SLOT || slot == CHEST_PUNCH_SLOT + LAMP_OFFSET) {
            return Setting.CHEST_PUNCH;
        }
        if (slot == SOUND_SLOT || slot == SOUND_SLOT + LAMP_OFFSET) {
            return Setting.SOUND;
        }
        if (slot == TPS_DISPLAY_SLOT || slot == TPS_DISPLAY_SLOT + LAMP_OFFSET) {
            return Setting.TPS_DISPLAY;
        }
        return null;
    }

    public void render(
            boolean chestPunchEnabled,
            boolean soundEnabled,
            boolean tpsDisplayEnabled,
            TpsDisplayMode tpsDisplayMode) {
        if (!textured) {
            MenuItems.frame(inventory, Material.BLACK_STAINED_GLASS_PANE, Material.LIME_STAINED_GLASS_PANE);
        }
        inventory.setItem(HEADER_SLOT, MenuItems.head(owner,
                MenuItems.title(owner.getName(), NamedTextColor.GREEN),
                List.of(MenuItems.text("Diese Einstellungen gelten nur für dich.", NamedTextColor.GRAY))));

        List<Component> toggleHint = List.of(MenuItems.hint("Klick", "Umschalten"));
        inventory.setItem(CHEST_PUNCH_SLOT, icon(chestPunchEnabled ? Material.CHEST : Material.GRAY_DYE,
                "ChestPunch", chestPunchEnabled, "ChestPunch nur für dich ein- oder ausschalten."));
        inventory.setItem(CHEST_PUNCH_SLOT + LAMP_OFFSET,
                MenuItems.lamp(chestPunchEnabled, "An", "Aus", toggleHint));
        inventory.setItem(SOUND_SLOT, icon(soundEnabled ? Material.NOTE_BLOCK : Material.GRAY_DYE,
                "ChestPunch-Sound", soundEnabled, "Nur den ChestPunch-Sound für dich ein- oder ausschalten."));
        inventory.setItem(SOUND_SLOT + LAMP_OFFSET, MenuItems.lamp(soundEnabled, "An", "Aus", toggleHint));
        inventory.setItem(TPS_DISPLAY_SLOT, tpsDisplayIcon(tpsDisplayEnabled, tpsDisplayMode));
        List<Component> tpsLampLore = new ArrayList<>();
        tpsLampLore.add(modeLine(tpsDisplayMode));
        tpsLampLore.addAll(tpsHints());
        inventory.setItem(TPS_DISPLAY_SLOT + LAMP_OFFSET,
                MenuItems.lamp(tpsDisplayEnabled, "An", "Aus", tpsLampLore));

        inventory.setItem(BACK_SLOT, canOpenServerMenu
                ? MenuItems.item(Material.NETHER_STAR, MenuItems.title("Servermenü", NamedTextColor.LIGHT_PURPLE),
                        List.of(MenuItems.hint("Klick", "Zurück zum Servermenü")), true)
                : MenuItems.item(Material.KNOWLEDGE_BOOK, MenuItems.title("Tipp", NamedTextColor.GOLD),
                        List.of(MenuItems.text("/menu öffnet dieses Menü jederzeit.", NamedTextColor.GRAY)), false));
        inventory.setItem(CLOSE_SLOT, MenuItems.closeButton());
    }

    private static ItemStack tpsDisplayIcon(boolean enabled, TpsDisplayMode mode) {
        List<Component> lore = new ArrayList<>(MenuItems.wrap(
                "Zeigt TPS und MSPT an; Actionbar und Bossbar zusätzlich Ping.", NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(MenuItems.stateLine(enabled, "An", "Aus"));
        lore.add(modeLine(mode));
        lore.add(Component.empty());
        lore.addAll(tpsHints());
        return MenuItems.item(enabled ? Material.CLOCK : Material.GRAY_DYE,
                MenuItems.title("TPS-Anzeige", MenuItems.stateColor(enabled)), lore, enabled);
    }

    private static Component modeLine(TpsDisplayMode mode) {
        return MenuItems.text("Modus: ", NamedTextColor.GRAY)
                .append(MenuItems.text(mode.label(), NamedTextColor.AQUA));
    }

    private static List<Component> tpsHints() {
        return List.of(MenuItems.hint("Linksklick", "Anzeige umschalten"),
                MenuItems.hint("Rechtsklick", "Modus wechseln"));
    }

    private static ItemStack icon(Material material, String name, boolean enabled, String description) {
        List<Component> lore = new ArrayList<>(MenuItems.wrap(description, NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(MenuItems.stateLine(enabled, "An", "Aus"));
        lore.add(Component.empty());
        lore.add(MenuItems.hint("Klick", "Umschalten"));
        return MenuItems.item(material, MenuItems.title(name, MenuItems.stateColor(enabled)), lore, enabled);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
