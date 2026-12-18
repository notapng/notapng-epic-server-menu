package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.gui.MenuItems;
import dev.notapng.epicservermenu.gui.MenuTexture;
import dev.notapng.epicservermenu.gui.MenuTexture.Tone;
import dev.notapng.epicservermenu.listeners.ChestPunchListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/** Options tab (/menu): personal ChestPunch, sound and TPS display settings. */
public final class PlayerMenu extends MenuPage {

    public enum Setting {
        CHEST_PUNCH, SOUND, TPS_DISPLAY
    }

    public static final int ROWS = MenuPage.ROWS;
    public static final int CHEST_PUNCH_SLOT = 10;
    public static final int SOUND_SLOT = 13;
    public static final int TPS_DISPLAY_SLOT = 16;
    public static final int BACK_SLOT = MenuTab.SERVER.firstSlot();
    public static final int CLOSE_SLOT = MenuTab.CLOSE_SLOT;
    private static final int MODE_ROW_START = 36;
    private static final int FOOTER_SLOT = 45;
    private static final TpsDisplayMode[] MODES = TpsDisplayMode.values();

    public static final Component TITLE = Component.text()
            .append(Component.text("✦ ", NamedTextColor.GREEN))
            .append(Component.text("Optionen", NamedTextColor.DARK_GREEN, TextDecoration.BOLD))
            .append(Component.text(" ✦", NamedTextColor.GREEN))
            .build();
    private static final Component TEXTURED_TITLE =
            Component.text("Optionen", NamedTextColor.WHITE, TextDecoration.BOLD);

    public static final MenuTexture TEXTURE;

    static {
        List<MenuTexture.Element> content = new ArrayList<>();
        settingCard(content, CHEST_PUNCH_SLOT, "CHESTPUNCH");
        settingCard(content, SOUND_SLOT, "PUNCH-SOUND");
        settingCard(content, TPS_DISPLAY_SLOT, "TPS-ANZEIGE");
        for (TpsDisplayMode mode : MODES) {
            int slot = modeSlotOf(mode);
            content.add(new MenuTexture.Card(slot, slot + 2, false));
            content.add(new MenuTexture.Well(slot));
            content.add(new MenuTexture.Label(slot + 1, slot + 2, 3, "TPS IN", Tone.MUTED));
            content.add(new MenuTexture.Label(slot + 1, slot + 2, 10, modeLabel(mode), Tone.PRIMARY));
        }
        content.add(new MenuTexture.Card(FOOTER_SLOT, FOOTER_SLOT + 8, true));
        content.add(new MenuTexture.Well(FOOTER_SLOT));
        content.add(MenuTexture.Label.centered(FOOTER_SLOT + 1, FOOTER_SLOT + 8,
                "GILT NUR FÜR DICH", Tone.ACCENT));
        TEXTURE = new MenuTexture("notapng_player_menu", "gui/player_menu", ROWS,
                withTabs(MenuTab.OPTIONS, content));
    }

    /** A card spanning three columns of rows 1-3: icon, label row and toggle switch. */
    private static void settingCard(List<MenuTexture.Element> content, int iconSlot, String label) {
        content.add(new MenuTexture.Card(iconSlot - 1, iconSlot + 19, false));
        content.add(new MenuTexture.Well(iconSlot));
        content.add(MenuTexture.Label.centered(iconSlot + 8, iconSlot + 10, label, Tone.PRIMARY));
    }

    private static int modeSlotOf(TpsDisplayMode mode) {
        return MODE_ROW_START + mode.ordinal() * 3;
    }

    private static String modeLabel(TpsDisplayMode mode) {
        return switch (mode) {
            case TAB -> "TABLISTE";
            case ACTION_BAR -> "ACTIONBAR";
            case BOSS_BAR -> "BOSSBAR";
        };
    }

    public PlayerMenu(MenuService menus, Player viewer) {
        super(menus, viewer, MenuTab.OPTIONS, TEXTURE, TITLE, TEXTURED_TITLE);
    }

    public boolean canOpenServerMenu() {
        return MenuTab.SERVER.canOpen(viewer);
    }

    /** Every slot of a setting card (icon, label row and toggle) triggers the same setting. */
    public static Setting settingAt(int slot) {
        int row = slot / 9;
        if (row < 1 || row > 3) {
            return null;
        }
        return switch ((slot % 9) / 3) {
            case 0 -> Setting.CHEST_PUNCH;
            case 1 -> Setting.SOUND;
            default -> Setting.TPS_DISPLAY;
        };
    }

    private static TpsDisplayMode modeAt(int slot) {
        if (slot < MODE_ROW_START || slot >= MODE_ROW_START + MODES.length * 3) {
            return null;
        }
        return MODES[(slot - MODE_ROW_START) / 3];
    }

    @Override
    protected void renderContent() {
        ChestPunchListener chestPunch = menus.chestPunch();
        TpsDisplayManager tps = menus.tpsDisplayManager();
        boolean chestPunchEnabled = chestPunch.isEnabledFor(viewer);
        boolean soundEnabled = chestPunch.isSoundEnabledFor(viewer);
        boolean tpsEnabled = tps.isEnabledFor(viewer);
        TpsDisplayMode mode = tps.modeFor(viewer);

        List<Component> toggleHint = List.of(MenuItems.hint("Klick", "Umschalten"));
        card(CHEST_PUNCH_SLOT, icon(chestPunchEnabled ? Material.CHEST : Material.GRAY_DYE, "ChestPunch",
                chestPunchEnabled, "Schlag mit einem Item auf eine Truhe, um es einzulagern.", toggleHint),
                chestPunchEnabled, toggleHint);
        card(SOUND_SLOT, icon(soundEnabled ? Material.NOTE_BLOCK : Material.GRAY_DYE, "ChestPunch-Sound",
                soundEnabled, "Nur den ChestPunch-Sound für dich ein- oder ausschalten.", toggleHint),
                soundEnabled, toggleHint);
        List<Component> tpsHints = List.of(modeLine(mode),
                MenuItems.hint("Linksklick", "Anzeige umschalten"),
                MenuItems.hint("Rechtsklick", "Modus wechseln"));
        card(TPS_DISPLAY_SLOT, icon(tpsEnabled ? Material.CLOCK : Material.GRAY_DYE, "TPS-Anzeige",
                tpsEnabled, "Zeigt TPS und MSPT an; Actionbar und Bossbar zusätzlich Ping.", tpsHints),
                tpsEnabled, tpsHints);

        for (TpsDisplayMode option : MODES) {
            int slot = modeSlotOf(option);
            boolean selected = option == mode;
            List<Component> lore = selected
                    ? List.of(MenuItems.text("● Ausgewählt", NamedTextColor.GREEN))
                    : List.of(MenuItems.text("Zeigt die TPS-Anzeige hier an.", NamedTextColor.GRAY),
                            MenuItems.hint("Klick", "Auswählen"));
            Component name = MenuItems.title("TPS in " + option.label(),
                    selected ? NamedTextColor.GREEN : NamedTextColor.WHITE);
            inventory.setItem(slot, MenuItems.describe(
                    MenuItems.toggle(textured, selected, "Ausgewählt", "Nicht ausgewählt", List.of()), name, lore));
            ItemStack surface = MenuItems.surface(textured,
                    selected ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE, name, lore);
            inventory.setItem(slot + 1, surface);
            inventory.setItem(slot + 2, surface);
        }

        ItemStack head = MenuItems.head(viewer, MenuItems.title(viewer.getName(), NamedTextColor.GREEN),
                List.of(MenuItems.text("Diese Einstellungen gelten nur für dich.", NamedTextColor.GRAY)));
        inventory.setItem(FOOTER_SLOT, head);
    }

    private void card(int iconSlot, ItemStack icon, boolean enabled, List<Component> hints) {
        inventory.setItem(iconSlot, icon);
        ItemStack surface = MenuItems.surface(textured,
                enabled ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE,
                icon.getItemMeta().displayName(), icon.getItemMeta().lore());
        for (int slot = iconSlot + 8; slot <= iconSlot + 10; slot++) {
            inventory.setItem(slot, surface);
        }
        inventory.setItem(iconSlot + 18, MenuItems.toggle(textured, enabled, "An", "Aus", hints));
    }

    private static Component modeLine(TpsDisplayMode mode) {
        return MenuItems.text("Modus: ", NamedTextColor.GRAY)
                .append(MenuItems.text(mode.label(), NamedTextColor.AQUA));
    }

    private static ItemStack icon(Material material, String name, boolean enabled, String description,
            List<Component> hints) {
        List<Component> lore = new ArrayList<>(MenuItems.wrap(description, NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(MenuItems.stateLine(enabled, "An", "Aus"));
        lore.add(Component.empty());
        lore.addAll(hints);
        return MenuItems.item(material, MenuItems.title(name, MenuItems.stateColor(enabled)), lore, enabled);
    }

    @Override
    protected void handleClick(int slot, ClickType click) {
        TpsDisplayMode mode = modeAt(slot);
        if (mode != null) {
            selectMode(mode);
            return;
        }
        Setting setting = settingAt(slot);
        if (setting == null) {
            return;
        }
        ChestPunchListener chestPunch = menus.chestPunch();
        TpsDisplayManager tps = menus.tpsDisplayManager();
        switch (setting) {
            case TPS_DISPLAY -> {
                if (click == ClickType.LEFT) {
                    boolean enabled = tps.toggleFor(viewer);
                    refresh(enabled);
                    message(enabled ? "personal-tps-enabled" : "personal-tps-disabled", enabled
                            ? "&7Die TPS-Anzeige ist jetzt &aan&7."
                            : "&7Die TPS-Anzeige ist jetzt &caus&7.", Map.of());
                } else if (click == ClickType.RIGHT) {
                    announceMode(tps.cycleModeFor(viewer));
                }
            }
            case CHEST_PUNCH -> {
                boolean enabled = chestPunch.toggleFor(viewer);
                refresh(enabled);
                message(enabled ? "personal-chest-punch-enabled" : "personal-chest-punch-disabled", enabled
                        ? "&7ChestPunch ist für dich jetzt &aan&7."
                        : "&7ChestPunch ist für dich jetzt &caus&7.", Map.of());
            }
            case SOUND -> {
                boolean enabled = chestPunch.toggleSoundFor(viewer);
                refresh(enabled);
                message(enabled ? "personal-sound-enabled" : "personal-sound-disabled", enabled
                        ? "&7Der ChestPunch-Sound ist für dich jetzt &aan&7."
                        : "&7Der ChestPunch-Sound ist für dich jetzt &caus&7.", Map.of());
            }
        }
    }

    private void selectMode(TpsDisplayMode target) {
        TpsDisplayManager tps = menus.tpsDisplayManager();
        if (tps.modeFor(viewer) == target) {
            return;
        }
        TpsDisplayMode mode = tps.modeFor(viewer);
        for (int i = 0; i < MODES.length && mode != target; i++) {
            mode = tps.cycleModeFor(viewer);
        }
        announceMode(mode);
    }

    private void announceMode(TpsDisplayMode mode) {
        render();
        menus.sounds().click(viewer);
        message("personal-tps-mode", "&7Die TPS-Anzeige nutzt jetzt den Modus &b%mode%&7.",
                Map.of("mode", mode.label()));
    }

    private void refresh(boolean enabled) {
        render();
        menus.sounds().toggle(viewer, enabled);
    }
}
