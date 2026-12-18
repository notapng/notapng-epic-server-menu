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

    public static ItemStack closeButton() {
        return item(Material.BARRIER, title("Schließen", NamedTextColor.RED),
                List.of(hint("Klick", "Menü schließen")), false);
    }

    public static ItemStack filler(Material material) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setHideTooltip(true);
        item.setItemMeta(meta);
        return item;
    }

    /** Fills the outer ring of a chest inventory with panes; the four corners get the accent pane. */
    public static void frame(Inventory inventory, Material border, Material accent) {
        int size = inventory.getSize();
        int rows = size / 9;
        ItemStack borderItem = filler(border);
        ItemStack accentItem = filler(accent);
        for (int slot = 0; slot < size; slot++) {
            int row = slot / 9;
            int column = slot % 9;
            boolean edgeRow = row == 0 || row == rows - 1;
            boolean edgeColumn = column == 0 || column == 8;
            if (edgeRow || edgeColumn) {
                inventory.setItem(slot, edgeRow && edgeColumn ? accentItem : borderItem);
            }
        }
    }
}
