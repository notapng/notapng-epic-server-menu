package dev.notapng.epicservermenu.features;

import io.papermc.paper.ServerBuildInfo;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class TpsDisplayManager implements Listener {

    private final JavaPlugin plugin;
    private final NamespacedKey enabledKey;
    private final NamespacedKey modeKey;
    private final ConcurrentMap<UUID, Player> activePlayers = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, BossBar> bossBars = new ConcurrentHashMap<>();
    private final Object updateTaskLock = new Object();
    private final boolean folia;
    private ScheduledTask updateTask;
    private volatile double latestTps = 20.0;
    private volatile double latestMspt;
    private boolean shuttingDown;

    public TpsDisplayManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.enabledKey = new NamespacedKey(plugin, "tabtps-enabled");
        this.modeKey = new NamespacedKey(plugin, "tabtps-mode");
        this.folia = ServerBuildInfo.buildInfo().isBrandCompatible(Key.key("papermc", "folia"));
    }

    public boolean isEnabledFor(Player player) {
        return player.getPersistentDataContainer().getOrDefault(
                enabledKey, PersistentDataType.BOOLEAN, false);
    }

    public TpsDisplayMode modeFor(Player player) {
        String mode = player.getPersistentDataContainer().get(modeKey, PersistentDataType.STRING);
        if (mode == null) {
            return TpsDisplayMode.TAB;
        }
        return switch (mode) {
            case "ACTION_BAR" -> TpsDisplayMode.ACTION_BAR;
            case "BOSS_BAR" -> TpsDisplayMode.BOSS_BAR;
            default -> TpsDisplayMode.TAB;
        };
    }

    public boolean toggleFor(Player player) {
        boolean enabled = !isEnabledFor(player);
        player.getPersistentDataContainer().set(enabledKey, PersistentDataType.BOOLEAN, enabled);
        if (enabled) {
            startDisplay(player);
        } else {
            stopDisplay(player);
        }
        return enabled;
    }

    public TpsDisplayMode cycleModeFor(Player player) {
        TpsDisplayMode currentMode = modeFor(player);
        boolean enabled = isEnabledFor(player);
        if (enabled) {
            clearDisplay(player, currentMode);
        }

        TpsDisplayMode nextMode = currentMode.next();
        player.getPersistentDataContainer().set(modeKey, PersistentDataType.STRING, nextMode.name());
        if (enabled) {
            startDisplay(player);
        }
        return nextMode;
    }

    public void restoreOnlinePlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player == null) {
                continue;
            }
            player.getScheduler().run(plugin, task -> {
                if (isEnabledFor(player)) {
                    startDisplay(player);
                }
            }, () -> { });
        }
    }

    public void shutdown() {
        synchronized (updateTaskLock) {
            shuttingDown = true;
            if (!folia) {
                for (Map.Entry<UUID, Player> entry : activePlayers.entrySet()) {
                    clearDisplay(entry.getValue(), modeFor(entry.getValue()));
                }
            }
            activePlayers.clear();
            if (updateTask != null) {
                updateTask.cancel();
                updateTask = null;
            }
        }
        bossBars.clear();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (isEnabledFor(player)) {
            startDisplay(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (activePlayers.containsKey(player.getUniqueId())) {
            stopDisplay(player);
        }
    }

    private void startDisplay(Player player) {
        UUID playerId = player.getUniqueId();
        synchronized (updateTaskLock) {
            if (shuttingDown) {
                return;
            }
            activePlayers.put(playerId, player);
            if (updateTask == null) {
                updateTask = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(
                        plugin, task -> updateActivePlayers(), 1L, 20L);
            }
        }
        updateDisplay(player, latestTps, latestMspt);
    }

    private void stopDisplay(Player player) {
        UUID playerId = player.getUniqueId();
        synchronized (updateTaskLock) {
            activePlayers.remove(playerId, player);
            stopUpdateTaskIfIdle();
        }
        clearDisplay(player, modeFor(player));
    }

    private void updateActivePlayers() {
        double tps = currentTps();
        double mspt = currentMspt();
        latestTps = tps;
        latestMspt = mspt;
        for (Map.Entry<UUID, Player> entry : new ArrayList<>(activePlayers.entrySet())) {
            scheduleDisplayUpdate(entry.getKey(), entry.getValue(), tps, mspt);
        }
    }

    private void scheduleDisplayUpdate(UUID playerId, Player player, double tps, double mspt) {
        ScheduledTask scheduledTask = player.getScheduler().run(plugin, task -> {
            if (activePlayers.get(playerId) == player) {
                updateDisplay(player, tps, mspt);
            }
        }, () -> removeRetiredPlayer(playerId, player));
        if (scheduledTask == null) {
            removeRetiredPlayer(playerId, player);
        }
    }

    private void removeRetiredPlayer(UUID playerId, Player player) {
        synchronized (updateTaskLock) {
            if (activePlayers.remove(playerId, player)) {
                bossBars.remove(playerId);
                stopUpdateTaskIfIdle();
            }
        }
    }

    private void stopUpdateTaskIfIdle() {
        if (activePlayers.isEmpty() && updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
    }

    private void updateDisplay(Player player, double tps, double mspt) {
        TpsDisplayMode mode = modeFor(player);
        boolean includePing = mode != TpsDisplayMode.TAB;
        Component display = createDisplay(player, tps, mspt, includePing);
        switch (mode) {
            case TAB -> player.sendPlayerListHeaderAndFooter(Component.empty(), display);
            case ACTION_BAR -> player.sendActionBar(display);
            case BOSS_BAR -> updateBossBar(player, display, mspt);
        }
    }

    private void updateBossBar(Player player, Component display, double mspt) {
        UUID playerId = player.getUniqueId();
        float progress = (float) clamp(mspt / 50.0, 0.0, 1.0);
        BossBar.Color color = mspt <= 25.0
                ? BossBar.Color.GREEN
                : mspt <= 40.0 ? BossBar.Color.YELLOW : BossBar.Color.RED;
        BossBar bossBar = bossBars.get(playerId);
        if (bossBar == null) {
            bossBar = BossBar.bossBar(display, progress, color, BossBar.Overlay.PROGRESS);
            bossBars.put(playerId, bossBar);
            player.showBossBar(bossBar);
        } else {
            bossBar.name(display);
            bossBar.progress(progress);
            bossBar.color(color);
        }
    }

    private void clearDisplay(Player player, TpsDisplayMode mode) {
        switch (mode) {
            case TAB -> player.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
            case ACTION_BAR -> player.sendActionBar(Component.empty());
            case BOSS_BAR -> {
                BossBar bossBar = bossBars.remove(player.getUniqueId());
                if (bossBar != null) {
                    player.hideBossBar(bossBar);
                }
            }
        }
    }

    /** Current TPS for menus; falls back to the last measured value where the server cannot report it. */
    public double tps() {
        try {
            return currentTps();
        } catch (RuntimeException unsupported) {
            return latestTps;
        }
    }

    private double currentTps() {
        double[] recentTps = plugin.getServer().getTPS();
        return recentTps.length == 0 ? 0.0 : clamp(recentTps[0], 0.0, 20.0);
    }

    private double currentMspt() {
        double mspt = plugin.getServer().getAverageTickTime();
        return Double.isFinite(mspt) ? Math.max(0.0, mspt) : 0.0;
    }

    private static Component createDisplay(Player player, double tps, double mspt, boolean includePing) {
        Component display = Component.text("TPS: ", NamedTextColor.GRAY)
                .append(Component.text(format(tps), tpsColor(tps)))
                .append(Component.text(" | MSPT: ", NamedTextColor.GRAY))
                .append(Component.text(format(mspt), msptColor(mspt)))
                .append(Component.text(" ms", NamedTextColor.GRAY));
        if (includePing) {
            display = display.append(Component.text(" | Ping: ", NamedTextColor.GRAY))
                    .append(Component.text(Math.max(0, player.getPing()) + " ms", NamedTextColor.AQUA));
        }
        return display;
    }

    private static NamedTextColor tpsColor(double tps) {
        if (tps >= 18.5) {
            return NamedTextColor.GREEN;
        }
        return tps > 15.0 ? NamedTextColor.YELLOW : NamedTextColor.RED;
    }

    private static NamedTextColor msptColor(double mspt) {
        if (mspt <= 25.0) {
            return NamedTextColor.GREEN;
        }
        return mspt <= 40.0 ? NamedTextColor.YELLOW : NamedTextColor.RED;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Double.isFinite(value) ? Math.max(minimum, Math.min(maximum, value)) : minimum;
    }
}
