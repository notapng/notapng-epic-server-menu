package dev.notapng.epicservermenu.commands;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.node.NodeType;

final class RankPackImport {
    private static final int PRIORITY = 100;
    private static final List<String> GROUPS = List.of(
            "owner", "admin", "manager", "mod", "helper", "staff", "dev", "builder", "artist",
            "youtuber", "twitcher", "tiktok", "kick",
            "novice", "rookie", "noob", "amateur", "guest", "player", "member",
            "god", "titan", "legend", "champion", "overlord", "ultimate", "master", "hero",
            "elite", "zeus", "knight", "pro", "villager",
            "netherite", "emerald", "diamond", "gold", "lapis", "redstone", "iron", "copper", "coal", "stone",
            "fisher", "miner", "warrior", "wizard", "wooder", "digger", "archer", "hunter", "farmer",
            "skyempire", "skylord", "skyking", "skygod", "skyelite", "skytitan", "skyzeus", "skylegend",
            "vip", "vip_plus", "svip", "svip_plus", "uvip", "uvip_plus", "mvip", "mvip_plus", "donator");

    private enum Result { SET, UNCHANGED, PROTECTED, FAILED }

    private final AtomicBoolean running = new AtomicBoolean();
    private final Logger logger;

    RankPackImport(Logger logger) {
        this.logger = logger;
    }

    static String glyphId(String groupName) {
        return "rank_" + groupName;
    }

    CompletableFuture<Component> run(LuckPerms luckPerms, String issuer) {
        if (!running.compareAndSet(false, true)) {
            return CompletableFuture.completedFuture(
                    Component.text("Ein Rank-Pack-Import läuft bereits.", NamedTextColor.YELLOW));
        }
        var results = new EnumMap<Result, List<String>>(Result.class);
        for (Result result : Result.values()) {
            results.put(result, new ArrayList<>());
        }
        CompletableFuture<Void> batch = CompletableFuture.completedFuture(null);
        for (String group : GROUPS) {
            batch = batch.thenCompose(ignored -> importGroup(luckPerms, group)).handle((result, failure) -> {
                if (failure != null) {
                    logger.log(Level.WARNING, "/rank create: Gruppe " + group + " konnte nicht importiert werden.", failure);
                    results.get(Result.FAILED).add(group);
                } else {
                    results.get(result).add(group);
                }
                return null;
            });
        }
        return batch.thenApply(ignored -> {
            String summary = "Rank-Pack: " + results.get(Result.SET).size() + " gesetzt, "
                    + results.get(Result.UNCHANGED).size() + " unverändert, "
                    + results.get(Result.PROTECTED).size() + " geschützt, "
                    + results.get(Result.FAILED).size() + " fehlgeschlagen.";
            logger.info(() -> "/rank create durch " + issuer + ": " + summary);
            Component report = Component.text(summary,
                    results.get(Result.FAILED).isEmpty() ? NamedTextColor.GREEN : NamedTextColor.YELLOW);
            if (!results.get(Result.PROTECTED).isEmpty()) {
                report = report.append(Component.newline())
                        .append(Component.text("Bestehende Präfixe behalten: "
                                + String.join(", ", results.get(Result.PROTECTED)), NamedTextColor.YELLOW));
            }
            if (!results.get(Result.FAILED).isEmpty()) {
                report = report.append(Component.newline())
                        .append(Component.text("Fehlgeschlagene Gruppen: "
                                + String.join(", ", results.get(Result.FAILED)) + ". Details stehen im Serverlog.",
                                NamedTextColor.RED));
            }
            return report;
        }).whenComplete((message, failure) -> running.set(false));
    }

    private static CompletableFuture<Result> importGroup(LuckPerms luckPerms, String name) {
        var groups = luckPerms.getGroupManager();
        Group loaded = groups.getGroup(name);
        var groupFuture = loaded == null ? groups.createAndLoadGroup(name) : CompletableFuture.completedFuture(loaded);
        return groupFuture.thenCompose(group -> {
            var data = group.data();
            String prefix = "<glyph:" + glyphId(name) + "> ";
            var existing = data.toCollection().stream()
                    .filter(NodeType.PREFIX::matches)
                    .map(NodeType.PREFIX::cast)
                    .filter(node -> node.getPriority() == PRIORITY && !node.hasExpired() && node.getContexts().isEmpty())
                    .toList();
            if (!existing.isEmpty()) {
                boolean exact = existing.stream().allMatch(node ->
                        !node.hasExpiry() && node.getValue() && node.getMetaValue().equals(prefix));
                return CompletableFuture.completedFuture(exact ? Result.UNCHANGED : Result.PROTECTED);
            }
            var node = luckPerms.getNodeBuilderRegistry().forPrefix().prefix(prefix).priority(PRIORITY).build();
            if (!data.add(node).wasSuccessful()) {
                return CompletableFuture.failedFuture(new IllegalStateException("LuckPerms hat den Präfixknoten abgelehnt."));
            }
            return groups.saveGroup(group)
                    .whenComplete((ignored, failure) -> {
                        if (failure != null) {
                            data.remove(node);
                        }
                    })
                    .thenApply(ignored -> Result.SET);
        });
    }
}
