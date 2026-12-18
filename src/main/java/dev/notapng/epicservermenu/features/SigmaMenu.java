package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.commands.SigmaCommand;
import dev.notapng.epicservermenu.gui.MenuItems;
import dev.notapng.epicservermenu.gui.MenuTexture;
import dev.notapng.epicservermenu.gui.MenuTexture.Tone;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/** Server tab (/sigma): one tile per feature with icon, label and toggle switch, plus live server stats. */
public final class SigmaMenu extends MenuPage {

    public static final int ROWS = MenuPage.ROWS;
    public static final int PERSONAL_SLOT = MenuTab.OPTIONS.firstSlot();
    public static final int CLOSE_SLOT = MenuTab.CLOSE_SLOT;
    private static final int ACTIVE_SLOT = 45;
    private static final int TPS_SLOT = 48;
    private static final int ONLINE_SLOT = 51;
    private static final Feature[] FEATURES = Feature.values();

    public static final Component TITLE = Component.text()
            .append(Component.text("✦ ", NamedTextColor.GREEN))
            .append(Component.text("Servermenü", NamedTextColor.DARK_GREEN, TextDecoration.BOLD))
            .append(Component.text(" ✦", NamedTextColor.GREEN))
            .build();
    private static final Component TEXTURED_TITLE =
            Component.text("Servermenü", NamedTextColor.WHITE, TextDecoration.BOLD);

    public static final MenuTexture TEXTURE;

    static {
        if (FEATURES.length > 8) {
            throw new IllegalStateException("SigmaMenu layout supports at most 8 features");
        }
        List<MenuTexture.Element> content = new ArrayList<>();
        content.add(new MenuTexture.Divider(13, 40));
        for (Feature feature : FEATURES) {
            int slot = slotOf(feature);
            String[] label = label(feature);
            content.add(new MenuTexture.Card(slot, slot + 3, false));
            content.add(new MenuTexture.Well(slot));
            content.add(new MenuTexture.Label(slot + 1, slot + 2, 3, label[0], Tone.PRIMARY));
            content.add(new MenuTexture.Label(slot + 1, slot + 2, 10, label[1], Tone.MUTED));
        }
        stat(content, ACTIVE_SLOT, "AKTIV");
        stat(content, TPS_SLOT, "TPS");
        stat(content, ONLINE_SLOT, "ONLINE");
        TEXTURE = new MenuTexture("notapng_sigma_menu", "gui/sigma_menu", ROWS,
                withTabs(MenuTab.SERVER, content));
    }

    private static void stat(List<MenuTexture.Element> content, int slot, String label) {
        content.add(new MenuTexture.Card(slot, slot + 2, true));
        content.add(new MenuTexture.Well(slot));
        content.add(MenuTexture.Label.centered(slot + 1, slot + 2, label, Tone.ACCENT));
    }

    private final FeatureManager features;

    public SigmaMenu(MenuService menus, Player viewer) {
        super(menus, viewer, MenuTab.SERVER, TEXTURE, TITLE, TEXTURED_TITLE);
        this.features = menus.features();
    }

    /** First slot of a feature tile: two tiles per row in rows 1-4, separated by the middle column. */
    public static int slotOf(Feature feature) {
        int index = feature.ordinal();
        return (1 + index / 2) * 9 + (index % 2) * 5;
    }

    public static int lampSlotOf(Feature feature) {
        return slotOf(feature) + 3;
    }

    public Feature featureAt(int slot) {
        for (Feature feature : FEATURES) {
            int first = slotOf(feature);
            if (slot >= first && slot <= first + 3) {
                return feature;
            }
        }
        return null;
    }

    private static String[] label(Feature feature) {
        return switch (feature) {
            case CHEST_PUNCH -> new String[] {"CHEST", "PUNCH"};
            case NO_CREEPER_GRIEF -> new String[] {"CREEPER", "SCHUTZ"};
            case NO_ENDERMAN_GRIEF -> new String[] {"ENDER", "SCHUTZ"};
            case KEEP_INVENTORY -> new String[] {"INVENTAR", "BEHALTEN"};
            case TIME_PAUSE -> new String[] {"ZEIT", "PAUSE"};
            case TIME_PER_DAY -> new String[] {"SPIELZEIT", "LIMIT"};
            case FIRST_JOIN_RECIPES -> new String[] {"REZEPTE", "BEIM JOIN"};
            case TRIAL_OMEN -> new String[] {"TRIAL", "OMEN"};
        };
    }

    @Override
    public boolean refreshesAutomatically() {
        return true;
    }

    @Override
    protected void renderContent() {
        for (Feature feature : FEATURES) {
            boolean enabled = features.isEnabled(feature);
            int slot = slotOf(feature);
            ItemStack icon = icon(feature, enabled);
            inventory.setItem(slot, icon);
            ItemStack surface = MenuItems.surface(textured,
                    enabled ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE,
                    icon.getItemMeta().displayName(), icon.getItemMeta().lore());
            inventory.setItem(slot + 1, surface);
            inventory.setItem(slot + 2, surface);
            inventory.setItem(lampSlotOf(feature),
                    MenuItems.toggle(textured, enabled, "Aktiviert", "Deaktiviert", hints(feature)));
        }
        renderStats();
    }

    private void renderStats() {
        long active = Arrays.stream(FEATURES).filter(features::isEnabled).count();
        stat(ACTIVE_SLOT, MenuItems.amount(MenuItems.item(Material.NETHER_STAR,
                MenuItems.title("Aktive Funktionen", NamedTextColor.GREEN),
                List.of(MenuItems.text(active + " von " + FEATURES.length + " Funktionen sind an.",
                        NamedTextColor.GRAY)), true), active));

        double tps = menus.tpsDisplayManager().tps();
        NamedTextColor tpsColor = tps >= 18.0 ? NamedTextColor.GREEN
                : tps >= 15.0 ? NamedTextColor.YELLOW : NamedTextColor.RED;
        stat(TPS_SLOT, MenuItems.amount(MenuItems.item(Material.CLOCK,
                MenuItems.title("Serverleistung", NamedTextColor.GREEN),
                List.of(MenuItems.text("TPS: ", NamedTextColor.GRAY)
                        .append(MenuItems.text(String.format(Locale.ROOT, "%.1f", tps), tpsColor)),
                        MenuItems.text("20 TPS sind das Maximum.", NamedTextColor.DARK_GRAY)), false),
                Math.round(tps)));

        int online = menus.plugin().getServer().getOnlinePlayers().size();
        stat(ONLINE_SLOT, MenuItems.amount(MenuItems.head(viewer,
                MenuItems.title("Spieler online", NamedTextColor.GREEN),
                List.of(MenuItems.text(online + (online == 1 ? " Spieler ist" : " Spieler sind") + " online.",
                        NamedTextColor.GRAY))), online));
    }

    private void stat(int slot, ItemStack item) {
        inventory.setItem(slot, item);
        ItemStack surface = MenuItems.surface(textured, Material.GREEN_STAINED_GLASS_PANE,
                item.getItemMeta().displayName(), item.getItemMeta().lore());
        inventory.setItem(slot + 1, surface);
        inventory.setItem(slot + 2, surface);
    }

    private ItemStack icon(Feature feature, boolean enabled) {
        List<Component> lore = new ArrayList<>(MenuItems.wrap(feature.description(), NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(MenuItems.stateLine(enabled, "Aktiviert", "Deaktiviert"));
        if (feature == Feature.NO_CREEPER_GRIEF) {
            boolean damage = features.isCreeperDamageEnabled();
            lore.add(MenuItems.text("Creeper-Schaden: ", NamedTextColor.GRAY)
                    .append(MenuItems.text(damage ? "An" : "Aus", MenuItems.stateColor(damage))));
        }
        lore.add(Component.empty());
        lore.addAll(hints(feature));
        return MenuItems.item(feature.icon(),
                MenuItems.title(feature.displayName(), MenuItems.stateColor(enabled)), lore, enabled);
    }

    private static List<Component> hints(Feature feature) {
        List<Component> hints = new ArrayList<>();
        hints.add(MenuItems.hint("Linksklick", "Umschalten"));
        if (feature == Feature.NO_CREEPER_GRIEF) {
            hints.add(MenuItems.hint("Rechtsklick", "Schaden umschalten"));
        }
        return hints;
    }

    @Override
    protected void handleClick(int slot, ClickType click) {
        Feature feature = featureAt(slot);
        if (feature == null) {
            return;
        }
        if (!viewer.hasPermission(SigmaCommand.PERMISSION)) {
            viewer.closeInventory();
            return;
        }

        if (feature == Feature.NO_CREEPER_GRIEF && click.isRightClick()) {
            boolean damageEnabled = features.toggleCreeperDamage();
            render();
            menus.sounds().toggle(viewer, damageEnabled);
            String key = damageEnabled ? "creeper-damage-enabled" : "creeper-damage-disabled";
            String fallback = damageEnabled
                    ? "&7Creeper-Schaden ist jetzt &aaktiviert&7."
                    : "&7Creeper-Schaden ist jetzt &cdeaktiviert&7.";
            message(key, fallback, Map.of());
            return;
        }

        boolean enabled = features.toggle(feature);
        render();
        menus.sounds().toggle(viewer, enabled);
        viewer.sendMessage(SigmaCommand.stateMessage(menus.plugin(), feature, enabled));
    }
}
