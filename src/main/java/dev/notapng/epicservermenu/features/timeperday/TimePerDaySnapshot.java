package dev.notapng.epicservermenu.features.timeperday;

public record TimePerDaySnapshot(
        long played,
        long limit,
        long remaining,
        double sessionPoints,
        double totalLevel,
        boolean whitelisted,
        boolean bypassPermission,
        boolean unlimited) {
}
