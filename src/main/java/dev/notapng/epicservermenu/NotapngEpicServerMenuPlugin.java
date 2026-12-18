package dev.notapng.epicservermenu;

import de.ayont.lpc.LPC;
import dev.notapng.epicservermenu.features.MenuService;
import dev.notapng.epicservermenu.features.PlayerMenu;
import dev.notapng.epicservermenu.features.SigmaMenu;
import dev.notapng.epicservermenu.gui.NexoMenuAssets;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import dev.notapng.epicservermenu.commands.BoomCommand;
import dev.notapng.epicservermenu.commands.ChestPunchCommand;
import dev.notapng.epicservermenu.commands.FeedCommand;
import dev.notapng.epicservermenu.commands.FlyCommand;
import dev.notapng.epicservermenu.commands.HealCommand;
import dev.notapng.epicservermenu.commands.JumpscareCommand;
import dev.notapng.epicservermenu.commands.KickCommand;
import dev.notapng.epicservermenu.commands.MenuCommand;
import dev.notapng.epicservermenu.commands.RankCommand;
import dev.notapng.epicservermenu.commands.SigmaCommand;
import dev.notapng.epicservermenu.commands.TimePerDayAdminCommand;
import dev.notapng.epicservermenu.commands.TimePerDayCommand;
import dev.notapng.epicservermenu.commands.TimePerDayDebugCommand;
import dev.notapng.epicservermenu.features.FeatureManager;
import dev.notapng.epicservermenu.features.PlayerMenuListener;
import dev.notapng.epicservermenu.features.SigmaMenuListener;
import dev.notapng.epicservermenu.features.TpsDisplayManager;
import dev.notapng.epicservermenu.features.TrialOmenManager;
import dev.notapng.epicservermenu.features.timeperday.TimePerDayListener;
import dev.notapng.epicservermenu.features.timeperday.TimePerDayManager;
import dev.notapng.epicservermenu.listeners.BlockBreakListener;
import dev.notapng.epicservermenu.listeners.BoomDamageListener;
import dev.notapng.epicservermenu.listeners.ChestPunchListener;
import dev.notapng.epicservermenu.listeners.CreeperExplosionListener;
import dev.notapng.epicservermenu.listeners.EndermanGriefListener;
import dev.notapng.epicservermenu.listeners.PlayerJoinListener;
import dev.notapng.epicservermenu.listeners.TimePauseListener;
import dev.notapng.epicservermenu.listeners.WorldGameRuleListener;

public class NotapngEpicServerMenuPlugin extends JavaPlugin {

    private static final String LEGACY_DATA_FOLDER = "AllInOnePlugin";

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
        registerCommand("rank", new RankCommand(this));

        // Umschaltbare Funktionen
        features = new FeatureManager(this);
        timePerDayManager = new TimePerDayManager(this, features);
        timePerDayManager.load();
        ChestPunchListener chestPunchListener = new ChestPunchListener(this, features);
        tpsDisplayManager = new TpsDisplayManager(this);
        MenuService menus = new MenuService(this, features, chestPunchListener, tpsDisplayManager);
        installNexoMenuAssets();
        registerCommand("sigma", new SigmaCommand(this, menus));
        registerCommand("menu", new MenuCommand(menus));
        registerCommand("chestpunch", new ChestPunchCommand(this, features, chestPunchListener));
        registerCommand("tpd", new TimePerDayCommand(timePerDayManager));
        registerCommand("tpdadmin", new TimePerDayAdminCommand(this, timePerDayManager));
        registerCommand("tpddebug", new TimePerDayDebugCommand(this, timePerDayManager));

        // Event-Listener registrieren
        Bukkit.getPluginManager().registerEvents(new PlayerJoinListener(this, features), this);
        Bukkit.getPluginManager().registerEvents(new BlockBreakListener(), this);
        LPC.register(this);
        Bukkit.getPluginManager().registerEvents(new SigmaMenuListener(this, menus), this);
        Bukkit.getPluginManager().registerEvents(tpsDisplayManager, this);
        Bukkit.getPluginManager().registerEvents(new PlayerMenuListener(this, menus), this);
        Bukkit.getPluginManager().registerEvents(chestPunchListener, this);
        Bukkit.getPluginManager().registerEvents(new CreeperExplosionListener(features), this);
        Bukkit.getPluginManager().registerEvents(new EndermanGriefListener(features), this);
        Bukkit.getPluginManager().registerEvents(new TimePauseListener(features), this);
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

    private void installNexoMenuAssets() {
        Plugin nexo = getServer().getPluginManager().getPlugin("Nexo");
        if (nexo == null) {
            return;
        }
        boolean install;
        synchronized (getConfig()) {
            install = getConfig().getBoolean("menu.nexo.textures", true)
                    && getConfig().getBoolean("menu.nexo.install-assets", true);
        }
        if (!install) {
            return;
        }
        try {
            if (NexoMenuAssets.install(nexo.getDataFolder().toPath(),
                    List.of(SigmaMenu.TEXTURE, PlayerMenu.TEXTURE))) {
                getLogger().info("Nexo-Menütexturen wurden installiert oder aktualisiert. "
                        + "Lade sie mit /nexo reload all oder einem Neustart.");
            }
        } catch (IOException | UncheckedIOException exception) {
            getLogger().log(Level.WARNING, "Nexo-Menütexturen konnten nicht installiert werden.", exception);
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
        if (features != null) {
            features.restoreTimeAdvancement();
        }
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