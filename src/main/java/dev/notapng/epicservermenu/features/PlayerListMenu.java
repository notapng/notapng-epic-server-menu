package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.gui.MenuIcon;
import dev.notapng.epicservermenu.gui.MenuItems;
import dev.notapng.epicservermenu.gui.MenuTexture;
import dev.notapng.epicservermenu.gui.MenuTexture.Tone;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/** Players tab: online players as heads (28 per page); a click opens the moderation actions. */
public final class PlayerListMenu extends MenuPage {

    public static final int PREVIOUS_SLOT = 45;
    public static final int PAGE_SLOT = 49;
    public static final int NEXT_SLOT = 53;
    private static final int[] HEAD_SLOTS = headSlots();

    public static final Component TITLE = Component.text()
            .append(Component.text("✦ ", NamedTextColor.GREEN))
            .append(Component.text("Spieler", NamedTextColor.DARK_GREEN, TextDecoration.BOLD))
            .append(Component.text(" ✦", NamedTextColor.GREEN))
            .build();
    private static final Component TEXTURED_TITLE =
            Component.text("Spieler", NamedTextColor.WHITE, TextDecoration.BOLD);

    public static final MenuTexture TEXTURE;

    static {
        List<MenuTexture.Element> content = new ArrayList<>();
        content.add(new MenuTexture.Card(9, 44, false));
        for (int slot : HEAD_SLOTS) {
            content.add(new MenuTexture.Well(slot));
        }
        content.add(new MenuTexture.Card(PREVIOUS_SLOT, NEXT_SLOT, true));
        content.add(new MenuTexture.Well(PREVIOUS_SLOT));
        content.add(MenuTexture.Label.centered(PREVIOUS_SLOT + 1, PAGE_SLOT - 1, "SPIELERLISTE", Tone.ACCENT));
        content.add(new MenuTexture.Well(PAGE_SLOT));
        content.add(MenuTexture.Label.centered(PAGE_SLOT + 1, NEXT_SLOT - 1, "SEITE", Tone.ACCENT));
        content.add(new MenuTexture.Well(NEXT_SLOT));
        TEXTURE = new MenuTexture("notapng_player_list_menu", "gui/player_list_menu", ROWS,
                withTabs(MenuTab.PLAYERS, content));
    }

    private static int[] headSlots() {
        int[] slots = new int[28];
        int index = 0;
        for (int row = 1; row <= 4; row++) {
            for (int column = 1; column <= 7; column++) {
                slots[index++] = row * 9 + column;
            }
        }
        return slots;
    }

    private final Map<Integer, UUID> targets = new HashMap<>();
    private int page;
    private int pages = 1;

    public PlayerListMenu(MenuService menus, Player viewer, int page) {
        super(menus, viewer, MenuTab.PLAYERS, TEXTURE, TITLE, TEXTURED_TITLE);
        this.page = Math.max(0, page);
    }

    public int page() {
        return page;
    }

    @Override
    protected void renderContent() {
        List<Player> players = new ArrayList<>(menus.plugin().getServer().getOnlinePlayers());
        players.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        pages = Math.max(1, (players.size() + HEAD_SLOTS.length - 1) / HEAD_SLOTS.length);
        page = Math.min(page, pages - 1);

        targets.clear();
        int first = page * HEAD_SLOTS.length;
        for (int i = 0; i < HEAD_SLOTS.length && first + i < players.size(); i++) {
            Player target = players.get(first + i);
            boolean self = target.getUniqueId().equals(viewer.getUniqueId());
            List<Component> lore = new ArrayList<>();
            if (self) {
                lore.add(MenuItems.text("Das bist du.", NamedTextColor.GRAY));
            }
            lore.add(MenuItems.hint("Klick", "Aktionen öffnen"));
            inventory.setItem(HEAD_SLOTS[i], MenuItems.head(target,
                    MenuItems.title(target.getName(), self ? NamedTextColor.AQUA : NamedTextColor.GREEN), lore));
            targets.put(HEAD_SLOTS[i], target.getUniqueId());
        }

        if (page > 0) {
            inventory.setItem(PREVIOUS_SLOT, arrow(MenuIcon.ARROW_LEFT, "Vorherige Seite"));
        }
        if (page < pages - 1) {
            inventory.setItem(NEXT_SLOT, arrow(MenuIcon.ARROW_RIGHT, "Nächste Seite"));
        }
        inventory.setItem(PAGE_SLOT, MenuItems.amount(MenuItems.item(Material.PAPER,
                MenuItems.title("Seite " + (page + 1) + " von " + pages, NamedTextColor.GREEN),
                List.of(MenuItems.text(players.size() + " Spieler online", NamedTextColor.GRAY)), false),
                page + 1L));
    }

    private ItemStack arrow(MenuIcon icon, String name) {
        ItemStack arrow = MenuItems.item(Material.ARROW, MenuItems.title(name, NamedTextColor.GREEN),
                List.of(MenuItems.hint("Klick", "Blättern")), false);
        return textured ? MenuItems.model(arrow, icon) : arrow;
    }

    @Override
    protected void handleClick(int slot, ClickType click) {
        if (!MenuTab.PLAYERS.canOpen(viewer)) {
            viewer.closeInventory();
            return;
        }
        if (slot == PREVIOUS_SLOT && page > 0) {
            page--;
            render();
            menus.sounds().page(viewer);
            return;
        }
        if (slot == NEXT_SLOT && page < pages - 1) {
            page++;
            render();
            menus.sounds().page(viewer);
            return;
        }
        UUID target = targets.get(slot);
        if (target != null) {
            menus.sounds().click(viewer);
            int currentPage = page;
            menus.later(viewer, () -> menus.openPlayerActions(viewer, target, currentPage));
        }
    }
}
