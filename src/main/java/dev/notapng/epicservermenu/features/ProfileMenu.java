package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.features.timeperday.TimePerDayManager;
import dev.notapng.epicservermenu.features.timeperday.TimePerDaySnapshot;
import dev.notapng.epicservermenu.gui.MenuIcon;
import dev.notapng.epicservermenu.gui.MenuItems;
import dev.notapng.epicservermenu.gui.MenuTexture;
import dev.notapng.epicservermenu.gui.MenuTexture.Tone;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/** Profile tab: today's TimePerDay playtime as a progress bar plus level, session points and daily kit. */
public final class ProfileMenu extends MenuPage {

    public static final int CLOCK_SLOT = 18;
    public static final int BAR_START = 19;
    public static final int BAR_END = 25;
    public static final int STATUS_SLOT = 26;
    public static final int LEVEL_SLOT = 27;
    public static final int SESSION_SLOT = 29;
    public static final int KIT_SLOT = 32;
    public static final int DISPLAY_SLOT = 34;
    private static final int FOOTER_SLOT = 45;
    private static final int SEGMENTS = BAR_END - BAR_START + 1;

    public static final Component TITLE = Component.text()
            .append(Component.text("✦ ", NamedTextColor.GREEN))
            .append(Component.text("Profil", NamedTextColor.DARK_GREEN, TextDecoration.BOLD))
            .append(Component.text(" ✦", NamedTextColor.GREEN))
            .build();
    private static final Component TEXTURED_TITLE =
            Component.text("Profil", NamedTextColor.WHITE, TextDecoration.BOLD);

    public static final MenuTexture TEXTURE;

    static {
        List<MenuTexture.Element> content = new ArrayList<>();
        content.add(new MenuTexture.Card(9, 26, false));
        content.add(MenuTexture.Label.centered(9, 17, "VERBLEIBENDE SPIELZEIT HEUTE", Tone.PRIMARY));
        content.add(new MenuTexture.Well(CLOCK_SLOT));
        content.add(new MenuTexture.Track(BAR_START, BAR_END));
        content.add(new MenuTexture.Well(STATUS_SLOT));
        content.add(new MenuTexture.Divider(31, 40));
        tile(content, LEVEL_SLOT, "LEVEL");
        tile(content, SESSION_SLOT, "SESSION");
        tile(content, KIT_SLOT, "KIT");
        tile(content, DISPLAY_SLOT, "ANZEIGE");
        content.add(new MenuTexture.Card(FOOTER_SLOT, FOOTER_SLOT + 8, true));
        content.add(new MenuTexture.Well(FOOTER_SLOT));
        content.add(MenuTexture.Label.centered(FOOTER_SLOT + 1, FOOTER_SLOT + 8, "DEIN FORTSCHRITT", Tone.ACCENT));
        TEXTURE = new MenuTexture("notapng_profile_menu", "gui/profile_menu", ROWS,
                withTabs(MenuTab.PROFILE, content));
    }

    /** A 2x2 tile in rows 3-4: icon and value slot on top, label below. */
    private static void tile(List<MenuTexture.Element> content, int slot, String label) {
        content.add(new MenuTexture.Card(slot, slot + 10, false));
        content.add(new MenuTexture.Well(slot));
        content.add(MenuTexture.Label.centered(slot + 9, slot + 10, label, Tone.PRIMARY));
    }

    public ProfileMenu(MenuService menus, Player viewer) {
        super(menus, viewer, MenuTab.PROFILE, TEXTURE, TITLE, TEXTURED_TITLE);
    }

    @Override
    public boolean refreshesAutomatically() {
        return true;
    }

    /** Number of lit bar segments for the remaining share of the daily limit (at least one while time is left). */
    static int litSegments(long remaining, long limit) {
        if (limit <= 0L || remaining <= 0L) {
            return 0;
        }
        return (int) Math.clamp((long) Math.ceil(remaining * (double) SEGMENTS / limit), 1L, SEGMENTS);
    }

    @Override
    protected void renderContent() {
        TimePerDayManager timePerDay = menus.timePerDay();
        boolean enabled = timePerDay.isEnabled();
        TimePerDaySnapshot snapshot = timePerDay.getSnapshot(viewer);
        renderPlaytime(enabled, snapshot);

        double progressLevel = snapshot.totalLevel() + snapshot.sessionPoints();
        tile(LEVEL_SLOT, MenuItems.amount(MenuItems.item(Material.EXPERIENCE_BOTTLE,
                MenuItems.title("Level " + TimePerDayManager.formatLevel(progressLevel), NamedTextColor.GREEN),
                List.of(line("Gesamtlevel", TimePerDayManager.formatLevel(snapshot.totalLevel())),
                        line("Mit dieser Session", TimePerDayManager.formatLevel(progressLevel))),
                false), (long) progressLevel));
        tile(SESSION_SLOT, MenuItems.item(Material.AMETHYST_SHARD,
                MenuItems.title("Session-Punkte", NamedTextColor.GREEN),
                List.of(line("Heute", "+" + TimePerDayManager.formatLevel(snapshot.sessionPoints())),
                        MenuItems.text("Werden aus deinem Inventar berechnet.", NamedTextColor.DARK_GRAY)),
                snapshot.sessionPoints() > 0.0));
        int kitLevel = timePerDay.getBestKitLevelFor(snapshot.totalLevel());
        tile(KIT_SLOT, MenuItems.amount(MenuItems.item(kitLevel > 0 ? Material.CHEST : Material.BARREL,
                MenuItems.title(kitLevel > 0 ? "Kit Stufe " + kitLevel : "Noch kein Kit", NamedTextColor.GREEN),
                List.of(MenuItems.text(kitLevel > 0
                                ? "Dieses Kit bekommst du einmal am Tag."
                                : "Spiele weiter, um dein erstes Kit freizuschalten.", NamedTextColor.GRAY)),
                false), kitLevel));

        boolean actionBar = timePerDay.isShowActionBarEnabled(viewer.getUniqueId());
        List<Component> hints = List.of(
                MenuItems.text("Zeigt deine Restzeit in der Actionbar.", NamedTextColor.GRAY),
                Component.empty(),
                MenuItems.stateLine(actionBar, "An", "Aus"),
                MenuItems.hint("Klick", "Umschalten"));
        inventory.setItem(DISPLAY_SLOT, MenuItems.item(actionBar ? Material.NAME_TAG : Material.GRAY_DYE,
                MenuItems.title("Actionbar-Anzeige", MenuItems.stateColor(actionBar)), hints, actionBar));
        inventory.setItem(DISPLAY_SLOT + 1, MenuItems.toggle(textured, actionBar, "An", "Aus", hints));
        ItemStack displaySurface = MenuItems.surface(textured, Material.GREEN_STAINED_GLASS_PANE,
                MenuItems.title("Actionbar-Anzeige", MenuItems.stateColor(actionBar)), hints);
        inventory.setItem(DISPLAY_SLOT + 9, displaySurface);
        inventory.setItem(DISPLAY_SLOT + 10, displaySurface);

        inventory.setItem(FOOTER_SLOT, MenuItems.head(viewer, MenuItems.title(viewer.getName(), NamedTextColor.GREEN),
                List.of(MenuItems.text("/tpd zeigt dein Profil auch im Chat.", NamedTextColor.GRAY))));
    }

    private void renderPlaytime(boolean enabled, TimePerDaySnapshot snapshot) {
        boolean unlimited = !enabled || snapshot.unlimited();
        List<Component> lore = new ArrayList<>();
        if (!enabled) {
            lore.add(MenuItems.text("TimePerDay ist auf diesem Server aus.", NamedTextColor.GRAY));
        } else if (snapshot.unlimited()) {
            lore.add(MenuItems.text("Für dich gilt kein Tageslimit.", NamedTextColor.GRAY));
        } else {
            lore.add(line("Gespielt", TimePerDayManager.formatTime(snapshot.played())));
            lore.add(line("Limit", TimePerDayManager.formatTime(snapshot.limit())));
            lore.add(line("Verbleibend", TimePerDayManager.formatTime(snapshot.remaining())));
        }
        Component name = MenuItems.title(unlimited ? "Unbegrenzte Spielzeit"
                : TimePerDayManager.formatTime(snapshot.remaining()) + " übrig", NamedTextColor.GREEN);

        inventory.setItem(CLOCK_SLOT, MenuItems.item(Material.CLOCK, name, lore, false));
        int lit = unlimited ? SEGMENTS : litSegments(snapshot.remaining(), snapshot.limit());
        for (int i = 0; i < SEGMENTS; i++) {
            boolean on = i < lit;
            ItemStack segment = MenuItems.surface(textured,
                    on ? Material.LIME_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE, name, lore);
            inventory.setItem(BAR_START + i, on && textured ? MenuItems.model(segment, MenuIcon.BAR_FULL) : segment);
        }

        ItemStack status;
        if (unlimited) {
            status = MenuItems.item(Material.NETHER_STAR, name, lore, true);
        } else {
            long percent = snapshot.limit() <= 0L ? 0L : snapshot.remaining() * 100L / snapshot.limit();
            Material dye = percent > 50L ? Material.LIME_DYE : percent > 20L ? Material.YELLOW_DYE : Material.RED_DYE;
            status = MenuItems.amount(MenuItems.item(dye,
                    MenuItems.title(percent + " % übrig", NamedTextColor.GREEN), lore, false), percent);
        }
        inventory.setItem(STATUS_SLOT, status);
    }

    private void tile(int slot, ItemStack icon) {
        inventory.setItem(slot, icon);
        ItemStack surface = MenuItems.surface(textured, Material.GREEN_STAINED_GLASS_PANE,
                icon.getItemMeta().displayName(), icon.getItemMeta().lore());
        inventory.setItem(slot + 1, surface);
        inventory.setItem(slot + 9, surface);
        inventory.setItem(slot + 10, surface);
    }

    private static Component line(String label, String value) {
        return MenuItems.text(label + ": ", NamedTextColor.GRAY).append(MenuItems.text(value, NamedTextColor.WHITE));
    }

    @Override
    protected void handleClick(int slot, ClickType click) {
        if (slot != DISPLAY_SLOT && slot != DISPLAY_SLOT + 1 && slot != DISPLAY_SLOT + 9
                && slot != DISPLAY_SLOT + 10) {
            return;
        }
        TimePerDayManager timePerDay = menus.timePerDay();
        timePerDay.toggleShowActionBar(viewer.getUniqueId());
        boolean enabled = timePerDay.isShowActionBarEnabled(viewer.getUniqueId());
        render();
        menus.sounds().toggle(viewer, enabled);
        viewer.sendMessage(Component.text(
                "Die TimePerDay-Actionbar ist jetzt " + (enabled ? "aktiviert." : "deaktiviert."),
                enabled ? NamedTextColor.GREEN : NamedTextColor.RED));
    }
}
