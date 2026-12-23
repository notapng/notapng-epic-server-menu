package dev.notapng.epicservermenu.features;

import java.util.Locale;
import org.bukkit.Material;

public enum Feature {
    CHEST_PUNCH("chest-punch", "ChestPunch", Material.CHEST,
            "Gegenstände per Linksklick in Truhen, Fässer, Spender, Werfer und Trichter legen."),
    NO_CREEPER_GRIEF("no-creeper-grief", "NoCreeperGrief", Material.CREEPER_HEAD,
            "Creeper-Explosionen zerstören keine Blöcke; Schaden ist separat einstellbar."),
    NO_ENDERMAN_GRIEF("no-enderman-grief", "NoEndermanGrief", Material.ENDERMAN_SPAWN_EGG,
            "Endermen können keine Blöcke mehr aufnehmen."),
    KEEP_INVENTORY("keep-inventory", "KeepInventory", Material.TOTEM_OF_UNDYING,
            "Spieler behalten nach dem Tod ihr Inventar und ihre Erfahrung.", true, false),
    TIME_PAUSE("time-pause", "TimePause", Material.CLOCK,
            "Pausiert die Spielzeit, solange kein Spieler im Survival-Modus online ist.", true, false),
    TIME_PER_DAY("time-per-day", "TimePerDay", Material.RECOVERY_COMPASS,
            "Begrenzt die tägliche Spielzeit und verwaltet Whitelist, Warnungen, Levels und Kits.",
            true, false),
    FIRST_JOIN_RECIPES("first-join-recipes", "Alle Rezepte beim ersten Beitritt", Material.KNOWLEDGE_BOOK,
            "Gibt neuen Spielern beim ersten Beitritt alle Rezepte.", false, false),
    TRIAL_OMEN("trial-omen", "Trial Omen", Material.OMINOUS_BOTTLE,
            "Verleiht in natürlichen Prüfkammern automatisch Trial Omen I."),
    LPC("lpc", "LPC", Material.WRITABLE_BOOK,
            "LuckPerms-Chatformatierung, Chatmoderation und LPC-Nachrichten ein- oder ausschalten."),
    NO_PHANTOMS("no-phantoms", "NoPhantoms", Material.PHANTOM_MEMBRANE,
            "Verhindert das Spawnen von Phantomen in allen Welten.", true, false),
    SLEEP_VOTE("sleep-vote", "SleepVote", Material.RED_BED,
            "Eine einstellbare Quote der Spieler derselben Welt muss schlafen.", true, false),
    NO_GHAST_GRIEF("no-ghast-grief", "NoGhastGrief", Material.GHAST_SPAWN_EGG,
            "Ghast-Feuerbälle zerstören keine Blöcke und legen kein Feuer.", true, false),
    NO_WITHER_GRIEF("no-wither-grief", "NoWitherGrief", Material.WITHER_SKELETON_SKULL,
            "Wither und Wither-Schädel zerstören keine Blöcke.", true, false);

    private final String id;
    private final String displayName;
    private final Material icon;
    private final String description;
    private final boolean commandToggleable;
    private final boolean defaultEnabled;

    Feature(String id, String displayName, Material icon, String description) {
        this(id, displayName, icon, description, true, true);
    }

    Feature(String id, String displayName, Material icon, String description,
            boolean commandToggleable, boolean defaultEnabled) {
        this.id = id;
        this.displayName = displayName;
        this.icon = icon;
        this.description = description;
        this.commandToggleable = commandToggleable;
        this.defaultEnabled = defaultEnabled;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public Material icon() {
        return icon;
    }

    public String description() {
        return description;
    }

    public boolean commandToggleable() {
        return commandToggleable;
    }

    public boolean defaultEnabled() {
        return defaultEnabled;
    }

    public static Feature byId(String id) {
        String normalized = id.toLowerCase(Locale.ROOT);
        for (Feature feature : values()) {
            if (feature.id.equals(normalized)) {
                return feature;
            }
        }
        return null;
    }
}
