package dev.notapng.allinoneplugin;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import dev.notapng.allinoneplugin.commands.BoomCommand;
import dev.notapng.allinoneplugin.commands.ChestPunchCommand;
import dev.notapng.allinoneplugin.commands.FeedCommand;
import dev.notapng.allinoneplugin.commands.FlyCommand;
import dev.notapng.allinoneplugin.commands.HealCommand;
import dev.notapng.allinoneplugin.commands.JumpscareCommand;
import dev.notapng.allinoneplugin.commands.KickCommand;
import dev.notapng.allinoneplugin.commands.MenuCommand;
import dev.notapng.allinoneplugin.commands.SigmaCommand;
import dev.notapng.allinoneplugin.features.FeatureManager;
import dev.notapng.allinoneplugin.features.PlayerMenuListener;
import dev.notapng.allinoneplugin.features.SigmaMenuListener;
import dev.notapng.allinoneplugin.features.TpsDisplayManager;
import dev.notapng.allinoneplugin.listeners.BlockBreakListener;
import dev.notapng.allinoneplugin.listeners.BoomDamageListener;
import dev.notapng.allinoneplugin.listeners.ChestPunchListener;
import dev.notapng.allinoneplugin.listeners.CreeperExplosionListener;
import dev.notapng.allinoneplugin.listeners.EndermanGriefListener;
import dev.notapng.allinoneplugin.listeners.PlayerChatListener;
import dev.notapng.allinoneplugin.listeners.PlayerJoinListener;

public class AllInOnePlugin extends JavaPlugin {

    private volatile String availableUpdateVersion;
    private TpsDisplayManager tpsDisplayManager;

    @Override
    public void onEnable() {
        // Plugin aktivieren
        getLogger().info("AllInOnePlugin wurde erfolgreich aktiviert!");

        // Konfiguration laden/generieren
        saveDefaultConfig();

        registerCommand("heal", new HealCommand());
        registerCommand("feed", new FeedCommand());
        registerCommand("fly", new FlyCommand());
        registerCommand("kick", new KickCommand());
        BoomDamageListener boomDamageListener = new BoomDamageListener();
        registerCommand("boom", new BoomCommand(boomDamageListener));
        registerCommand("jumpscare", new JumpscareCommand(boomDamageListener));

        // Umschaltbare Funktionen
        FeatureManager features = new FeatureManager(this);
        ChestPunchListener chestPunchListener = new ChestPunchListener(this, features);
        tpsDisplayManager = new TpsDisplayManager(this);
        registerCommand("sigma", new SigmaCommand(this, features, chestPunchListener, tpsDisplayManager));
        registerCommand("menu", new MenuCommand(chestPunchListener, tpsDisplayManager));
        registerCommand("chestpunch", new ChestPunchCommand(this, features, chestPunchListener));

        // Event-Listener registrieren
        Bukkit.getPluginManager().registerEvents(new PlayerJoinListener(this, features), this);
        Bukkit.getPluginManager().registerEvents(new BlockBreakListener(), this);
        Bukkit.getPluginManager().registerEvents(new PlayerChatListener(this), this);
        Bukkit.getPluginManager().registerEvents(new SigmaMenuListener(this, features), this);
        Bukkit.getPluginManager().registerEvents(tpsDisplayManager, this);
        Bukkit.getPluginManager().registerEvents(
                new PlayerMenuListener(this, chestPunchListener, tpsDisplayManager), this);
        Bukkit.getPluginManager().registerEvents(chestPunchListener, this);
        Bukkit.getPluginManager().registerEvents(new CreeperExplosionListener(features), this);
        Bukkit.getPluginManager().registerEvents(new EndermanGriefListener(features), this);
        tpsDisplayManager.restoreOnlinePlayers();

        if (getConfig().getBoolean("update-check.enabled", true)) {
            Bukkit.getScheduler().runTaskAsynchronously(this,
                    new UpdateChecker(
                            getPluginMeta().getVersion(),
                            getLogger(),
                            getConfig().getString("update-check.available-message",
                                    UpdateChecker.DEFAULT_AVAILABLE_MESSAGE),
                            getConfig().getString("update-check.download-message",
                                    UpdateChecker.DEFAULT_DOWNLOAD_MESSAGE),
                            this::setAvailableUpdateVersion));
        }
    }

    public String getAvailableUpdateVersion() {
        return availableUpdateVersion;
    }

    void setAvailableUpdateVersion(String version) {
        availableUpdateVersion = version;
    }

    private void registerCommand(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            throw new IllegalStateException("Command '" + name + "' is not defined in plugin.yml");
        }
        command.setExecutor(executor);
    }

    @Override
    public void onDisable() {
        if (tpsDisplayManager != null) {
            tpsDisplayManager.shutdown();
        }
        // Plugin deaktivieren
        getLogger().info("AllInOnePlugin wird deaktiviert...");
    }
}