package dev.notapng.epicservermenu;

import dev.notapng.epicservermenu.features.Feature;
import dev.notapng.epicservermenu.features.FeatureManager;
import dev.notapng.epicservermenu.features.PlayerMenu;
import dev.notapng.epicservermenu.features.SigmaMenu;
import dev.notapng.epicservermenu.commands.SigmaCommand;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.ExplosionResult;
import org.bukkit.GameRules;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Enderman;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotapngEpicServerMenuPluginTest {

    private ServerMock server;
    private NotapngEpicServerMenuPlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(NotapngEpicServerMenuPlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void enablesAndRegistersCommands() {
        assertTrue(plugin.isEnabled());
        for (String name : new String[] {
                "heal", "feed", "fly", "kick", "boom", "jumpscare", "sigma", "menu",
                "chestpunch", "tpd", "tpdadmin", "tpddebug", "lpc", "rank"}) {
            assertNotNull(plugin.getCommand(name), "Command not registered: " + name);
        }
        for (String name : new String[] {"test", "balance", "pay", "shop"}) {
            assertNull(plugin.getCommand(name), "Command should be removed: " + name);
        }
    }

    @Test
    void lpcDoesNotRequireLuckPermsToEnableServerMenu() {
        assertTrue(plugin.getDataFolder().toPath().resolve("lpc.yml").toFile().isFile());
        var console = server.getConsoleSender();
        assertTrue(server.dispatchCommand(console, "lpc version"));
        assertEquals(Component.text("LPC ist nicht aktiv. Pruefe LuckPerms, lpc.yml und das Serverlog."),
                console.nextComponentMessage());
    }

    @Test
    void rankReportsMissingLuckPerms() {
        var console = server.getConsoleSender();
        assertTrue(server.dispatchCommand(console, "rank list"));
        assertEquals(Component.text("LuckPerms ist nicht aktiv oder seine API ist nicht verfügbar.",
                NamedTextColor.RED), console.nextComponentMessage());
    }

    @Test
    void chatDoesNotSendAnAdditionalCopyToTheSender() {
        PlayerMock player = server.addPlayer("Chatter");
        clearMessages(player);
        Component message = Component.text("Hallo");
        var event = new AsyncChatEvent(false, player, Set.of(player), ChatRenderer.defaultRenderer(),
                message, message, SignedMessage.system("Hallo", message));

        server.getPluginManager().callEvent(event);
        server.getScheduler().performTicks(2);

        assertNull(player.nextComponentMessage());
    }

    @Test
    void joinMessagesCanBeCustomized() {
        PlayerMock player = server.addPlayer("Visitor");
        clearMessages(player);
        plugin.getConfig().set("join-message", "&bWelcome, %player%!");
        plugin.getConfig().set("join-broadcast-message", "&d%player% joined!");
        plugin.getConfig().set("messages.join-active-features", "&eEnabled: %features%");
        for (Feature feature : Feature.values()) {
            plugin.getConfig().set("features." + feature.id(),
                    feature == Feature.NO_ENDERMAN_GRIEF || feature == Feature.KEEP_INVENTORY);
        }

        PlayerJoinEvent event = new PlayerJoinEvent(player, Component.text("Visitor joined the game"));
        server.getPluginManager().callEvent(event);

        assertEquals(Component.text("Visitor joined!", NamedTextColor.LIGHT_PURPLE), event.joinMessage());
        assertEquals(Component.empty()
                        .append(Component.text("Welcome, Visitor!", NamedTextColor.AQUA))
                        .append(Component.newline())
                        .append(Component.text("Enabled: NoEndermanGrief, KeepInventory", NamedTextColor.YELLOW)),
                player.nextComponentMessage());
        assertNull(player.nextComponentMessage());
    }

    @Test
    void welcomeOmitsFeatureSummaryWhenNoFeaturesAreEnabled() {
        for (Feature feature : Feature.values()) {
            plugin.getConfig().set("features." + feature.id(), false);
        }
        PlayerMock player = server.addPlayer("Visitor");
        clearMessages(player);

        server.getPluginManager().callEvent(new PlayerJoinEvent(player, Component.empty()));

        assertEquals(Component.text("Willkommen, Visitor!", NamedTextColor.GREEN), player.nextComponentMessage());
        assertNull(player.nextComponentMessage());
    }

    @Test
    void updateNoticeIsSentOnlyToOpsOnEveryJoin() {
        plugin.setAvailableUpdateVersion("1.0.5");
        plugin.getConfig().set("messages.join-active-features", "");
        plugin.getConfig().set("update-check.operator-join-message",
                "&eUpdate %latest%, current %current%, %url%");
        PlayerMock admin = server.addPlayer("Admin");
        admin.setOp(true);
        clearMessages(admin);
        Component expectedUpdateMessage = Component.text(
                "Update 1.0.5, current " + plugin.getPluginMeta().getVersion()
                        + ", https://github.com/notapng/notapng-epic-server-menu/releases/latest",
                NamedTextColor.YELLOW);

        PlayerJoinEvent event = new PlayerJoinEvent(admin, Component.empty());
        server.getPluginManager().callEvent(event);
        assertEquals(Component.text("Willkommen, Admin!", NamedTextColor.GREEN),
                admin.nextComponentMessage());
        assertEquals(expectedUpdateMessage, admin.nextComponentMessage());

        clearMessages(admin);
        server.getPluginManager().callEvent(new PlayerJoinEvent(admin, Component.empty()));
        assertEquals(Component.text("Willkommen, Admin!", NamedTextColor.GREEN),
                admin.nextComponentMessage());
        assertEquals(expectedUpdateMessage, admin.nextComponentMessage());

        PlayerMock player = server.addPlayer("Player");
        clearMessages(player);
        server.getPluginManager().callEvent(new PlayerJoinEvent(player, Component.empty()));
        assertEquals(Component.text("Willkommen, Player!", NamedTextColor.GREEN),
                player.nextComponentMessage());
        assertNull(player.nextComponentMessage());
    }

    @Test
    void featureStatusMessageCanBeCustomized() {
        PlayerMock admin = server.addPlayer("Admin");
        admin.setOp(true);
        clearMessages(admin);
        plugin.getConfig().set("messages.feature-enabled", "&d%feature% is on!");

        assertTrue(admin.performCommand("notapng-epic-server-menu:sigma chest-punch on"));

        assertEquals(Component.text("ChestPunch is on!", NamedTextColor.LIGHT_PURPLE),
                admin.nextComponentMessage());
    }

    @Test
    void healFeedAndFlyAffectTheSelectedPlayer() {
        PlayerMock moderator = server.addPlayer("Moderator");
        moderator.setOp(true);
        PlayerMock target = server.addPlayer("Target");
        double maximumHealth = target.getHealth();
        moderator.setHealth(7);
        moderator.setFoodLevel(6);
        target.setHealth(maximumHealth / 2);
        target.setFoodLevel(5);

        assertTrue(moderator.performCommand("notapng-epic-server-menu:heal Target"));
        runScheduledTasks();
        assertEquals(maximumHealth, target.getHealth());
        assertEquals(20, target.getFoodLevel());
        assertEquals(7, moderator.getHealth());
        assertEquals(6, moderator.getFoodLevel());

        target.setFoodLevel(5);
        assertTrue(moderator.performCommand("notapng-epic-server-menu:feed Target"));
        runScheduledTasks();
        assertEquals(20, target.getFoodLevel());
        assertEquals(6, moderator.getFoodLevel());

        assertFalse(target.getAllowFlight());
        assertTrue(moderator.performCommand("notapng-epic-server-menu:fly Target"));
        runScheduledTasks();
        assertTrue(target.getAllowFlight());
        assertFalse(moderator.getAllowFlight());
        assertTrue(moderator.performCommand("notapng-epic-server-menu:fly Target"));
        runScheduledTasks();
        assertFalse(target.getAllowFlight());

        assertTrue(moderator.performCommand("notapng-epic-server-menu:heal Moderator"));
        assertEquals(maximumHealth, moderator.getHealth());
    }

    @Test
    void boomExplodesAtTheSelectedPlayer() {
        PlayerMock moderator = server.addPlayer("Moderator");
        moderator.setOp(true);
        PlayerMock target = server.addPlayer("Target");
        List<Location> explosions = new ArrayList<>();
        AtomicBoolean explosionAllowed = new AtomicBoolean(true);
        WorldMock world = new WorldMock(new WorldCreator("explosion-test")) {
            @Override
            public boolean createExplosion(double x, double y, double z, float power, boolean setFire, boolean breakBlocks) {
                assertEquals(3.0f, power);
                assertFalse(setFire);
                assertFalse(breakBlocks);
                explosions.add(new Location(this, x, y, z));
                return explosionAllowed.get();
            }
        };
        server.addWorld(world);
        assertTrue(target.teleport(new Location(world, 12, 70, -8)));
        assertTrue(moderator.teleport(new Location(world, -12, 70, 8)));
        clearMessages(moderator);
        clearMessages(target);

        assertFalse(moderator.performCommand("notapng-epic-server-menu:boom Target maybe"));
        assertEquals(Component.text("/boom <Spieler>"), moderator.nextComponentMessage());
        assertTrue(explosions.isEmpty());

        assertTrue(moderator.performCommand("notapng-epic-server-menu:boom Target"));
        runScheduledTasks();
        assertEquals(1, explosions.size());
        assertEquals(target.getLocation(), explosions.get(0));

        clearMessages(moderator);
        clearMessages(target);
        assertTrue(moderator.performCommand("notapng-epic-server-menu:jumpscare Target"));
        runScheduledTasks();
        assertEquals(1, explosions.size());

        assertEquals(Component.text("BOOM!", NamedTextColor.RED), target.nextComponentMessage());
        assertEquals(Component.text("Jumpscare bei Target ausgelöst.", NamedTextColor.GREEN),
                moderator.nextComponentMessage());

        clearMessages(moderator);
        clearMessages(target);
        explosionAllowed.set(false);
        assertTrue(moderator.performCommand("notapng-epic-server-menu:boom Target"));
        runScheduledTasks();
        assertEquals(Component.text("Die Explosion bei Target konnte nicht ausgelöst werden.", NamedTextColor.RED),
                moderator.nextComponentMessage());
        assertNull(target.nextComponentMessage());
    }

    @Test
    void targetedCommandsRequireAnOnlinePlayer() {
        PlayerMock moderator = server.addPlayer("Moderator");
        moderator.setOp(true);
        PlayerMock target = server.addPlayer("Target");
        target.setHealth(10);
        target.setFoodLevel(5);
        clearMessages(moderator);

        assertFalse(moderator.performCommand("notapng-epic-server-menu:kick Target"));
        assertEquals(Component.text("/kick <Spieler> <Grund>"), moderator.nextComponentMessage());

        for (String name : new String[] {"heal", "feed", "fly", "boom", "jumpscare"}) {
            assertFalse(moderator.performCommand("notapng-epic-server-menu:" + name));
            String usage = "/" + name + " <Spieler>";
            assertEquals(Component.text(usage),
                    moderator.nextComponentMessage());
            assertTrue(moderator.performCommand("notapng-epic-server-menu:" + name + " Offline"));
            assertEquals(Component.text("Spieler nicht gefunden.", NamedTextColor.RED), moderator.nextComponentMessage());
        }

        assertFalse(moderator.performCommand("notapng-epic-server-menu:heal Target Extra"));
        assertEquals(Component.text("/heal <Spieler>"),
                moderator.nextComponentMessage());
        assertEquals(10, target.getHealth());
        assertEquals(5, target.getFoodLevel());
        assertFalse(target.getAllowFlight());
    }

    @Test
    void consoleCanTargetAPlayer() {
        PlayerMock target = server.addPlayer("Target");
        target.setFoodLevel(5);

        assertTrue(server.dispatchCommand(server.getConsoleSender(), "notapng-epic-server-menu:feed Target"));
        runScheduledTasks();
        assertEquals(20, target.getFoodLevel());
    }

    @Test
    void moderatorPermissionProtectsAllCommands() {
        PlayerMock sender = server.addPlayer("Moderator");
        PlayerMock target = server.addPlayer("Target");
        target.setHealth(10);
        target.setFoodLevel(5);

        for (String name : new String[] {"heal", "feed", "fly", "kick", "boom", "jumpscare"}) {
            assertEquals("notapng-epic-server-menu.mod", plugin.getCommand(name).getPermission());
        }
        assertEquals(PermissionDefault.OP, server.getPluginManager().getPermission("notapng-epic-server-menu.mod").getDefault());

        for (String command : new String[] {"heal Target", "feed Target", "fly Target", "kick Target Test", "boom Target", "jumpscare Target"}) {
            assertTrue(sender.performCommand("notapng-epic-server-menu:" + command));
        }
        assertEquals(10, target.getHealth());
        assertEquals(5, target.getFoodLevel());
        assertFalse(target.getAllowFlight());
        assertTrue(target.isOnline());

        sender.addAttachment(plugin, "notapng-epic-server-menu.mod", true);
        assertTrue(sender.performCommand("notapng-epic-server-menu:feed Target"));
        runScheduledTasks();
        assertEquals(20, target.getFoodLevel());
        assertTrue(sender.performCommand("notapng-epic-server-menu:kick Target Test"));
        runScheduledTasks();
        assertFalse(target.isOnline());

        PlayerMock operator = server.addPlayer("Operator");
        operator.setOp(true);
        PlayerMock otherTarget = server.addPlayer("OtherTarget");
        assertTrue(operator.performCommand("notapng-epic-server-menu:kick OtherTarget Test"));
        runScheduledTasks();
        assertFalse(otherTarget.isOnline());
    }

    @Test
    void sigmaMenuUsesServerTitle() {
        PlayerMock admin = server.addPlayer("Admin");
        admin.setOp(true);

        assertTrue(admin.performCommand("notapng-epic-server-menu:sigma"));
        assertEquals(SigmaMenu.TITLE, admin.getOpenInventory().title());
        assertEquals(SigmaMenu.ROWS * 9, admin.getOpenInventory().getTopInventory().getSize());
    }

    @Test
    void sigmaMenuStatusLampsToggleAndNavigateToPersonalMenu() {
        PlayerMock admin = server.addPlayer("Admin");
        admin.setOp(true);
        assertTrue(admin.performCommand("notapng-epic-server-menu:sigma"));
        InventoryView view = admin.getOpenInventory();
        int lamp = SigmaMenu.lampSlotOf(Feature.NO_ENDERMAN_GRIEF);
        assertEquals(Material.LIME_DYE, view.getTopInventory().getItem(lamp).getType());

        clickInventorySlot(view, lamp);
        assertFalse(plugin.getConfig().getBoolean("features.no-enderman-grief"));
        assertEquals(Material.RED_DYE, view.getTopInventory().getItem(lamp).getType());

        clickInventorySlot(view, SigmaMenu.PERSONAL_SLOT);
        server.getScheduler().performOneTick();
        PlayerMenu personal = assertInstanceOf(
                PlayerMenu.class, admin.getOpenInventory().getTopInventory().getHolder(false));
        assertTrue(personal.canOpenServerMenu());

        clickInventorySlot(admin.getOpenInventory(), PlayerMenu.BACK_SLOT);
        server.getScheduler().performOneTick();
        assertInstanceOf(SigmaMenu.class, admin.getOpenInventory().getTopInventory().getHolder(false));
    }

    @Test
    void sigmaMenuTogglesFeatures() {
        PlayerMock admin = server.addPlayer("Admin");
        admin.setOp(true);
        assertTrue(plugin.getConfig().getBoolean("features.no-creeper-grief"));
        assertTrue(plugin.getConfig().getBoolean("features.no-enderman-grief"));
        assertFalse(plugin.getConfig().getBoolean("features.keep-inventory"));
        assertFalse(plugin.getConfig().getBoolean("features.first-join-recipes"));
        assertFalse(plugin.getConfig().getBoolean("features.time-per-day"));
        assertNull(plugin.getCommand("sigma").getPermission());
        assertEquals(PermissionDefault.OP, server.getPluginManager().getPermission(SigmaCommand.PERMISSION).getDefault());

        assertTrue(admin.performCommand("notapng-epic-server-menu:sigma"));
        InventoryView view = admin.getOpenInventory();
        assertInstanceOf(SigmaMenu.class, view.getTopInventory().getHolder(false));
        assertEquals(Material.CREEPER_HEAD, view.getTopInventory().getItem(SigmaMenu.slotOf(Feature.NO_CREEPER_GRIEF)).getType());
        assertEquals(Material.ENDERMAN_SPAWN_EGG,
                view.getTopInventory().getItem(SigmaMenu.slotOf(Feature.NO_ENDERMAN_GRIEF)).getType());
        assertEquals(Material.TOTEM_OF_UNDYING,
                view.getTopInventory().getItem(SigmaMenu.slotOf(Feature.KEEP_INVENTORY)).getType());
        assertEquals(Material.KNOWLEDGE_BOOK,
                view.getTopInventory().getItem(SigmaMenu.slotOf(Feature.FIRST_JOIN_RECIPES)).getType());
        assertEquals(Material.RECOVERY_COMPASS,
                view.getTopInventory().getItem(SigmaMenu.slotOf(Feature.TIME_PER_DAY)).getType());

        clickInventorySlot(view, SigmaMenu.slotOf(Feature.NO_ENDERMAN_GRIEF));
        assertFalse(plugin.getConfig().getBoolean("features.no-enderman-grief"));
        clickInventorySlot(view, SigmaMenu.slotOf(Feature.NO_ENDERMAN_GRIEF));
        assertTrue(plugin.getConfig().getBoolean("features.no-enderman-grief"));

        InventoryClickEvent rightClick = new InventoryClickEvent(
                view, InventoryType.SlotType.CONTAINER, SigmaMenu.slotOf(Feature.NO_CREEPER_GRIEF),
                ClickType.RIGHT, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(rightClick);
        assertTrue(rightClick.isCancelled());
        assertFalse(plugin.getConfig().getBoolean("features.no-creeper-grief-damage"));

        rightClick = new InventoryClickEvent(
                view, InventoryType.SlotType.CONTAINER, SigmaMenu.slotOf(Feature.NO_CREEPER_GRIEF),
                ClickType.RIGHT, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(rightClick);
        assertTrue(plugin.getConfig().getBoolean("features.no-creeper-grief-damage"));

        InventoryClickEvent click = clickInventorySlot(view, SigmaMenu.slotOf(Feature.NO_CREEPER_GRIEF));
        assertTrue(click.isCancelled());
        assertFalse(plugin.getConfig().getBoolean("features.no-creeper-grief"));
        assertTrue(plugin.getConfig().getBoolean("features.chest-punch"));

        clickInventorySlot(view, SigmaMenu.slotOf(Feature.NO_CREEPER_GRIEF));
        assertTrue(plugin.getConfig().getBoolean("features.no-creeper-grief"));

        clickInventorySlot(view, SigmaMenu.slotOf(Feature.FIRST_JOIN_RECIPES));
        assertTrue(plugin.getConfig().getBoolean("features.first-join-recipes"));
        assertTrue(admin.performCommand("notapng-epic-server-menu:sigma first-join-recipes on"));
        assertTrue(plugin.getConfig().getBoolean("features.first-join-recipes"));
        clickInventorySlot(view, SigmaMenu.slotOf(Feature.FIRST_JOIN_RECIPES));
        assertFalse(plugin.getConfig().getBoolean("features.first-join-recipes"));

        clickInventorySlot(view, SigmaMenu.slotOf(Feature.TIME_PER_DAY));
        assertTrue(plugin.getConfig().getBoolean("features.time-per-day"));
        clickInventorySlot(view, SigmaMenu.slotOf(Feature.TIME_PER_DAY));
        assertFalse(plugin.getConfig().getBoolean("features.time-per-day"));
    }

    @Test
    void keepInventoryCanBeToggledFromTheCommandAndMenu() {
        WorldMock firstWorld = server.addSimpleWorld("keep-inventory-first");
        WorldMock secondWorld = server.addSimpleWorld("keep-inventory-second");
        PlayerMock admin = server.addPlayer("Admin");
        admin.setOp(true);

        assertTrue(admin.performCommand(
                "notapng-epic-server-menu:sigma keep-inventory on"));
        assertTrue(plugin.getConfig().getBoolean("features.keep-inventory"));
        assertTrue(firstWorld.getGameRuleValue(GameRules.KEEP_INVENTORY));
        assertTrue(secondWorld.getGameRuleValue(GameRules.KEEP_INVENTORY));

        assertTrue(admin.performCommand(
                "notapng-epic-server-menu:sigma keep-inventory off"));
        assertFalse(plugin.getConfig().getBoolean("features.keep-inventory"));
        assertFalse(firstWorld.getGameRuleValue(GameRules.KEEP_INVENTORY));
        assertFalse(secondWorld.getGameRuleValue(GameRules.KEEP_INVENTORY));

        assertTrue(admin.performCommand("notapng-epic-server-menu:sigma"));
        InventoryView view = admin.getOpenInventory();
        clickInventorySlot(view, SigmaMenu.slotOf(Feature.KEEP_INVENTORY));
        assertTrue(plugin.getConfig().getBoolean("features.keep-inventory"));
        assertTrue(firstWorld.getGameRuleValue(GameRules.KEEP_INVENTORY));
        assertTrue(secondWorld.getGameRuleValue(GameRules.KEEP_INVENTORY));
    }

    @Test
    void keepInventoryIsAppliedToConfiguredAndNewWorlds() {
        plugin.getConfig().set("features.keep-inventory", true);
        WorldMock existingWorld = server.addSimpleWorld("keep-inventory-existing");
        existingWorld.setGameRule(GameRules.KEEP_INVENTORY, false);

        new FeatureManager(plugin).applyConfiguredGameRules();
        assertTrue(existingWorld.getGameRuleValue(GameRules.KEEP_INVENTORY));

        WorldMock loadedWorld = new WorldMock(new WorldCreator("keep-inventory-loaded"));
        loadedWorld.setGameRule(GameRules.KEEP_INVENTORY, false);
        server.addWorld(loadedWorld);
        server.getPluginManager().callEvent(new WorldLoadEvent(loadedWorld));

        assertTrue(loadedWorld.getGameRuleValue(GameRules.KEEP_INVENTORY));
    }

    @Test
    void existingKeepInventoryStateIsPreservedUntilAnAdminConfiguresIt() {
        plugin.getConfig().set("features.keep-inventory", null);
        WorldMock world = server.addSimpleWorld("keep-inventory-upgrade");
        world.setGameRule(GameRules.KEEP_INVENTORY, true);
        FeatureManager features = new FeatureManager(plugin);

        features.applyConfiguredGameRules();

        assertTrue(features.isEnabled(Feature.KEEP_INVENTORY));
        assertTrue(world.getGameRuleValue(GameRules.KEEP_INVENTORY));
    }

    @Test
    void timePauseTracksSurvivalPlayersAndWorldLoads() {
        plugin.getConfig().set("features.time-pause", true);
        WorldMock firstWorld = new WorldMock(new WorldCreator("time-pause-first"));
        firstWorld.setGameRule(GameRules.ADVANCE_TIME, true);
        server.addWorld(firstWorld);
        server.getPluginManager().callEvent(new WorldLoadEvent(firstWorld));
        assertFalse(firstWorld.getGameRuleValue(GameRules.ADVANCE_TIME));

        PlayerMock creative = server.addPlayer("Creative");
        creative.setGameMode(GameMode.CREATIVE);
        server.getPluginManager().callEvent(
                new PlayerJoinEvent(creative, Component.empty()));
        assertFalse(firstWorld.getGameRuleValue(GameRules.ADVANCE_TIME));

        PlayerGameModeChangeEvent cancelledChange =
                new PlayerGameModeChangeEvent(creative, GameMode.SURVIVAL,
                        PlayerGameModeChangeEvent.Cause.COMMAND, null);
        cancelledChange.setCancelled(true);
        server.getPluginManager().callEvent(cancelledChange);
        assertFalse(firstWorld.getGameRuleValue(GameRules.ADVANCE_TIME));

        creative.setGameMode(GameMode.SURVIVAL);
        assertTrue(firstWorld.getGameRuleValue(GameRules.ADVANCE_TIME));

        creative.setGameMode(GameMode.CREATIVE);
        assertFalse(firstWorld.getGameRuleValue(GameRules.ADVANCE_TIME));

        PlayerMock survivor = server.addPlayer("Survivor");
        survivor.setGameMode(GameMode.SURVIVAL);
        server.getPluginManager().callEvent(
                new PlayerJoinEvent(survivor, Component.empty()));
        assertTrue(firstWorld.getGameRuleValue(GameRules.ADVANCE_TIME));

        WorldMock secondWorld = new WorldMock(new WorldCreator("time-pause-second"));
        secondWorld.setGameRule(GameRules.ADVANCE_TIME, false);
        server.addWorld(secondWorld);
        server.getPluginManager().callEvent(new WorldLoadEvent(secondWorld));
        assertTrue(secondWorld.getGameRuleValue(GameRules.ADVANCE_TIME));

        server.getPluginManager().callEvent(
                new PlayerQuitEvent(survivor, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
        assertFalse(firstWorld.getGameRuleValue(GameRules.ADVANCE_TIME));
        assertFalse(secondWorld.getGameRuleValue(GameRules.ADVANCE_TIME));
    }

    @Test
    void timePauseCanBeToggledFromCommandAndMenu() {
        plugin.getConfig().set("features.time-pause", true);
        PlayerMock admin = server.addPlayer("Admin");
        admin.setGameMode(GameMode.CREATIVE);
        admin.setOp(true);
        server.getPluginManager().callEvent(
                new PlayerJoinEvent(admin, Component.empty()));

        WorldMock firstWorld = server.addSimpleWorld("time-pause-toggle-first");
        firstWorld.setGameRule(GameRules.ADVANCE_TIME, true);
        server.getPluginManager().callEvent(new WorldLoadEvent(firstWorld));
        assertFalse(firstWorld.getGameRuleValue(GameRules.ADVANCE_TIME));

        assertTrue(admin.performCommand(
                "notapng-epic-server-menu:sigma time-pause off"));
        assertFalse(plugin.getConfig().getBoolean("features.time-pause"));
        assertTrue(firstWorld.getGameRuleValue(GameRules.ADVANCE_TIME));

        WorldMock secondWorld = server.addSimpleWorld("time-pause-toggle-second");
        secondWorld.setGameRule(GameRules.ADVANCE_TIME, false);
        server.getPluginManager().callEvent(new WorldLoadEvent(secondWorld));
        assertTrue(secondWorld.getGameRuleValue(GameRules.ADVANCE_TIME));

        assertTrue(admin.performCommand("notapng-epic-server-menu:sigma"));
        InventoryView view = admin.getOpenInventory();
        assertEquals(Material.CLOCK,
                view.getTopInventory().getItem(SigmaMenu.slotOf(Feature.TIME_PAUSE)).getType());
        clickInventorySlot(view, SigmaMenu.slotOf(Feature.TIME_PAUSE));

        assertTrue(plugin.getConfig().getBoolean("features.time-pause"));
        assertFalse(firstWorld.getGameRuleValue(GameRules.ADVANCE_TIME));
        assertFalse(secondWorld.getGameRuleValue(GameRules.ADVANCE_TIME));
    }

    @Test
    void noEndermanGriefCanBeToggled() {
        WorldMock world = server.addSimpleWorld("enderman-test");
        Enderman enderman = world.spawn(new Location(world, 0, 70, 0), Enderman.class);
        Block block = world.getBlockAt(1, 70, 0);
        block.setType(Material.DIRT);

        EntityChangeBlockEvent event = new EntityChangeBlockEvent(enderman, block, Material.AIR.createBlockData());
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());

        event = new EntityChangeBlockEvent(enderman, block, Material.STONE.createBlockData());
        server.getPluginManager().callEvent(event);
        assertFalse(event.isCancelled());

        assertTrue(server.dispatchCommand(server.getConsoleSender(), "notapng-epic-server-menu:sigma no-enderman-grief off"));
        event = new EntityChangeBlockEvent(enderman, block, Material.AIR.createBlockData());
        server.getPluginManager().callEvent(event);
        assertFalse(event.isCancelled());
    }

    @Test
    void sigmaCommandRestrictsMenuAndCommandAccess() {
        PlayerMock player = server.addPlayer("Player");
        assertTrue(player.performCommand("notapng-epic-server-menu:sigma"));
        assertInstanceOf(PlayerMenu.class, player.getOpenInventory().getTopInventory().getHolder(false));
        assertTrue(player.performCommand("notapng-epic-server-menu:sigma chest-punch off"));
        assertTrue(plugin.getConfig().getBoolean("features.chest-punch"));

        PlayerMock permittedPlayer = server.addPlayer("PermittedPlayer");
        permittedPlayer.addAttachment(plugin, SigmaCommand.PERMISSION, true);
        assertTrue(permittedPlayer.performCommand("notapng-epic-server-menu:sigma"));
        assertInstanceOf(SigmaMenu.class, permittedPlayer.getOpenInventory().getTopInventory().getHolder(false));

        assertTrue(server.dispatchCommand(server.getConsoleSender(), "notapng-epic-server-menu:sigma chest-punch off"));
        assertFalse(plugin.getConfig().getBoolean("features.chest-punch"));
        assertTrue(server.dispatchCommand(server.getConsoleSender(), "notapng-epic-server-menu:sigma chest-punch"));
        assertTrue(plugin.getConfig().getBoolean("features.chest-punch"));
    }

    @Test
    void personalMenuChangesOnlyThePlayersChestPunchAndSoundSettings() {
        PlayerMock first = server.addPlayer("First");
        PlayerMock second = server.addPlayer("Second");

        assertTrue(first.performCommand("notapng-epic-server-menu:menu"));
        InventoryView firstView = first.getOpenInventory();
        PlayerMenu firstMenu = assertInstanceOf(
                PlayerMenu.class, firstView.getTopInventory().getHolder(false));
        assertEquals(Material.CHEST,
                firstView.getTopInventory().getItem(PlayerMenu.CHEST_PUNCH_SLOT).getType());
        assertEquals(Material.NOTE_BLOCK,
                firstView.getTopInventory().getItem(PlayerMenu.SOUND_SLOT).getType());

        assertTrue(second.performCommand("notapng-epic-server-menu:menu"));
        PlayerMenu secondMenu = assertInstanceOf(
                PlayerMenu.class, second.getOpenInventory().getTopInventory().getHolder(false));
        assertNotNull(firstMenu);
        assertNotNull(secondMenu);
        assertNotSame(firstMenu.getInventory(), secondMenu.getInventory());

        clickInventorySlot(firstView, PlayerMenu.CHEST_PUNCH_SLOT);
        assertEquals(Material.GRAY_DYE,
                firstView.getTopInventory().getItem(PlayerMenu.CHEST_PUNCH_SLOT).getType());
        assertEquals(Material.CHEST,
                second.getOpenInventory().getTopInventory().getItem(PlayerMenu.CHEST_PUNCH_SLOT).getType());

        clickInventorySlot(firstView, PlayerMenu.SOUND_SLOT);
        assertEquals(Material.GRAY_DYE,
                firstView.getTopInventory().getItem(PlayerMenu.SOUND_SLOT).getType());
        assertEquals(Material.NOTE_BLOCK,
                second.getOpenInventory().getTopInventory().getItem(PlayerMenu.SOUND_SLOT).getType());
        assertTrue(plugin.getConfig().getBoolean("features.chest-punch"));

        WorldMock world = server.addSimpleWorld("personal-chest-test");
        Block chest = world.getBlockAt(0, 70, 0);
        chest.setType(Material.CHEST);
        first.getInventory().setItemInMainHand(new ItemStack(Material.DIRT));
        second.getInventory().setItemInMainHand(new ItemStack(Material.STONE));
        punch(first, chest);
        assertEquals(Material.DIRT, first.getInventory().getItemInMainHand().getType());
        punch(second, chest);
        assertTrue(second.getInventory().getItemInMainHand().isEmpty());

        clickInventorySlot(firstView, PlayerMenu.CHEST_PUNCH_SLOT);
        first.getInventory().setItemInMainHand(new ItemStack(Material.DIRT));
        punch(first, chest);
        assertTrue(first.getInventory().getItemInMainHand().isEmpty());
    }

    @Test
    void personalMenuTogglesTpsDisplayAndCyclesItsModes() {
        PlayerMock player = server.addPlayer("Player");
        NamespacedKey enabledKey = new NamespacedKey(plugin, "tabtps-enabled");
        NamespacedKey modeKey = new NamespacedKey(plugin, "tabtps-mode");

        assertTrue(player.performCommand("notapng-epic-server-menu:menu"));
        InventoryView view = player.getOpenInventory();
        assertEquals(Material.GRAY_DYE,
                view.getTopInventory().getItem(PlayerMenu.TPS_DISPLAY_SLOT).getType());

        InventoryClickEvent click = clickInventorySlot(view, PlayerMenu.TPS_DISPLAY_SLOT, ClickType.LEFT);
        assertTrue(click.isCancelled());
        assertTrue(player.getPersistentDataContainer().getOrDefault(
                enabledKey, PersistentDataType.BOOLEAN, false));
        assertEquals(Material.CLOCK,
                view.getTopInventory().getItem(PlayerMenu.TPS_DISPLAY_SLOT).getType());

        click = clickInventorySlot(view, PlayerMenu.TPS_DISPLAY_SLOT, ClickType.RIGHT);
        assertTrue(click.isCancelled());
        assertEquals("ACTION_BAR",
                player.getPersistentDataContainer().get(modeKey, PersistentDataType.STRING));
        assertTrue(player.getPersistentDataContainer().getOrDefault(
                enabledKey, PersistentDataType.BOOLEAN, false));

        click = clickInventorySlot(view, PlayerMenu.TPS_DISPLAY_SLOT, ClickType.RIGHT);
        assertTrue(click.isCancelled());
        assertEquals("BOSS_BAR",
                player.getPersistentDataContainer().get(modeKey, PersistentDataType.STRING));

        click = clickInventorySlot(view, PlayerMenu.TPS_DISPLAY_SLOT, ClickType.LEFT);
        assertTrue(click.isCancelled());
        assertFalse(player.getPersistentDataContainer().getOrDefault(
                enabledKey, PersistentDataType.BOOLEAN, true));
        assertEquals(Material.GRAY_DYE,
                view.getTopInventory().getItem(PlayerMenu.TPS_DISPLAY_SLOT).getType());
    }

    @Test
    void noCreeperGriefCanBeToggled() {
        WorldMock world = server.addSimpleWorld("creeper-test");
        Creeper creeper = world.spawn(new Location(world, 0, 70, 0), Creeper.class);

        ExplosionPrimeEvent event = new ExplosionPrimeEvent(creeper, 3.0F, false);
        server.getPluginManager().callEvent(event);
        assertEquals(3.0F, event.getRadius());

        Block affectedBlock = world.getBlockAt(1, 70, 0);
        EntityExplodeEvent explodeEvent = new EntityExplodeEvent(
                creeper, creeper.getLocation(), new ArrayList<>(List.of(affectedBlock)),
                1.0F, ExplosionResult.DESTROY);
        server.getPluginManager().callEvent(explodeEvent);
        assertTrue(explodeEvent.blockList().isEmpty());
        assertEquals(0.0F, explodeEvent.getYield());

        plugin.getConfig().set("features.no-creeper-grief-damage", false);
        event = new ExplosionPrimeEvent(creeper, 3.0F, false);
        server.getPluginManager().callEvent(event);
        assertEquals(-3.0F, event.getRadius());

        plugin.getConfig().set("features.no-creeper-grief-damage", true);
        assertTrue(server.dispatchCommand(server.getConsoleSender(), "notapng-epic-server-menu:sigma no-creeper-grief off"));
        event = new ExplosionPrimeEvent(creeper, 3.0F, false);
        server.getPluginManager().callEvent(event);
        assertEquals(3.0F, event.getRadius());

        explodeEvent = new EntityExplodeEvent(
                creeper, creeper.getLocation(), new ArrayList<>(List.of(affectedBlock)),
                1.0F, ExplosionResult.DESTROY);
        server.getPluginManager().callEvent(explodeEvent);
        assertEquals(1, explodeEvent.blockList().size());
    }

    @Test
    void chestPunchStoresHeldItemAndCanBeToggled() {
        WorldMock world = server.addSimpleWorld("chest-test");
        Block chest = world.getBlockAt(0, 70, 0);
        chest.setType(Material.CHEST);
        PlayerMock player = server.addPlayer("Player");

        player.getInventory().setItemInMainHand(new ItemStack(Material.DIRT, 16));
        punch(player, chest);
        assertTrue(player.getInventory().getItemInMainHand().isEmpty());
        assertTrue(((Container) chest.getState()).getInventory().contains(Material.DIRT, 16));

        assertTrue(player.performCommand("notapng-epic-server-menu:chestpunch"));
        player.getInventory().setItemInMainHand(new ItemStack(Material.STONE));
        punch(player, chest);
        assertEquals(Material.STONE, player.getInventory().getItemInMainHand().getType());

        assertTrue(player.performCommand("notapng-epic-server-menu:chestpunch"));
        assertTrue(server.dispatchCommand(server.getConsoleSender(), "notapng-epic-server-menu:sigma chest-punch off"));
        punch(player, chest);
        assertEquals(Material.STONE, player.getInventory().getItemInMainHand().getType());

        assertTrue(server.dispatchCommand(server.getConsoleSender(), "notapng-epic-server-menu:sigma chest-punch on"));
        player.getInventory().setItemInMainHand(new ItemStack(Material.IRON_AXE));
        punch(player, chest);
        assertEquals(Material.IRON_AXE, player.getInventory().getItemInMainHand().getType());
    }

    private void punch(PlayerMock player, Block block) {
        server.getPluginManager().callEvent(new PlayerInteractEvent(player, Action.LEFT_CLICK_BLOCK,
                player.getInventory().getItemInMainHand(), block, BlockFace.UP, EquipmentSlot.HAND));
    }

    private void runScheduledTasks() {
        server.getScheduler().performTicks(2);
    }

    private InventoryClickEvent clickInventorySlot(InventoryView view, int slot) {
        return clickInventorySlot(view, slot, ClickType.LEFT);
    }

    private InventoryClickEvent clickInventorySlot(InventoryView view, int slot, ClickType clickType) {
        InventoryClickEvent event = new InventoryClickEvent(view, InventoryType.SlotType.CONTAINER,
                slot, clickType, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        return event;
    }

    private static void clearMessages(PlayerMock player) {
        while (player.nextComponentMessage() != null) {
            // Discard join and previous command messages before checking feedback.
        }
    }

}
