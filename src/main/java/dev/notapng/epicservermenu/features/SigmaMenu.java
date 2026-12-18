package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.gui.MenuItems;
import dev.notapng.epicservermenu.gui.MenuSkin;
import dev.notapng.epicservermenu.gui.MenuTexture;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class SigmaMenu implements InventoryHolder {

    public static final int ROWS = 6;
    public static final int HEADER_SLOT = 4;
    public static final int PERSONAL_SLOT = 48;
    public static final int CLOSE_SLOT = 50;
    private static final int FEATURES_PER_ROW = 4;
    private static final Feature[] FEATURES = Feature.values();

    public static final Component TITLE = Component.text()
            .append(Component.text("✦ ", NamedTextColor.LIGHT_PURPLE))
            .append(Component.text("Servermenü", NamedTextColor.DARK_PURPLE, TextDecoration.BOLD))
            .append(Component.text(" ✦", NamedTextColor.LIGHT_PURPLE))
            .build();
    private static final Component TEXTURED_TITLE =
            Component.text("Servermenü", NamedTextColor.WHITE, TextDecoration.BOLD);

    public static final MenuTexture TEXTURE;

    static {
        if (FEATURES.length > FEATURES_PER_ROW * 2) {
            throw new IllegalStateException("SigmaMenu layout supports at most 8 features");
        }
        Set<Integer> framed = new HashSet<>(Set.of(HEADER_SLOT, PERSONAL_SLOT, CLOSE_SLOT));
        Set<Integer> highlighted = new HashSet<>();
        for (Feature feature : FEATURES) {
            framed.add(slotOf(feature));
            framed.add(lampSlotOf(feature));
            highlighted.add(slotOf(feature));
        }
        TEXTURE = new MenuTexture("notapng_sigma_menu", "gui/sigma_menu", ROWS, framed, highlighted,
                MenuTexture.Palette.VIOLET);
    }

    private final FeatureManager features;
    private final Player viewer;
    private final boolean textured;
    private final Inventory inventory;

    public SigmaMenu(FeatureManager features, MenuSkin skin, Player viewer) {
        this.features = features;
        this.viewer = viewer;
        MenuSkin.Look look = skin.look(TEXTURE, TITLE, TEXTURED_TITLE);
        this.textured = look.textured();
        this.inventory = Bukkit.createInventory(this, ROWS * 9, look.title());
        render();
    }

    /** Feature icons sit in every second column of rows 1 and 3; their status lamp is directly below. */
    public static int slotOf(Feature feature) {
        int index = feature.ordinal();
        return 10 + (index / FEATURES_PER_ROW) * 18 + (index % FEATURES_PER_ROW) * 2;
    }

    public static int lampSlotOf(Feature feature) {
        return slotOf(feature) + 9;
    }

    public Feature featureAt(int slot) {
        for (Feature feature : FEATURES) {
            if (slotOf(feature) == slot || lampSlotOf(feature) == slot) {
                return feature;
            }
        }
        return null;
    }

    public boolean isTextured() {
        return textured;
    }

    public void render() {
        if (!textured) {
            MenuItems.frame(inventory, Material.BLACK_STAINED_GLASS_PANE, Material.PURPLE_STAINED_GLASS_PANE);
        }
        inventory.setItem(HEADER_SLOT, header());
        for (Feature feature : FEATURES) {
            boolean enabled = features.isEnabled(feature);
            inventory.setItem(slotOf(feature), icon(feature, enabled));
            inventory.setItem(lampSlotOf(feature), MenuItems.lamp(enabled, "Aktiviert", "Deaktiviert",
                    lampHints(feature)));
        }
        inventory.setItem(PERSONAL_SLOT, MenuItems.head(viewer,
                MenuItems.title("Persönliche Einstellungen", NamedTextColor.AQUA),
                List.of(MenuItems.text("ChestPunch, Sound und TPS-Anzeige", NamedTextColor.GRAY),
                        MenuItems.text("nur für dich einstellen.", NamedTextColor.GRAY),
                        Component.empty(),
                        MenuItems.hint("Klick", "Öffnen"))));
        inventory.setItem(CLOSE_SLOT, MenuItems.closeButton());
    }

    private ItemStack header() {
        long active = Arrays.stream(FEATURES).filter(features::isEnabled).count();
        return MenuItems.item(Material.NETHER_STAR, MenuItems.title("Servermenü", NamedTextColor.LIGHT_PURPLE),
                List.of(MenuItems.text("Serverweite Funktionen verwalten.", NamedTextColor.GRAY),
                        Component.empty(),
                        MenuItems.text("Aktiv: ", NamedTextColor.GRAY)
                                .append(MenuItems.text(active + "/" + FEATURES.length, NamedTextColor.GREEN)),
                        Component.empty(),
                        MenuItems.hint("Linksklick", "Funktion umschalten")),
                true);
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
        lore.addAll(lampHints(feature));
        return MenuItems.item(feature.icon(),
                MenuItems.title(feature.displayName(), MenuItems.stateColor(enabled)), lore, enabled);
    }

    private static List<Component> lampHints(Feature feature) {
        List<Component> hints = new ArrayList<>();
        hints.add(MenuItems.hint("Linksklick", "Umschalten"));
        if (feature == Feature.NO_CREEPER_GRIEF) {
            hints.add(MenuItems.hint("Rechtsklick", "Schaden umschalten"));
        }
        return hints;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
