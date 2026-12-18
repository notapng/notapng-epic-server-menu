package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.gui.MenuIcon;
import dev.notapng.epicservermenu.gui.MenuItems;
import dev.notapng.epicservermenu.gui.MenuTexture;
import dev.notapng.epicservermenu.gui.MenuTexture.Tone;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/** Moderation actions for one player; they run the plugin's own /heal, /feed, /fly and /kick commands. */
public final class PlayerActionMenu extends MenuPage {

    public enum Action {
        HEAL(12, Material.GOLDEN_APPLE, "Heilen", "HEILEN", "VOLLE HP", "heal %s"),
        FEED(15, Material.COOKED_BEEF, "Sättigen", "ESSEN", "HUNGER VOLL", "feed %s"),
        FLY(30, Material.FEATHER, "Fliegen", "FLIEGEN", "AN ODER AUS", "fly %s"),
        KICK(33, Material.IRON_DOOR, "Kicken", "KICKEN", "SHIFT-KLICK", "kick %s Vom Servermenü entfernt");

        private final int slot;
        private final Material icon;
        private final String displayName;
        private final String label;
        private final String subtitle;
        private final String command;

        Action(int slot, Material icon, String displayName, String label, String subtitle, String command) {
            this.slot = slot;
            this.icon = icon;
            this.displayName = displayName;
            this.label = label;
            this.subtitle = subtitle;
            this.command = command;
        }

        public int slot() {
            return slot;
        }

        /** Each action tile covers three columns of two rows. */
        static Action at(int slot) {
            for (Action action : values()) {
                int offset = slot - action.slot;
                if (offset >= 0 && offset <= 11 && offset % 9 <= 2) {
                    return action;
                }
            }
            return null;
        }
    }

    public static final int TARGET_SLOT = 19;
    public static final int BACK_SLOT = 45;

    public static final Component TITLE = Component.text()
            .append(Component.text("✦ ", NamedTextColor.GREEN))
            .append(Component.text("Spieler verwalten", NamedTextColor.DARK_GREEN, TextDecoration.BOLD))
            .build();
    private static final Component TEXTURED_TITLE =
            Component.text("Spieler verwalten", NamedTextColor.WHITE, TextDecoration.BOLD);

    public static final MenuTexture TEXTURE;

    static {
        List<MenuTexture.Element> content = new ArrayList<>();
        content.add(new MenuTexture.Card(9, 38, true));
        content.add(new MenuTexture.Well(TARGET_SLOT));
        content.add(MenuTexture.Label.centered(27, 29, "AUSGEWÄHLT", Tone.MUTED));
        for (Action action : Action.values()) {
            Tone tone = action == Action.KICK ? Tone.DANGER : Tone.PRIMARY;
            content.add(new MenuTexture.Card(action.slot, action.slot + 11, false));
            content.add(new MenuTexture.Well(action.slot));
            content.add(MenuTexture.Label.centered(action.slot + 1, action.slot + 2, action.label, tone));
            content.add(MenuTexture.Label.centered(action.slot + 9, action.slot + 11, action.subtitle, Tone.MUTED));
        }
        content.add(new MenuTexture.Card(BACK_SLOT, BACK_SLOT + 2, true));
        content.add(new MenuTexture.Well(BACK_SLOT));
        content.add(MenuTexture.Label.centered(BACK_SLOT + 1, BACK_SLOT + 2, "ZURÜCK", Tone.ACCENT));
        TEXTURE = new MenuTexture("notapng_player_action_menu", "gui/player_action_menu", ROWS,
                withTabs(MenuTab.PLAYERS, content));
    }

    private final UUID targetId;
    private final int returnPage;

    public PlayerActionMenu(MenuService menus, Player viewer, UUID targetId, int returnPage) {
        super(menus, viewer, MenuTab.PLAYERS, TEXTURE, TITLE, TEXTURED_TITLE);
        this.targetId = targetId;
        this.returnPage = returnPage;
    }

    public UUID targetId() {
        return targetId;
    }

    @Override
    protected boolean isSubPage() {
        return true;
    }

    private Player target() {
        return menus.plugin().getServer().getPlayer(targetId);
    }

    @Override
    protected void renderContent() {
        Player target = target();
        String name = target == null ? "Offline" : target.getName();
        if (target != null) {
            inventory.setItem(TARGET_SLOT, MenuItems.head(target, MenuItems.title(name, NamedTextColor.GREEN),
                    List.of(MenuItems.text("Wähle rechts eine Aktion.", NamedTextColor.GRAY))));
        }
        for (Action action : Action.values()) {
            List<Component> lore = new ArrayList<>();
            lore.add(MenuItems.text("Ziel: ", NamedTextColor.GRAY).append(MenuItems.text(name, NamedTextColor.WHITE)));
            lore.add(Component.empty());
            lore.add(action == Action.KICK
                    ? MenuItems.hint("Shift-Klick", "Vom Server kicken")
                    : MenuItems.hint("Klick", "Ausführen"));
            Component title = MenuItems.title(action.displayName,
                    action == Action.KICK ? NamedTextColor.RED : NamedTextColor.GREEN);
            inventory.setItem(action.slot, MenuItems.item(action.icon, title, lore, false));
            ItemStack surface = MenuItems.surface(textured, action == Action.KICK
                    ? Material.RED_STAINED_GLASS_PANE : Material.LIME_STAINED_GLASS_PANE, title, lore);
            for (int offset : new int[] {1, 2, 9, 10, 11}) {
                inventory.setItem(action.slot + offset, surface);
            }
        }
        ItemStack back = MenuItems.item(Material.ARROW, MenuItems.title("Zurück", NamedTextColor.GREEN),
                List.of(MenuItems.hint("Klick", "Zur Spielerliste")), false);
        inventory.setItem(BACK_SLOT, textured ? MenuItems.model(back, MenuIcon.ARROW_LEFT) : back);
        ItemStack backSurface = MenuItems.surface(textured, Material.GREEN_STAINED_GLASS_PANE,
                MenuItems.title("Zurück", NamedTextColor.GREEN), List.of(MenuItems.hint("Klick", "Zur Spielerliste")));
        inventory.setItem(BACK_SLOT + 1, backSurface);
        inventory.setItem(BACK_SLOT + 2, backSurface);
    }

    @Override
    protected void handleClick(int slot, ClickType click) {
        if (!MenuTab.PLAYERS.canOpen(viewer)) {
            viewer.closeInventory();
            return;
        }
        if (slot >= BACK_SLOT && slot <= BACK_SLOT + 2) {
            menus.sounds().page(viewer);
            menus.later(viewer, () -> menus.openPlayerList(viewer, returnPage));
            return;
        }
        Action action = Action.at(slot);
        if (action == null) {
            return;
        }
        Player target = target();
        if (target == null) {
            menus.sounds().deny(viewer);
            viewer.sendMessage(Component.text("Dieser Spieler ist nicht mehr online.", NamedTextColor.RED));
            menus.later(viewer, () -> menus.openPlayerList(viewer, returnPage));
            return;
        }
        if (action == Action.KICK && !click.isShiftClick()) {
            menus.sounds().deny(viewer);
            viewer.sendMessage(Component.text("Zum Kicken bitte Shift-Klick benutzen.", NamedTextColor.YELLOW));
            return;
        }
        menus.sounds().click(viewer);
        viewer.performCommand("notapng-epic-server-menu:" + action.command.formatted(target.getName()));
        if (action == Action.KICK) {
            menus.later(viewer, () -> menus.openPlayerList(viewer, returnPage));
        }
    }
}
