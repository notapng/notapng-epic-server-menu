package dev.notapng.epicservermenu;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.data.DataMutateResult;
import net.luckperms.api.model.data.NodeMap;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.group.GroupManager;
import net.luckperms.api.model.user.User;
import net.luckperms.api.model.user.UserManager;
import net.luckperms.api.node.NodeBuilderRegistry;
import net.luckperms.api.node.types.InheritanceNode;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankCommandTest {
    private final UUID offlineId = UUID.randomUUID();
    private final List<InheritanceNode> assignments = new ArrayList<>();
    private int saves;
    private ServerMock server;
    private NotapngEpicServerMenuPlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        var lpPlugin = MockBukkit.createMockPlugin("LuckPerms");
        server.getServicesManager().register(LuckPerms.class, luckPerms(), lpPlugin, ServicePriority.Normal);
        plugin = MockBukkit.load(NotapngEpicServerMenuPlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void addsAndRemovesAnOfflinePlayersGroupAndIncludesItInList() {
        assertEquals("Verfügbare Gruppen: member, owner", consoleCommand("rank list"));
        assertEquals("Gruppe owner bei notapng hinzugefügt.", consoleCommand("rank add OWNER notapng"));
        assertEquals("Direkte Gruppen von notapng: owner", consoleCommand("rank list notapng"));
        assertEquals("notapng hat die Gruppe owner bereits direkt und global.", consoleCommand("rank add owner notapng"));
        assertEquals("Gruppe owner bei notapng entfernt.", consoleCommand("rank remove owner notapng"));
        assertEquals("Direkte Gruppen von notapng: keine", consoleCommand("rank list notapng"));
        assertEquals(2, saves);
    }

    @Test
    void doesNotSaveUnknownUsersOrGroups() {
        assertEquals("Unbekannte Gruppe: foobar. Nutze /rank list.", consoleCommand("rank add foobar notapng"));
        assertEquals("LuckPerms kennt keinen Spieler namens Unknown.", consoleCommand("rank add owner Unknown"));
        assertEquals(0, saves);
    }

    @Test
    void completionUsesLiveGroupsAndTheCommandStillRejectsNonOperatorsWithThePermission() {
        var command = plugin.getCommand("rank");
        assertNotNull(command);
        var player = server.addPlayer("Player");
        player.addAttachment(plugin, "notapng-epic-server-menu.rank", true);
        assertEquals(List.of(), command.tabComplete(player, "rank", new String[] {"add", "o"}));
        assertTrue(player.performCommand("rank add owner notapng"));
        assertEquals(0, saves);
        player.setOp(true);
        assertEquals(List.of("owner"), command.tabComplete(player, "rank", new String[] {"add", "o"}));
    }

    private String consoleCommand(String input) {
        var console = server.getConsoleSender();
        assertTrue(server.dispatchCommand(console, input));
        server.getScheduler().performTicks(2);
        var message = console.nextComponentMessage();
        assertNotNull(message);
        return PlainTextComponentSerializer.plainText().serialize(message);
    }

    private LuckPerms luckPerms() {
        var owner = group("owner");
        var member = group("member");
        var groups = stub(GroupManager.class, (proxy, method, args) -> switch (method.getName()) {
            case "getLoadedGroups" -> Set.of(owner, member);
            case "getGroup" -> args[0].equals("owner") ? owner : args[0].equals("member") ? member : null;
            default -> throw new AssertionError(method);
        });
        var ownerNode = stub(InheritanceNode.class, (proxy, method, args) -> switch (method.getName()) {
            case "getGroupName" -> "owner";
            case "getValue" -> true;
            case "hasExpired" -> false;
            case "equals" -> proxy == args[0];
            default -> throw new AssertionError(method);
        });
        var builder = stub(InheritanceNode.Builder.class, (proxy, method, args) -> switch (method.getName()) {
            case "group" -> {
                assertEquals("owner", args[0]);
                yield proxy;
            }
            case "build" -> ownerNode;
            default -> throw new AssertionError(method);
        });
        var builders = stub(NodeBuilderRegistry.class, (proxy, method, args) -> {
            assertEquals("forInheritance", method.getName());
            return builder;
        });
        var nodes = stub(NodeMap.class, (proxy, method, args) -> switch (method.getName()) {
            case "toCollection" -> List.copyOf(assignments);
            case "add" -> {
                if (assignments.contains(args[0])) {
                    yield DataMutateResult.FAIL_ALREADY_HAS;
                }
                assignments.add(InheritanceNode.class.cast(args[0]));
                yield DataMutateResult.SUCCESS;
            }
            case "remove" -> assignments.remove(args[0]) ? DataMutateResult.SUCCESS : DataMutateResult.FAIL_LACKS;
            default -> throw new AssertionError(method);
        });
        var user = stub(User.class, (proxy, method, args) -> {
            assertEquals("data", method.getName());
            return nodes;
        });
        var users = stub(UserManager.class, (proxy, method, args) -> switch (method.getName()) {
            case "lookupUniqueId" -> CompletableFuture.completedFuture(args[0].equals("notapng") ? offlineId : null);
            case "loadUser" -> {
                assertEquals(offlineId, args[0]);
                yield CompletableFuture.completedFuture(user);
            }
            case "saveUser" -> {
                saves++;
                yield CompletableFuture.completedFuture(null);
            }
            default -> throw new AssertionError(method);
        });
        return stub(LuckPerms.class, (proxy, method, args) -> switch (method.getName()) {
            case "getGroupManager" -> groups;
            case "getUserManager" -> users;
            case "getNodeBuilderRegistry" -> builders;
            default -> throw new AssertionError(method);
        });
    }

    private static Group group(String name) {
        return stub(Group.class, (proxy, method, args) -> switch (method.getName()) {
            case "getName" -> name;
            case "hashCode" -> name.hashCode();
            case "equals" -> proxy == args[0];
            default -> throw new AssertionError(method);
        });
    }

    private static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }
}
