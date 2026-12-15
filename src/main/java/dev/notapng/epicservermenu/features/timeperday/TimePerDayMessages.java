package dev.notapng.epicservermenu.features.timeperday;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

final class TimePerDayMessages {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final TimePerDayManager manager;

    TimePerDayMessages(TimePerDayManager manager) {
        this.manager = manager;
    }

    void sendWarning(Player player, long remainingSeconds) {
        player.sendMessage(configuredMessage(
                "warning",
                "<yellow>[!] {remaining} verbleibende Spielzeit heute!",
                Map.of("{remaining}", TimePerDayManager.formatTime(remainingSeconds))));
    }

    void kickPlayer(Player player, double gainedLevel) {
        player.kick(buildKickMessage(
                player.getUniqueId(), player.getName(), gainedLevel, manager.getTotalLevel(player.getUniqueId())));
    }

    Component buildJoinKickMessage(UUID uuid) {
        return buildKickMessage(
                uuid, resolvePlayerName(uuid), 0.0D, manager.getTotalLevel(uuid));
    }

    Component buildJoinInfoMessage(Player player, boolean kitGiven) {
        TimePerDaySnapshot snapshot = manager.getSnapshot(player);
        Map<String, String> placeholders = profilePlaceholders(
                player.getUniqueId(),
                player.getName(),
                snapshot,
                0.0D,
                snapshot.sessionPoints(),
                snapshot.totalLevel(),
                manager.getBestKitLevelFor(snapshot.totalLevel()),
                kitGiven);
        return multilineMessage(List.of(
                configuredText(
                        "join-title",
                        "<gradient:#7bed9f:#70a1ff><bold>Willkommen zurueck, {player}!</bold></gradient>"),
                configuredText(
                        "join-info",
                        "<gray>Verbleibend: <yellow>{remaining}</yellow> "
                                + "<dark_gray>| <gray>Gesamtlevel: <yellow>{total-level}</yellow> "
                                + "<dark_gray>| <gray>Bestes Kit: <yellow>{kit-level}</yellow>"),
                configuredText(
                        "join-line2",
                        "<gray>Session heute: <yellow>{session-points}</yellow> "
                                + "<dark_gray>| <gray>Kit heute erhalten: <yellow>{kit-given}</yellow>"),
                configuredText(
                        "join-tip",
                        "<gray>Tipp: Nutze <yellow>/tpd time</yellow><gray> fuer dein Profil.")
        ), placeholders);
    }

    Component buildProfileMessage(Player player) {
        TimePerDaySnapshot snapshot = manager.getSnapshot(player);
        return multilineMessage(List.of(
                "<gold>--- Dein Profil heute ---",
                "<gray>Gespielt: <white>{played}",
                "<gray>Limit: <white>{limit}",
                "<gray>Verbleibend: <white>{remaining}",
                "<gray>Session-Punkte: <white>{session-points}",
                "<gray>Gesamtlevel: <white>{total-level}",
                "<gray>Progress-Level: <white>{progress-level}",
                "<gray>Bestes Kit: <white>{kit-level}"
        ), profilePlaceholders(
                player.getUniqueId(),
                player.getName(),
                snapshot,
                0.0D,
                snapshot.sessionPoints(),
                snapshot.totalLevel(),
                manager.getBestKitLevelFor(snapshot.totalLevel()),
                false));
    }

    private Component buildKickMessage(
            UUID uuid, String playerName, double gainedLevel, double totalLevel) {
        TimePerDaySnapshot snapshot = manager.getSnapshot(uuid, false);
        Map<String, String> placeholders = profilePlaceholders(
                uuid,
                playerName,
                snapshot,
                gainedLevel,
                gainedLevel,
                totalLevel,
                manager.getBestKitLevelFor(totalLevel),
                false);
        return multilineMessage(List.of(
                configuredText(
                        "kick-title",
                        "<gradient:#ff6b6b:#ffd166><bold>Spielzeit fuer heute verbraucht</bold></gradient>"),
                configuredText(
                        "kick-line1",
                        "<gray>Profil von <yellow>{player}</yellow><gray> - gespielt: <yellow>{played}</yellow> "
                                + "<dark_gray>| <gray>Limit: <yellow>{limit}</yellow>"),
                configuredText(
                        "kick-line2",
                        "<gray>Heute verdient: <yellow>+{gained-level}</yellow> "
                                + "<dark_gray>| <gray>Session: <yellow>{session-points}</yellow>"),
                configuredText(
                        "kick-line3",
                        "<gray>Gesamtlevel: <yellow>{total-level}</yellow> "
                                + "<dark_gray>| <gray>Bestes Kit: <yellow>{kit-level}</yellow>"),
                configuredText(
                        "kick-line4",
                        "<gray>Du kannst morgen wieder spielen. Nutze dann <yellow>/tpd time</yellow>.")
        ), placeholders);
    }

    private String configuredText(String key, String fallback) {
        String value = manager.plugin.getConfig().getString(
                "time-per-day.messages." + key, fallback);
        return value == null ? fallback : value;
    }

    private Component configuredMessage(
            String key, String fallback, Map<String, String> placeholders) {
        return MINI_MESSAGE.deserialize(applyPlaceholders(
                configuredText(key, fallback), placeholders));
    }

    private Component multilineMessage(List<String> templates, Map<String, String> placeholders) {
        Component result = Component.empty();
        boolean first = true;
        for (String template : templates) {
            if (template == null || template.isBlank()) {
                continue;
            }
            if (!first) {
                result = result.appendNewline();
            }
            result = result.append(MINI_MESSAGE.deserialize(
                    applyPlaceholders(template, placeholders)));
            first = false;
        }
        return result;
    }

    private Map<String, String> profilePlaceholders(
            UUID uuid,
            String playerName,
            TimePerDaySnapshot snapshot,
            double gainedLevel,
            double sessionPoints,
            double totalLevel,
            int kitLevel,
            boolean kitGiven) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("{player}", playerName);
        placeholders.put("{played}", TimePerDayManager.formatTime(snapshot.played()));
        placeholders.put(
                "{limit}",
                snapshot.unlimited() ? "Unbegrenzt" : TimePerDayManager.formatTime(snapshot.limit()));
        placeholders.put(
                "{remaining}",
                snapshot.unlimited() ? "Unbegrenzt" : TimePerDayManager.formatTime(snapshot.remaining()));
        placeholders.put("{gained-level}", TimePerDayManager.formatLevel(gainedLevel));
        placeholders.put("{session-points}", TimePerDayManager.formatLevel(sessionPoints));
        placeholders.put("{total-level}", TimePerDayManager.formatLevel(totalLevel));
        placeholders.put("{level}", TimePerDayManager.formatLevel(totalLevel));
        placeholders.put(
                "{progress-level}",
                TimePerDayManager.formatLevel(Math.max(
                        totalLevel, snapshot.totalLevel() + snapshot.sessionPoints())));
        placeholders.put("{kit-level}", kitLevel > 0 ? String.valueOf(kitLevel) : "Keins");
        placeholders.put("{kit-given}", kitGiven ? "Ja" : "Nein");
        placeholders.put("{whitelisted}", snapshot.whitelisted() ? "Ja" : "Nein");
        placeholders.put("{bypass}", snapshot.bypassPermission() ? "Ja" : "Nein");
        placeholders.put("{status}", snapshot.unlimited() ? "Unbegrenzt" : "Begrenzt");
        placeholders.put("{uuid}", uuid.toString());
        return placeholders;
    }

    private static String applyPlaceholders(String template, Map<String, String> placeholders) {
        String result = template;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace(entry.getKey(), entry.getValue());
        }
        return result;
    }

    private static String resolvePlayerName(UUID uuid) {
        Player online = Bukkit.getPlayer(uuid);
        if (online != null) {
            return online.getName();
        }
        OfflinePlayer offline = Bukkit.getOfflinePlayer(uuid);
        String name = offline.getName();
        return name == null ? uuid.toString() : name;
    }
}
