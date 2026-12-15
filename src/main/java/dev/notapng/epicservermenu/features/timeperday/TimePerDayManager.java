package dev.notapng.epicservermenu.features.timeperday;

import dev.notapng.epicservermenu.features.Feature;
import dev.notapng.epicservermenu.features.FeatureManager;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.io.File;
import java.text.DecimalFormat;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public final class TimePerDayManager {

    public static final String USE_PERMISSION = "timeperday.use";
    public static final String ADMIN_PERMISSION = "timeperday.admin";
    public static final String BYPASS_PERMISSION = "timeperday.bypass";
    public static final String DEBUG_PERMISSION = "timeperday.debug";

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final long DEFAULT_AUTO_SAVE_INTERVAL_SECONDS = 600L;

    final JavaPlugin plugin;
    final FeatureManager features;
    final ConcurrentMap<UUID, Long> playedToday = new ConcurrentHashMap<>();
    final ConcurrentMap<UUID, Long> playerLimits = new ConcurrentHashMap<>();
    final ConcurrentMap<UUID, Boolean> whitelist = new ConcurrentHashMap<>();
    final ConcurrentMap<UUID, Double> sessionPoints = new ConcurrentHashMap<>();
    final ConcurrentMap<UUID, Double> totalLevel = new ConcurrentHashMap<>();
    final ConcurrentMap<UUID, String> lastKitClaimDate = new ConcurrentHashMap<>();
    final ConcurrentMap<UUID, Boolean> showActionBar = new ConcurrentHashMap<>();
    final Set<UUID> pendingDayOverReset = ConcurrentHashMap.newKeySet();
    final Set<UUID> timedOutPlayers = ConcurrentHashMap.newKeySet();
    final File dataFile;

    volatile long defaultLimitSeconds;
    volatile String currentDate;
    volatile ZoneId resetZoneId;
    volatile NavigableMap<Integer, Map<Material, Integer>> spawnKits = new TreeMap<>();
    volatile boolean dirty;
    volatile Set<Long> warningThresholds = Set.of();
    org.bukkit.configuration.file.YamlConfiguration dataConfig;

    private final TimePerDayPersistence persistence;
    private final TimePerDayProgression progression;
    private final TimePerDayMessages messages;
    private ScheduledTask tickTask;
    private long tickCount;

    public TimePerDayManager(JavaPlugin plugin, FeatureManager features) {
        this.plugin = plugin;
        this.features = features;
        this.dataFile = new File(plugin.getDataFolder(), TimePerDayPersistence.DATA_FILE_NAME);
        this.persistence = new TimePerDayPersistence(this);
        this.progression = new TimePerDayProgression(this);
        this.messages = new TimePerDayMessages(this);
        reloadConfigurationValues();
        this.currentDate = today();
    }

    public void load() {
        reloadConfigurationValues();
        persistence.load();
        progression.reloadSpawnKits();
    }

    public void start() {
        if (tickTask != null) {
            return;
        }
        tickTask = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(
                plugin, task -> tickOnlinePlayers(), 1L, 20L);
    }

    public void shutdown() {
        tickTask = null;
        forceSave();
    }

    public void reload() {
        forceSave();
        reloadConfigurationValues();
        persistence.load();
        progression.reloadSpawnKits();
        plugin.getLogger().info("TimePerDay-Konfiguration und Spielerdaten neu geladen.");
    }

    public boolean isEnabled() {
        return features.isEnabled(Feature.TIME_PER_DAY);
    }

    public void tickOnlinePlayers() {
        String today = today();
        if (!today.equals(currentDate)) {
            triggerDayOver(today, isEnabled());
        }
        if (isEnabled()) {
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                if (player == null) {
                    continue;
                }
                ScheduledTask task = player.getScheduler().run(
                        plugin, scheduledTask -> tickPlayer(player), null);
                if (task == null && player.isOnline()) {
                    plugin.getLogger().warning(
                            "TimePerDay-Tick fuer " + player.getName()
                                    + " konnte nicht eingeplant werden.");
                }
            }
        }

        tickCount++;
        if (tickCount % readAutoSaveIntervalSeconds() == 0) {
            flushIfDirty();
        }
    }

    public void handlePlayerJoin(Player player) {
        if (!isEnabled()) {
            return;
        }
        timedOutPlayers.remove(player.getUniqueId());
        if (isExempt(player)) {
            return;
        }

        UUID uuid = player.getUniqueId();
        boolean pendingReset = pendingDayOverReset.contains(uuid);
        long remaining = getSnapshot(player).remaining();
        if (pendingReset) {
            schedulePlayerAction(player, () -> {
                if (!isEnabled() || !consumePendingDayOverReset(uuid)) {
                    return;
                }
                resetOnlinePlayerState(player);
                showJoinInfo(player, progression.grantDailyKit(player));
            });
        } else if (remaining <= 0) {
            schedulePlayerAction(player, () -> timeOutAfterJoin(player));
        } else {
            schedulePlayerAction(player, () -> {
                boolean kitGiven = progression.grantDailyKit(player);
                showJoinInfo(player, kitGiven);
            });
        }
    }

    public TimePerDaySnapshot getSnapshot(Player player) {
        return createSnapshot(
                player.getUniqueId(),
                progression.calculateInventorySessionPoints(player),
                player.hasPermission(BYPASS_PERMISSION));
    }

    public TimePerDaySnapshot getSnapshot(UUID uuid, boolean bypassPermission) {
        return createSnapshot(uuid, sessionPoints.getOrDefault(uuid, 0.0D), bypassPermission);
    }

    public long getLimit(UUID uuid) {
        return playerLimits.getOrDefault(uuid, defaultLimitSeconds);
    }

    public void setLimit(UUID uuid, long seconds) {
        if (seconds < 1L) {
            throw new IllegalArgumentException("TimePerDay-Limit muss positiv sein.");
        }
        playerLimits.put(uuid, seconds);
        markDirty();
    }

    public long getPlayedToday(UUID uuid) {
        return playedToday.getOrDefault(uuid, 0L);
    }

    public void setPlayedToday(UUID uuid, long seconds) {
        if (seconds < 0L) {
            throw new IllegalArgumentException("Gespielte Zeit darf nicht negativ sein.");
        }
        playedToday.put(uuid, seconds);
        markDirty();
    }

    public boolean isWhitelisted(UUID uuid) {
        return whitelist.getOrDefault(uuid, false);
    }

    public void setWhitelisted(UUID uuid, boolean exempt) {
        whitelist.put(uuid, exempt);
        markDirty();
    }

    public boolean isShowActionBarEnabled(UUID uuid) {
        return showActionBar.getOrDefault(uuid, false);
    }

    public void toggleShowActionBar(UUID uuid) {
        boolean enabled = !isShowActionBarEnabled(uuid);
        showActionBar.put(uuid, enabled);
        markDirty();
    }

    public double getSessionPoints(Player player) {
        return progression.calculateInventorySessionPoints(player);
    }

    public double getSessionPoints(UUID uuid) {
        return sessionPoints.getOrDefault(uuid, 0.0D);
    }

    public double getTotalLevel(UUID uuid) {
        return totalLevel.getOrDefault(uuid, 0.0D);
    }

    public void setTotalLevel(UUID uuid, double level) {
        if (!Double.isFinite(level) || level < 0.0D) {
            throw new IllegalArgumentException(
                    "TimePerDay-Level muss eine finite, nicht-negative Zahl sein.");
        }
        totalLevel.put(uuid, level);
        markDirty();
    }

    public void addTotalLevel(UUID uuid, double amount) {
        if (!Double.isFinite(amount) || amount <= 0.0D) {
            throw new IllegalArgumentException("TimePerDay-Level-Erhoehung muss positiv sein.");
        }
        totalLevel.merge(uuid, amount, Double::sum);
        markDirty();
    }

    public double getProgressLevel(Player player) {
        return getTotalLevel(player.getUniqueId()) + getSessionPoints(player);
    }

    public double getProgressLevel(OfflinePlayer player) {
        Player online = player.getPlayer();
        if (online != null) {
            return getProgressLevel(online);
        }
        return getTotalLevel(player.getUniqueId()) + getSessionPoints(player.getUniqueId());
    }

    public int getBestKitLevelFor(double level) {
        return progression.getBestKitLevelFor(level);
    }

    public boolean grantDailyKit(Player player) {
        return progression.grantDailyKit(player);
    }

    public long getDefaultLimitSeconds() {
        return defaultLimitSeconds;
    }

    public void setDefaultLimitSeconds(long seconds) {
        if (seconds < 60L) {
            throw new IllegalArgumentException("Das Standardlimit muss mindestens eine Minute sein.");
        }
        defaultLimitSeconds = seconds;
        plugin.getConfig().set("time-per-day.default-limit-minutes", seconds / 60L);
        plugin.saveConfig();
    }

    public void resetPlayerTime(UUID uuid) {
        playedToday.remove(uuid);
        sessionPoints.remove(uuid);
        pendingDayOverReset.remove(uuid);
        timedOutPlayers.remove(uuid);
        markDirty();
    }

    public synchronized void resetEverything() {
        playedToday.clear();
        playerLimits.clear();
        whitelist.clear();
        sessionPoints.clear();
        totalLevel.clear();
        lastKitClaimDate.clear();
        pendingDayOverReset.clear();
        timedOutPlayers.clear();
        currentDate = today();
        forceSave();

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player == null) {
                continue;
            }
            schedulePlayerAction(player, () -> wipeOnlinePlayerState(player));
        }
    }

    public Component buildProfileMessage(Player player) {
        return messages.buildProfileMessage(player);
    }

    public void forceDayOverForDebug() {
        triggerDayOver(today(), isEnabled());
    }

    public boolean forceTimeoutForDebug(Player player) {
        if (!isEnabled() || isExempt(player)) {
            return false;
        }
        playedToday.put(player.getUniqueId(), getLimit(player.getUniqueId()));
        tickPlayer(player);
        return true;
    }

    public void sendWarningForDebug(Player player, long remainingSeconds) {
        messages.sendWarning(player, Math.max(0L, remainingSeconds));
    }

    public boolean isExempt(Player player) {
        return isWhitelisted(player.getUniqueId())
                || player.hasPermission(BYPASS_PERMISSION);
    }

    public synchronized void forceSave() {
        if (persistence.save()) {
            dirty = false;
        }
    }

    public synchronized void flushIfDirty() {
        if (!dirty) {
            return;
        }
        forceSave();
    }

    public static String formatTime(long totalSeconds) {
        long safeSeconds = Math.max(0L, totalSeconds);
        long hours = safeSeconds / 3600L;
        long minutes = safeSeconds % 3600L / 60L;
        long seconds = safeSeconds % 60L;
        if (hours > 0) {
            return hours + "h " + minutes + "m " + seconds + "s";
        }
        if (minutes > 0) {
            return minutes + "m " + seconds + "s";
        }
        return seconds + "s";
    }

    public static String formatLevel(double level) {
        return new DecimalFormat("0.###").format(Math.max(0.0D, level));
    }

    void markDirty() {
        dirty = true;
    }

    void handleDataFromPreviousDay() {
        Set<UUID> tracked = trackedPlayers();
        playedToday.clear();
        sessionPoints.clear();
        lastKitClaimDate.clear();
        pendingDayOverReset.clear();
        if (isEnabled()) {
            for (UUID uuid : tracked) {
                if (!isWhitelisted(uuid)) {
                    pendingDayOverReset.add(uuid);
                }
            }
        }
        markDirty();
    }

    private void tickPlayer(Player player) {
        if (!player.isOnline() || !isEnabled() || isExempt(player)) {
            return;
        }
        UUID uuid = player.getUniqueId();
        if (timedOutPlayers.contains(uuid)) {
            return;
        }
        if (consumePendingDayOverReset(uuid)) {
            resetOnlinePlayerState(player);
            showJoinInfo(player, progression.grantDailyKit(player));
            return;
        }

        long played = playedToday.merge(uuid, 1L, Long::sum);
        long remaining = getLimit(uuid) - played;
        markDirty();

        if (isShowActionBarEnabled(uuid)) {
            player.sendActionBar(Component.text("Verbleibend: ", NamedTextColor.GRAY)
                    .append(Component.text(
                            formatTime(remaining),
                            remaining <= 10L ? NamedTextColor.RED : NamedTextColor.GREEN)));
        }
        if (warningThresholds.contains(remaining)) {
            messages.sendWarning(player, remaining);
        }
        if (remaining <= 0L) {
            timedOutPlayers.add(uuid);
            double gained = progression.finalizeSessionProgress(player);
            messages.kickPlayer(player, gained);
        }
    }

    private void timeOutAfterJoin(Player player) {
        if (!player.isOnline() || !isEnabled() || isExempt(player)) {
            return;
        }
        if (timedOutPlayers.add(player.getUniqueId())) {
            player.kick(messages.buildJoinKickMessage(player.getUniqueId()));
        }
    }

    private void showJoinInfo(Player player, boolean kitGiven) {
        if (plugin.getConfig().getBoolean("time-per-day.show-on-join", true)) {
            player.sendMessage(messages.buildJoinInfoMessage(player, kitGiven));
        }
    }

    private void triggerDayOver(String newDate, boolean resetPlayerState) {
        Set<UUID> tracked = trackedPlayers();
        Set<UUID> onlinePlayers = new HashSet<>();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player == null) {
                continue;
            }
            onlinePlayers.add(player.getUniqueId());
        }

        currentDate = newDate;
        playedToday.clear();
        sessionPoints.clear();
        lastKitClaimDate.clear();
        pendingDayOverReset.clear();
        timedOutPlayers.clear();

        if (resetPlayerState) {
            for (UUID uuid : tracked) {
                if (!onlinePlayers.contains(uuid) && !isWhitelisted(uuid)) {
                    pendingDayOverReset.add(uuid);
                }
            }
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                if (player == null) {
                    continue;
                }
                if (!isExempt(player)) {
                    schedulePlayerAction(player, () -> {
                        resetOnlinePlayerState(player);
                        progression.grantDailyKit(player);
                    });
                }
            }
            plugin.getLogger().info("TimePerDay: Taeglicher Reset ausgefuehrt (" + newDate + ").");
        }
        forceSave();
    }

    private void resetOnlinePlayerState(Player player) {
        if (!player.isOnline()) {
            return;
        }
        progression.finalizeSessionProgress(player);
        if (plugin.getConfig().getBoolean("time-per-day.reset-player-on-day", true)) {
            wipeOnlinePlayerState(player);
        }
    }

    private void wipeOnlinePlayerState(Player player) {
        player.getInventory().clear();
        ItemStack empty = new ItemStack(Material.AIR);
        player.getInventory().setArmorContents(
                new ItemStack[]{empty, empty, empty, empty});
        player.getInventory().setItemInOffHand(empty);
        player.getEnderChest().clear();
        player.setLevel(0);
        player.setExp(0.0F);
        player.setTotalExperience(0);
        Attribute attribute = Attribute.MAX_HEALTH;
        var maxHealth = player.getAttribute(attribute);
        if (maxHealth != null) {
            player.setHealth(maxHealth.getValue());
        }
        player.setFoodLevel(20);
        player.setSaturation(20.0F);
        player.setFireTicks(0);
        player.setFallDistance(0.0F);
        player.setGameMode(GameMode.SURVIVAL);
        player.teleport(player.getWorld().getSpawnLocation());
    }

    private boolean consumePendingDayOverReset(UUID uuid) {
        boolean consumed = pendingDayOverReset.remove(uuid);
        if (consumed) {
            markDirty();
        }
        return consumed;
    }

    private void schedulePlayerAction(Player player, Runnable action) {
        ScheduledTask task = player.getScheduler().runDelayed(plugin, scheduledTask -> action.run(),
                () -> plugin.getLogger().warning(
                        "TimePerDay-Aktion fuer " + player.getName()
                                + " konnte nicht ausgefuehrt werden."),
                1L);
        if (task == null && player.isOnline()) {
            plugin.getLogger().warning(
                    "TimePerDay-Aktion fuer " + player.getName()
                            + " konnte nicht eingeplant werden.");
        }
    }

    private TimePerDaySnapshot createSnapshot(
            UUID uuid, double sessionPointsValue, boolean bypassPermission) {
        long played = getPlayedToday(uuid);
        long limit = getLimit(uuid);
        boolean whitelisted = isWhitelisted(uuid);
        boolean unlimited = whitelisted || bypassPermission;
        return new TimePerDaySnapshot(
                played,
                limit,
                unlimited ? limit : Math.max(0L, limit - played),
                sessionPointsValue,
                getTotalLevel(uuid),
                whitelisted,
                bypassPermission,
                unlimited);
    }

    private Set<UUID> trackedPlayers() {
        Set<UUID> tracked = new HashSet<>();
        tracked.addAll(playedToday.keySet());
        tracked.addAll(playerLimits.keySet());
        tracked.addAll(whitelist.keySet());
        tracked.addAll(sessionPoints.keySet());
        tracked.addAll(totalLevel.keySet());
        tracked.addAll(lastKitClaimDate.keySet());
        tracked.addAll(showActionBar.keySet());
        return tracked;
    }

    private void reloadConfigurationValues() {
        long configuredLimit = plugin.getConfig().getLong(
                "time-per-day.default-limit-minutes", 60L);
        defaultLimitSeconds = Math.max(1L, configuredLimit) * 60L;
        resetZoneId = readResetZoneId();
        warningThresholds = readWarningThresholds();
    }

    private Set<Long> readWarningThresholds() {
        Set<Long> values = new HashSet<>();
        for (Long value : plugin.getConfig().getLongList("time-per-day.warnings")) {
            if (value != null && value >= 0L) {
                values.add(value);
            }
        }
        return Set.copyOf(values);
    }

    private long readAutoSaveIntervalSeconds() {
        return Math.max(
                20L,
                plugin.getConfig().getLong(
                        "time-per-day.auto-save-interval-seconds",
                        DEFAULT_AUTO_SAVE_INTERVAL_SECONDS));
    }

    private String today() {
        return LocalDate.now(resetZoneId).format(DATE_FORMAT);
    }

    private ZoneId readResetZoneId() {
        String configured = plugin.getConfig().getString("time-per-day.reset-timezone", "");
        if (configured == null || configured.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(configured.trim());
        } catch (DateTimeException exception) {
            ZoneId fallback = ZoneId.systemDefault();
            plugin.getLogger().warning(
                    "Ungueltige TimePerDay-reset-timezone: " + configured
                            + " (Fallback: " + fallback + ").");
            return fallback;
        }
    }
}
