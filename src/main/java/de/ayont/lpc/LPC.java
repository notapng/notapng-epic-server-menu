package de.ayont.lpc;

import de.ayont.lpc.chat.ChatFormatService;
import de.ayont.lpc.chat.EmojiReplacer;
import de.ayont.lpc.chat.ItemPlaceholder;
import de.ayont.lpc.chat.MentionService;
import de.ayont.lpc.chat.UrlLinkifier;
import de.ayont.lpc.commands.LPCCommand;
import de.ayont.lpc.listener.AsyncChatListener;
import de.ayont.lpc.listener.ConnectionListener;
import de.ayont.lpc.moderation.ModerationService;
import de.ayont.lpc.moderation.MuteService;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.luckperms.api.LuckPerms;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class LPC {

    private static final String CONFIG_FILE = "lpc.yml";
    private static final String UNAVAILABLE = "LPC ist nicht aktiv. Pruefe LuckPerms, lpc.yml und das Serverlog.";

    private final JavaPlugin host;
    private volatile YamlConfiguration config;
    private final ChatFormatService chatFormatService;
    private final MuteService muteService;
    private final ModerationService moderationService;
    private final EmojiReplacer emojiReplacer;
    private final UrlLinkifier urlLinkifier;
    private final MentionService mentionService;

    public static void register(JavaPlugin host) {
        var command = Objects.requireNonNull(host.getCommand("lpc"), "Missing lpc command");
        command.setExecutor((sender, ignored, label, args) -> {
            sender.sendMessage(UNAVAILABLE);
            return true;
        });
        var plugins = host.getServer().getPluginManager();
        if (plugins.isPluginEnabled("LPC")) {
            host.getLogger().info("Integriertes LPC bleibt aus: Das eigenstaendige LPC ist installiert.");
            return;
        }
        File configFile = new File(host.getDataFolder(), CONFIG_FILE);
        if (!configFile.exists()) {
            host.saveResource(CONFIG_FILE, false);
        }
        if (!plugins.isPluginEnabled("LuckPerms")) {
            host.getLogger().info("Integriertes LPC bleibt aus: LuckPerms ist nicht installiert oder nicht aktiv.");
            return;
        }
        LuckPerms luckPerms = host.getServer().getServicesManager().load(LuckPerms.class);
        if (luckPerms == null) {
            host.getLogger().warning("Integriertes LPC bleibt aus: LuckPerms hat keinen API-Dienst registriert.");
            return;
        }
        try {
            YamlConfiguration config = loadConfig(host);
            synchronized (host.getConfig()) {
                if (!host.getConfig().contains("features.lpc", true)) {
                    host.getConfig().set("features.lpc", config.getBoolean("enabled", true));
                    host.saveConfig();
                }
            }
            LPC lpc = new LPC(host, luckPerms, config);
            ItemPlaceholder items = new ItemPlaceholder();
            plugins.registerEvents(items, host);
            plugins.registerEvents(new AsyncChatListener(lpc, items), host);
            plugins.registerEvents(new ConnectionListener(lpc), host);
            lpc.getServer().getOnlinePlayers().forEach(player -> lpc.runOnEntity(player, () -> items.capture(player)));
            LPCCommand executor = new LPCCommand(lpc);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        } catch (IOException | InvalidConfigurationException exception) {
            host.getLogger().log(java.util.logging.Level.WARNING,
                    "Integriertes LPC bleibt aus: lpc.yml konnte nicht geladen werden.", exception);
        }
    }

    private LPC(JavaPlugin host, LuckPerms luckPerms, YamlConfiguration config) {
        this.host = host;
        this.config = config;
        this.chatFormatService = new ChatFormatService(this, luckPerms);
        this.muteService = new MuteService(this);
        this.moderationService = new ModerationService(this, muteService);
        this.emojiReplacer = new EmojiReplacer(this);
        this.urlLinkifier = new UrlLinkifier(this);
        this.mentionService = new MentionService(this);
    }

    private static YamlConfiguration loadConfig(JavaPlugin host) throws IOException, InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.load(new File(host.getDataFolder(), CONFIG_FILE));
        try (var reader = new InputStreamReader(
                Objects.requireNonNull(host.getResource(CONFIG_FILE)), StandardCharsets.UTF_8)) {
            YamlConfiguration defaults = new YamlConfiguration();
            defaults.load(reader);
            config.setDefaults(defaults);
        }
        return config;
    }

    public void reload() throws IOException, InvalidConfigurationException {
        config = loadConfig(host);
        chatFormatService.reload();
        muteService.reload();
        moderationService.reload();
        emojiReplacer.reload();
        urlLinkifier.reload();
        mentionService.reload();
    }

    public boolean isDisabledWorld(String worldName) {
        return config.getStringList("disabled-worlds").stream().anyMatch(worldName::equalsIgnoreCase);
    }

    public boolean isEnabled() {
        synchronized (host.getConfig()) {
            return host.getConfig().getBoolean("features.lpc", true);
        }
    }

    public void maybeItemPlaceholderHint(Player player, String message) {
        if (config.getBoolean("use-item-placeholder", false)
                && !player.hasPermission("lpc.itemplaceholder") && ItemPlaceholder.containsToken(message)) {
            send(player, MiniMessage.miniMessage().deserialize(
                    "<yellow>Du brauchst die Berechtigung <white>lpc.itemplaceholder</white> für [item]."));
        }
    }

    public void runOnEntity(Player player, Runnable action) {
        player.getScheduler().run(host, task -> action.run(), null);
    }

    public void send(CommandSender target, Component component) {
        if (target instanceof Player player) {
            runOnEntity(player, () -> player.sendMessage(component));
        } else {
            target.sendMessage(component);
        }
    }

    public java.util.logging.Logger getLogger() { return host.getLogger(); }
    public Server getServer() { return host.getServer(); }
    public String getVersion() { return host.getPluginMeta().getVersion(); }
    public YamlConfiguration getConfig() { return config; }
    public ChatFormatService getChatFormatService() { return chatFormatService; }
    public MuteService getMuteService() { return muteService; }
    public ModerationService getModerationService() { return moderationService; }
    public EmojiReplacer getEmojiReplacer() { return emojiReplacer; }
    public UrlLinkifier getUrlLinkifier() { return urlLinkifier; }
    public MentionService getMentionService() { return mentionService; }
}
