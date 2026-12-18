package dev.notapng.epicservermenu;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.context.ImmutableContextSet;
import net.luckperms.api.model.data.DataMutateResult;
import net.luckperms.api.model.data.NodeMap;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.group.GroupManager;
import net.luckperms.api.model.user.User;
import net.luckperms.api.model.user.UserManager;
import net.luckperms.api.node.NodeBuilderRegistry;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.node.types.PrefixNode;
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
    private final Map<String, Group> knownGroups = new HashMap<>();
    private final Map<String, List<PrefixNode>> prefixes = new HashMap<>();
    private int saves;
    private int groupSaves;
    private String failGroupSave;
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
    void bothListCommandsKeepPlainNamesWithoutNexoEvenWhenPrefixesContainGlyphs() {
        prefixes.get("owner").add(prefix("<glyph:rank_owner> ", 100));
        consoleCommand("rank add owner notapng");
        var player = server.addPlayer("Admin");
        player.setOp(true);
        while (player.nextComponentMessage() != null) {
            // Discard the join messages.
        }

        assertTrue(player.performCommand("rank list"));
        assertEquals("Verfügbare Gruppen: member, owner",
                PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage()));
        assertTrue(player.performCommand("rank list notapng"));
        server.getScheduler().performTicks(2);
        assertEquals("Direkte Gruppen von notapng: owner",
                PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage()));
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

    @Test
    void createsAllPackGroupsAndPreservesConflictingPrefixesOnRepeat() {
        PrefixNode custom = prefix("&cOwner ", 100);
        prefixes.get("owner").add(custom);
        prefixes.get("member").add(prefix("&7Member ", 40));

        assertEquals("Rank-Pack: 68 gesetzt, 0 unverändert, 1 geschützt, 0 fehlgeschlagen.\n"
                + "Bestehende Präfixe behalten: owner", consoleCommand("rank create"));
        assertEquals(69, knownGroups.size());
        assertTrue(prefixes.get("owner").getFirst() == custom);
        assertEquals(1, prefixes.get("owner").size());
        assertEquals(2, prefixes.get("member").size());
        assertEquals("<glyph:rank_admin> ", prefixes.get("admin").getFirst().getMetaValue());
        assertEquals("<glyph:rank_vip_plus> ", prefixes.get("vip_plus").getFirst().getMetaValue());
        assertEquals(100, prefixes.get("vip_plus").getFirst().getPriority());
        assertEquals("Rank-Pack: 0 gesetzt, 68 unverändert, 1 geschützt, 0 fehlgeschlagen.\n"
                + "Bestehende Präfixe behalten: owner", consoleCommand("rank create"));
        assertEquals(68, groupSaves);
    }

    @Test
    void reportsFailedSavesAndAllowsRetryWithoutRewritingOtherGroups() {
        failGroupSave = "admin";
        assertEquals("Rank-Pack: 68 gesetzt, 0 unverändert, 0 geschützt, 1 fehlgeschlagen.\n"
                + "Fehlgeschlagene Gruppen: admin. Details stehen im Serverlog.", consoleCommand("rank create"));
        assertTrue(prefixes.get("admin").isEmpty());

        failGroupSave = null;
        assertEquals("Rank-Pack: 1 gesetzt, 68 unverändert, 0 geschützt, 0 fehlgeschlagen.",
                consoleCommand("rank create"));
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
        knownGroups.put("owner", group("owner"));
        knownGroups.put("member", group("member"));
        var groups = stub(GroupManager.class, (proxy, method, args) -> switch (method.getName()) {
            case "getLoadedGroups" -> Set.copyOf(knownGroups.values());
            case "getGroup" -> knownGroups.get(args[0]);
            case "createAndLoadGroup" -> CompletableFuture.completedFuture(
                    knownGroups.computeIfAbsent(String.class.cast(args[0]), this::group));
            case "saveGroup" -> {
                if (Group.class.cast(args[0]).getName().equals(failGroupSave)) {
                    yield CompletableFuture.failedFuture(new IllegalStateException("test storage error"));
                }
                groupSaves++;
                yield CompletableFuture.completedFuture(null);
            }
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
        var builders = stub(NodeBuilderRegistry.class, (proxy, method, args) -> switch (method.getName()) {
            case "forInheritance" -> builder;
            case "forPrefix" -> prefixBuilder();
            default -> throw new AssertionError(method);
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

    private Group group(String name) {
        var groupPrefixes = new ArrayList<PrefixNode>();
        prefixes.put(name, groupPrefixes);
        var data = stub(NodeMap.class, (proxy, method, args) -> switch (method.getName()) {
            case "toCollection" -> List.copyOf(groupPrefixes);
            case "add" -> {
                groupPrefixes.add(PrefixNode.class.cast(args[0]));
                yield DataMutateResult.SUCCESS;
            }
            case "remove" -> groupPrefixes.remove(args[0]) ? DataMutateResult.SUCCESS : DataMutateResult.FAIL_LACKS;
            default -> throw new AssertionError(method);
        });
        return stub(Group.class, (proxy, method, args) -> switch (method.getName()) {
            case "getName" -> name;
            case "data" -> data;
            case "hashCode" -> name.hashCode();
            case "equals" -> proxy == args[0];
            default -> throw new AssertionError(method);
        });
    }

    private static PrefixNode.Builder prefixBuilder() {
        return stub(PrefixNode.Builder.class, new InvocationHandler() {
            private String value;
            private int priority;

            @Override
            public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) {
                return switch (method.getName()) {
                    case "prefix" -> {
                        value = String.class.cast(args[0]);
                        yield proxy;
                    }
                    case "priority" -> {
                        priority = Integer.class.cast(args[0]);
                        yield proxy;
                    }
                    case "build" -> prefix(value, priority);
                    default -> throw new AssertionError(method);
                };
            }
        });
    }

    private static PrefixNode prefix(String value, int priority) {
        var contexts = stub(ImmutableContextSet.class, (proxy, method, args) -> {
            assertEquals("isEmpty", method.getName());
            return true;
        });
        return stub(PrefixNode.class, (proxy, method, args) -> switch (method.getName()) {
            case "getMetaValue" -> value;
            case "getPriority" -> priority;
            case "hasExpiry", "hasExpired" -> false;
            case "getValue" -> true;
            case "getContexts" -> contexts;
            case "equals" -> proxy == args[0];
            default -> throw new AssertionError(method);
        });
    }

    private static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }
}
