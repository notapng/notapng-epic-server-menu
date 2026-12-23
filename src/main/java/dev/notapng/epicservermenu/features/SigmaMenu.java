package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.commands.SigmaCommand;
import dev.notapng.epicservermenu.gui.MenuItems;
import dev.notapng.epicservermenu.gui.MenuTexture;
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

/** Server tab: feature icons with a status lamp underneath, plus live server stats. */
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
        if (FEATURES.length > 14) {
            throw new IllegalStateException("SigmaMenu layout supports at most 14 features");
        }
        TEXTURE = new MenuTexture("notapng_sigma_menu", "gui/sigma_menu", ROWS,
                withTabs(MenuTab.SERVER, List.of()));
    }

    private final FeatureManager features;

    public SigmaMenu(MenuService menus, Player viewer) {
        super(menus, viewer, MenuTab.SERVER, TEXTURE, TITLE, TEXTURED_TITLE);
        this.features = menus.features();
    }

    /** Seven icons in each of rows 1 and 3; rows 2 and 4 hold their status lamps. */
    public static int slotOf(Feature feature) {
        int index = feature.ordinal();
        return (1 + index / 7 * 2) * 9 + 1 + index % 7;
    }

    public static int lampSlotOf(Feature feature) {
        return slotOf(feature) + 9;
    }

    public Feature featureAt(int slot) {
        for (Feature feature : FEATURES) {
            if (slot == slotOf(feature) || slot == lampSlotOf(feature)) {
                return feature;
            }
        }
        return null;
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
        if (feature == Feature.NO_GHAST_GRIEF || feature == Feature.NO_WITHER_GRIEF) {
            boolean damage = features.isMobDamageEnabled(feature);
            lore.add(MenuItems.text("Mob-Schaden: ", NamedTextColor.GRAY)
                    .append(MenuItems.text(damage ? "An" : "Aus", MenuItems.stateColor(damage))));
        }
        if (feature == Feature.SLEEP_VOTE) {
            lore.add(MenuItems.text("Schlafquote: " + features.sleepingPercentage() + " % pro Welt",
                    NamedTextColor.YELLOW));
            lore.add(MenuItems.text("/sigma sleep-vote <1-100>", NamedTextColor.GRAY));
        }
        if (feature == Feature.LPC && !menus.plugin().getServer().getPluginManager().isPluginEnabled("LuckPerms")) {
            lore.add(MenuItems.text("LuckPerms fehlt; LPC bleibt inaktiv.", NamedTextColor.YELLOW));
        }
        lore.add(Component.empty());
        lore.addAll(hints(feature));
        return MenuItems.item(feature.icon(),
                MenuItems.title(feature.displayName(), MenuItems.stateColor(enabled)), lore, enabled);
    }

    private static List<Component> hints(Feature feature) {
        List<Component> hints = new ArrayList<>();
        hints.add(MenuItems.hint("Linksklick", "Umschalten"));
        if (feature == Feature.NO_CREEPER_GRIEF
                || feature == Feature.NO_GHAST_GRIEF || feature == Feature.NO_WITHER_GRIEF) {
            hints.add(MenuItems.hint("Rechtsklick", "Schaden umschalten"));
        }
        if (feature == Feature.SLEEP_VOTE) {
            hints.add(MenuItems.hint("Rechtsklick", "Schlafquote wechseln"));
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

        if (feature == Feature.SLEEP_VOTE && click.isRightClick()) {
            features.cycleSleepingPercentage();
            render();
            menus.sounds().click(viewer);
            return;
        }
        if ((feature == Feature.NO_GHAST_GRIEF || feature == Feature.NO_WITHER_GRIEF) && click.isRightClick()) {
            boolean damage = features.toggleMobDamage(feature);
            render();
            menus.sounds().toggle(viewer, damage);
            message("mob-damage", "&7%feature%-Schaden ist jetzt %state%&7.",
                    Map.of("feature", feature.displayName(), "state", damage ? "&aan" : "&caus"));
            return;
        }

        boolean enabled = features.toggle(feature);
        render();
        menus.sounds().toggle(viewer, enabled);
        viewer.sendMessage(SigmaCommand.stateMessage(menus.plugin(), feature, enabled));
    }
}
