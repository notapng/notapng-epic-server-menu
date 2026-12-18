package dev.notapng.epicservermenu.gui;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

public final class MenuItems {

    private static final int WRAP_WIDTH = 34;

    private MenuItems() {
    }

    public static Component text(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    public static Component title(String text, TextColor color) {
        return text(text, color).decorate(TextDecoration.BOLD);
    }

    public static Component stateLine(boolean enabled, String onLabel, String offLabel) {
        return text("Status: ", NamedTextColor.GRAY)
                .append(text("● " + (enabled ? onLabel : offLabel), stateColor(enabled)));
    }

    public static Component hint(String action, String effect) {
        return text("» ", NamedTextColor.DARK_GRAY)
                .append(text(action + ": ", NamedTextColor.YELLOW))
                .append(text(effect, NamedTextColor.GRAY));
    }

    public static NamedTextColor stateColor(boolean enabled) {
        return enabled ? NamedTextColor.GREEN : NamedTextColor.RED;
    }

    public static List<Component> wrap(String text, TextColor color) {
        List<Component> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && line.length() + 1 + word.length() > WRAP_WIDTH) {
                lines.add(text(line.toString(), color));
                line.setLength(0);
            }
            if (!line.isEmpty()) {
                line.append(' ');
            }
            line.append(word);
        }
        if (!line.isEmpty()) {
            lines.add(text(line.toString(), color));
        }
        return lines;
    }

    public static ItemStack item(Material material, Component name, List<Component> lore, boolean glint) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(glint);
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack head(OfflinePlayer owner, Component name, List<Component> lore) {
        ItemStack item = item(Material.PLAYER_HEAD, name, lore, false);
        if (item.getItemMeta() instanceof SkullMeta skull) {
            skull.setOwningPlayer(owner);
            item.setItemMeta(skull);
        }
        return item;
    }

    public static ItemStack lamp(boolean enabled, String onLabel, String offLabel, List<Component> hints) {
        List<Component> lore = new ArrayList<>();
        lore.add(stateLine(enabled, onLabel, offLabel));
        lore.addAll(hints);
        return item(enabled ? Material.LIME_DYE : Material.RED_DYE,
                title("● " + (enabled ? onLabel : offLabel), stateColor(enabled)), lore, false);
    }

    /** A status lamp; with the menu texture active it is drawn as a toggle switch. */
    public static ItemStack toggle(boolean textured, boolean enabled, String onLabel, String offLabel,
            List<Component> hints) {
        ItemStack lamp = lamp(enabled, onLabel, offLabel, hints);
        return textured ? model(lamp, enabled ? MenuIcon.TOGGLE_ON : MenuIcon.TOGGLE_OFF) : lamp;
    }

    /**
     * A clickable area of a button. With the menu texture it is invisible so the texture shows through;
     * otherwise the fallback material (usually a glass pane) stands in.
     */
    public static ItemStack surface(boolean textured, Material fallback, Component name, List<Component> lore) {
        ItemStack item = item(fallback, name, lore, false);
        return textured ? model(item, MenuIcon.BLANK) : item;
    }

    public static ItemStack describe(ItemStack item, Component name, List<Component> lore) {
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack model(ItemStack item, MenuIcon icon) {
        ItemMeta meta = item.getItemMeta();
        meta.setItemModel(icon.key());
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack amount(ItemStack item, long amount) {
        item.setAmount((int) Math.clamp(amount, 1L, item.getMaxStackSize()));
        return item;
    }

    public static ItemStack closeButton(boolean textured) {
        return surface(textured, Material.BARRIER, title("Schließen", NamedTextColor.RED),
                List.of(hint("Klick", "Menü schließen")));
    }

    public static ItemStack filler(Material material) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setHideTooltip(true);
        item.setItemMeta(meta);
        return item;
    }

    /** Fallback design: fills every empty slot with a tooltip-less pane. */
    public static void fillEmpty(Inventory inventory, Material material) {
        ItemStack filler = filler(material);
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (inventory.getItem(slot) == null) {
                inventory.setItem(slot, filler);
            }
        }
    }
}
