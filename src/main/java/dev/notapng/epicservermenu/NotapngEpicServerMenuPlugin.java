package dev.notapng.epicservermenu;

import de.ayont.lpc.LPC;
import dev.notapng.epicservermenu.features.MenuService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.TabExecutor;
import org.bukkit.plugin.java.JavaPlugin;
import dev.notapng.epicservermenu.commands.BoomCommand;
import dev.notapng.epicservermenu.commands.ChestPunchCommand;
import dev.notapng.epicservermenu.commands.EnderChestCommand;
import dev.notapng.epicservermenu.commands.FeedCommand;
import dev.notapng.epicservermenu.commands.FlyCommand;
import dev.notapng.epicservermenu.commands.HealCommand;
import dev.notapng.epicservermenu.commands.JumpscareCommand;
import dev.notapng.epicservermenu.commands.KickCommand;
import dev.notapng.epicservermenu.commands.LobbyCommand;
import dev.notapng.epicservermenu.commands.MenuCommand;
import dev.notapng.epicservermenu.commands.RankCommand;
import dev.notapng.epicservermenu.commands.SigmaCommand;
import dev.notapng.epicservermenu.commands.ServerControlCommand;
import dev.notapng.epicservermenu.commands.TimePerDayAdminCommand;
import dev.notapng.epicservermenu.commands.TimePerDayCommand;
import dev.notapng.epicservermenu.commands.TimePerDayDebugCommand;
import dev.notapng.epicservermenu.features.FeatureManager;
import dev.notapng.epicservermenu.features.MenuListener;
import dev.notapng.epicservermenu.features.TpsDisplayManager;
import dev.notapng.epicservermenu.features.TrialOmenManager;
import dev.notapng.epicservermenu.features.timeperday.TimePerDayListener;
import dev.notapng.epicservermenu.features.timeperday.TimePerDayManager;
import dev.notapng.epicservermenu.listeners.BlockBreakListener;
import dev.notapng.epicservermenu.listeners.BoomDamageListener;
import dev.notapng.epicservermenu.listeners.ChestPunchListener;
import dev.notapng.epicservermenu.listeners.CreeperExplosionListener;
import dev.notapng.epicservermenu.listeners.EndermanGriefListener;
import dev.notapng.epicservermenu.listeners.MobProtectionListener;
import dev.notapng.epicservermenu.listeners.PlayerJoinListener;
import dev.notapng.epicservermenu.listeners.WorldGameRuleListener;

public class NotapngEpicServerMenuPlugin extends JavaPlugin {

    private static final String LEGACY_DATA_FOLDER = "AllInOnePlugin";
    private static final Component RANK_UNAVAILABLE = Component.text(
            "LuckPerms ist nicht aktiv oder seine API ist nicht verfügbar.", NamedTextColor.RED);
    private static final Component LPC_UNAVAILABLE =
            Component.text("LPC ist nicht aktiv. Pruefe LuckPerms, lpc.yml und das Serverlog.");

    private volatile String availableUpdateVersion;
    private FeatureManager features;
    private TpsDisplayManager tpsDisplayManager;
    private TimePerDayManager timePerDayManager;

    @Override
    public void onEnable() {
        // Plugin aktivieren
        getLogger().info("notapng-epic-server-menu wurde erfolgreich aktiviert!");

        migrateLegacyDataFolder(getDataFolder().toPath(), getLogger());

        // Konfiguration laden/generieren
        saveDefaultConfig();

        registerCommand("heal", new HealCommand(this));
        registerCommand("feed", new FeedCommand(this));
        registerCommand("fly", new FlyCommand(this));
        registerCommand("kick", new KickCommand(this));
        BoomDamageListener boomDamageListener = new BoomDamageListener();
        registerCommand("boom", new BoomCommand(this, boomDamageListener));
        registerCommand("jumpscare", new JumpscareCommand(this, boomDamageListener));
        registerRankCommand();
        registerCommand("ec", new EnderChestCommand(this));
        getServer().getMessenger().registerOutgoingPluginChannel(this, LobbyCommand.CHANNEL);
        registerCommand("lobby", new LobbyCommand(this));
        ServerControlCommand serverControl = new ServerControlCommand(this);
        registerCommand("stop", serverControl);
        registerCommand("restart", serverControl);
        Bukkit.getPluginManager().registerEvents(serverControl, this);

        // Umschaltbare Funktionen
        features = new FeatureManager(this);
        timePerDayManager = new TimePerDayManager(this, features);
        timePerDayManager.load();
        ChestPunchListener chestPunchListener = new ChestPunchListener(this, features);
        tpsDisplayManager = new TpsDisplayManager(this);
        MenuService menus = new MenuService(this, features, chestPunchListener, tpsDisplayManager,
                timePerDayManager);
        registerCommand("sigma", new SigmaCommand(this, menus));
        registerCommand("menu", new MenuCommand(menus));
        registerCommand("chestpunch", new ChestPunchCommand(this, features, chestPunchListener));
        registerCommand("tpd", new TimePerDayCommand(timePerDayManager));
        registerCommand("tpdadmin", new TimePerDayAdminCommand(this, timePerDayManager));
        registerCommand("tpddebug", new TimePerDayDebugCommand(this, timePerDayManager));

        // Event-Listener registrieren
        Bukkit.getPluginManager().registerEvents(new PlayerJoinListener(this, features), this);
        Bukkit.getPluginManager().registerEvents(new BlockBreakListener(), this);
        registerLpc();
        Bukkit.getPluginManager().registerEvents(new MenuListener(), this);
        Bukkit.getPluginManager().registerEvents(tpsDisplayManager, this);
        Bukkit.getPluginManager().registerEvents(chestPunchListener, this);
        Bukkit.getPluginManager().registerEvents(new CreeperExplosionListener(features), this);
        Bukkit.getPluginManager().registerEvents(new EndermanGriefListener(features), this);
        Bukkit.getPluginManager().registerEvents(new MobProtectionListener(features), this);
        Bukkit.getPluginManager().registerEvents(new WorldGameRuleListener(features), this);
        Bukkit.getPluginManager().registerEvents(new TimePerDayListener(timePerDayManager), this);
        TrialOmenManager trialOmen = new TrialOmenManager(this, features);
        Bukkit.getPluginManager().registerEvents(trialOmen, this);
        features.applyConfiguredGameRules();
        tpsDisplayManager.restoreOnlinePlayers();
        trialOmen.restoreOnlinePlayers();
        timePerDayManager.start();

        boolean updateCheckEnabled;
        String availableMessage;
        String downloadMessage;
        synchronized (getConfig()) {
            updateCheckEnabled = getConfig().getBoolean("update-check.enabled", true);
            availableMessage = getConfig().getString("update-check.available-message",
                    UpdateChecker.DEFAULT_AVAILABLE_MESSAGE);
            downloadMessage = getConfig().getString("update-check.download-message",
                    UpdateChecker.DEFAULT_DOWNLOAD_MESSAGE);
        }
        if (updateCheckEnabled) {
            UpdateChecker updateChecker = new UpdateChecker(
                    getPluginMeta().getVersion(),
                    getLogger(),
                    availableMessage,
                    downloadMessage,
                    this::setAvailableUpdateVersion);
            getServer().getAsyncScheduler().runNow(this, task -> updateChecker.run());
        }
    }

    public String getAvailableUpdateVersion() {
        return availableUpdateVersion;
    }

    public TimePerDayManager getTimePerDayManager() {
        return timePerDayManager;
    }

    void setAvailableUpdateVersion(String version) {
        availableUpdateVersion = version;
    }

    private void registerRankCommand() {
        if (!getServer().getPluginManager().isPluginEnabled("LuckPerms")) {
            registerUnavailableCommand("rank", RANK_UNAVAILABLE);
            return;
        }
        try {
            registerCommand("rank", new RankCommand(this));
        } catch (LinkageError failure) {
            getLogger().log(Level.WARNING, "LuckPerms-API konnte nicht geladen werden; /rank bleibt deaktiviert.",
                    failure);
            registerUnavailableCommand("rank", RANK_UNAVAILABLE);
        }
    }

    private void registerLpc() {
        Path configFile = getDataFolder().toPath().resolve("lpc.yml");
        if (!Files.exists(configFile)) {
            saveResource("lpc.yml", false);
        }
        if (!getServer().getPluginManager().isPluginEnabled("LuckPerms")) {
            getLogger().info("Integriertes LPC bleibt aus: LuckPerms ist nicht installiert oder nicht aktiv.");
            registerUnavailableCommand("lpc", LPC_UNAVAILABLE);
            return;
        }
        try {
            LPC.register(this);
        } catch (LinkageError failure) {
            getLogger().log(Level.WARNING,
                    "LuckPerms-API konnte nicht geladen werden; integriertes LPC bleibt deaktiviert.", failure);
            registerUnavailableCommand("lpc", LPC_UNAVAILABLE);
        }
    }

    private void registerUnavailableCommand(String name, Component message) {
        registerCommand(name, new TabExecutor() {
            @Override
            public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
                sender.sendMessage(message);
                return true;
            }

            @Override
            public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
                return List.of();
            }
        });
    }

    static void migrateLegacyDataFolder(Path dataFolder, Logger logger) {
        Path legacyDataFolder = dataFolder.resolveSibling(LEGACY_DATA_FOLDER);
        if (!Files.exists(legacyDataFolder)) {
            return;
        }
        if (!Files.isDirectory(legacyDataFolder)) {
            throw new IllegalStateException("Legacy plugin data path is not a directory: " + legacyDataFolder);
        }

        try {
            if (Files.exists(dataFolder)) {
                try (var entries = Files.list(dataFolder)) {
                    if (entries.findAny().isPresent()) {
                        logger.warning("Legacy plugin data was not migrated because the new data directory is not empty: "
                                + dataFolder);
                        return;
                    }
                }
                Files.delete(dataFolder);
            }
            Files.move(legacyDataFolder, dataFolder);
            logger.info("Migrated plugin data from " + legacyDataFolder + " to " + dataFolder);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not migrate plugin data from " + legacyDataFolder + " to " + dataFolder, exception);
        }
    }

    private void registerCommand(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            throw new IllegalStateException("Command '" + name + "' is not defined in plugin.yml");
        }
        command.setExecutor(executor);
        if (executor instanceof TabCompleter tabCompleter) {
            command.setTabCompleter(tabCompleter);
        }
    }

    @Override
    public void onDisable() {
        if (tpsDisplayManager != null) {
            tpsDisplayManager.shutdown();
        }
        if (timePerDayManager != null) {
            timePerDayManager.shutdown();
        }
        // Plugin deaktivieren
        getLogger().info("notapng-epic-server-menu wird deaktiviert...");
    }
}