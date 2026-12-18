package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.gui.MenuItems;
import dev.notapng.epicservermenu.gui.MenuSkin;
import dev.notapng.epicservermenu.gui.MenuTexture;
import dev.notapng.epicservermenu.messages.ConfiguredMessages;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * A page of the game menu: the tab bar in the top row plus page content below. With Nexo the page is a
 * full-screen texture with invisible click areas; without it a glass-pane design is used.
 */
public abstract class MenuPage implements InventoryHolder {

    public static final String MOD_PERMISSION = "notapng-epic-server-menu.mod";
    public static final int ROWS = 6;

    protected final MenuService menus;
    protected final Player viewer;
    protected final boolean textured;
    protected final Inventory inventory;
    private final MenuTab tab;

    protected MenuPage(MenuService menus, Player viewer, MenuTab tab, MenuTexture texture,
            Component fallbackTitle, Component texturedTitle) {
        this.menus = menus;
        this.viewer = viewer;
        this.tab = tab;
        MenuSkin.Look look = menus.skin().look(texture, fallbackTitle, texturedTitle);
        this.textured = look.textured();
        this.inventory = Bukkit.createInventory(this, texture.rows() * 9, look.title());
    }

    /** Elements shared by every page: the tab bar with {@code tab} selected. */
    protected static List<MenuTexture.Element> withTabs(MenuTab tab, List<MenuTexture.Element> content) {
        List<MenuTexture.Element> elements = new ArrayList<>(MenuTab.elements(tab));
        elements.addAll(content);
        return elements;
    }

    public final void render() {
        inventory.clear();
        renderTabs();
        renderContent();
        if (!textured) {
            MenuItems.fillEmpty(inventory, Material.BLACK_STAINED_GLASS_PANE);
        }
    }

    protected abstract void renderContent();

    /** Handles a click on a content slot (rows 1 and below). */
    protected abstract void handleClick(int slot, ClickType click);

    /** Pages showing live values are re-rendered every second while open. */
    public boolean refreshesAutomatically() {
        return false;
    }

    /** Whether clicking this page's own tab should reopen the tab's main page. */
    protected boolean isSubPage() {
        return false;
    }

    public final void click(int slot, ClickType click) {
        if (slot == MenuTab.CLOSE_SLOT) {
            menus.sounds().click(viewer);
            menus.close(viewer);
            return;
        }
        MenuTab clickedTab = MenuTab.bySlot(slot);
        if (clickedTab == null) {
            handleClick(slot, click);
            return;
        }
        if (clickedTab == tab && !isSubPage()) {
            return;
        }
        if (!clickedTab.canOpen(viewer)) {
            menus.sounds().deny(viewer);
            viewer.sendMessage(Component.text("Dafür fehlt dir die Berechtigung.", NamedTextColor.RED));
            return;
        }
        menus.sounds().page(viewer);
        menus.openLater(viewer, clickedTab);
    }

    private void renderTabs() {
        for (MenuTab menuTab : MenuTab.values()) {
            boolean active = menuTab == tab;
            boolean allowed = menuTab.canOpen(viewer);
            Component name = MenuItems.title(menuTab.displayName(),
                    active ? NamedTextColor.GREEN : allowed ? NamedTextColor.WHITE : NamedTextColor.RED);
            List<Component> lore = new ArrayList<>(MenuItems.wrap(menuTab.description(), NamedTextColor.GRAY));
            lore.add(Component.empty());
            if (active) {
                lore.add(MenuItems.text("● Hier bist du gerade", NamedTextColor.GREEN));
            } else if (allowed) {
                lore.add(MenuItems.hint("Klick", "Öffnen"));
            } else {
                lore.add(MenuItems.text("✖ Keine Berechtigung", NamedTextColor.RED));
            }
            int slot = menuTab.firstSlot();
            if (textured) {
                ItemStack surface = MenuItems.surface(true, Material.GLASS_PANE, name, lore);
                inventory.setItem(slot, surface);
                inventory.setItem(slot + 1, surface);
            } else {
                inventory.setItem(slot, MenuItems.item(menuTab.icon(), name, lore, active));
                inventory.setItem(slot + 1, MenuItems.item(active ? Material.LIME_STAINED_GLASS_PANE
                        : Material.GRAY_STAINED_GLASS_PANE, name, lore, false));
            }
        }
        inventory.setItem(MenuTab.CLOSE_SLOT, MenuItems.closeButton(textured));
    }

    protected void message(String key, String fallback, Map<String, String> placeholders) {
        viewer.sendMessage(ConfiguredMessages.component(
                menus.plugin(), "messages." + key, fallback, placeholders));
    }

    public Player viewer() {
        return viewer;
    }

    public UUID getOwnerId() {
        return viewer.getUniqueId();
    }

    public boolean isTextured() {
        return textured;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
