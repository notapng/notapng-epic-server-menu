package dev.notapng.epicservermenu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.bukkit.ExplosionResult;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Phantom;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.LargeFireballMock;
import org.mockbukkit.mockbukkit.entity.PhantomMock;
import org.mockbukkit.mockbukkit.entity.SmallFireballMock;
import org.mockbukkit.mockbukkit.entity.WitherMock;
import org.mockbukkit.mockbukkit.entity.WitherSkullMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class MobProtectionTest {

    private ServerMock server;
    private NotapngEpicServerMenuPlugin plugin;
    private WorldMock world;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(NotapngEpicServerMenuPlugin.class);
        world = server.addSimpleWorld("mobs");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void noPhantomsBlocksSpawnsOnlyWhileEnabledInAnyWorld() {
        Phantom phantom = new PhantomMock(server, UUID.randomUUID());
        assertFalse(spawnEvent(phantom).isCancelled());
        server.dispatchCommand(server.getConsoleSender(), "sigma no-phantoms on");
        assertTrue(spawnEvent(phantom).isCancelled());
        var laterWorld = server.addSimpleWorld("later");
        phantom.teleport(laterWorld.getSpawnLocation());
        assertTrue(spawnEvent(phantom).isCancelled());
        assertFalse(spawnEvent(server.addPlayer()).isCancelled());
        server.dispatchCommand(server.getConsoleSender(), "sigma no-phantoms off");
        assertFalse(spawnEvent(phantom).isCancelled());
    }

    @Test
    void ghastAndWitherProtectionPreserveBlocksAndFireButNotUnrelatedExplosions() {
        Entity fireball = new LargeFireballMock(server, UUID.randomUUID());
        Entity skull = new WitherSkullMock(server, UUID.randomUUID());
        Entity wither = new WitherMock(server, UUID.randomUUID(), world);
        for (Entity source : List.of(fireball, skull, wither)) {
            assertEquals(1, explosion(source).blockList().size());
        }
        server.dispatchCommand(server.getConsoleSender(), "sigma no-ghast-grief on");
        server.dispatchCommand(server.getConsoleSender(), "sigma no-wither-grief on");
        for (Entity source : List.of(fireball, skull, wither)) {
            EntityExplodeEvent explosion = explosion(source);
            assertTrue(explosion.blockList().isEmpty());
            assertEquals(0, explosion.getYield());
            ExplosionPrimeEvent prime = new ExplosionPrimeEvent(source, 3, true);
            server.getPluginManager().callEvent(prime);
            assertFalse(prime.getFire());
            assertEquals(3, prime.getRadius());
            BlockIgniteEvent ignition = new BlockIgniteEvent(world.getBlockAt(0, 64, 0),
                    BlockIgniteEvent.IgniteCause.FIREBALL, source);
            server.getPluginManager().callEvent(ignition);
            assertTrue(ignition.isCancelled());
        }
        EntityChangeBlockEvent breaking = new EntityChangeBlockEvent(
                wither, world.getBlockAt(0, 64, 0), Material.AIR.createBlockData());
        server.getPluginManager().callEvent(breaking);
        assertTrue(breaking.isCancelled());

        assertEquals(1, explosion(new SmallFireballMock(server, UUID.randomUUID())).blockList().size());
        server.dispatchCommand(server.getConsoleSender(), "sigma no-ghast-grief off");
        assertEquals(1, explosion(fireball).blockList().size());
        assertTrue(explosion(skull).blockList().isEmpty());
    }

    @Test
    void entityDamageCanBeDisabledIndependentlyOfBlockProtection() {
        var victim = server.addPlayer();
        Entity fireball = new LargeFireballMock(server, UUID.randomUUID());
        server.dispatchCommand(server.getConsoleSender(), "sigma no-ghast-grief on");
        assertFalse(damage(fireball, victim).isCancelled());
        plugin.getConfig().set("features.no-ghast-grief-damage", false);
        assertTrue(damage(fireball, victim).isCancelled());
        assertFalse(damage(new SmallFireballMock(server, UUID.randomUUID()), victim).isCancelled());
        server.dispatchCommand(server.getConsoleSender(), "sigma no-ghast-grief off");
        assertFalse(damage(fireball, victim).isCancelled());

        Entity skull = new WitherSkullMock(server, UUID.randomUUID());
        server.dispatchCommand(server.getConsoleSender(), "sigma no-wither-grief on");
        assertFalse(damage(skull, victim).isCancelled());
        plugin.getConfig().set("features.no-wither-grief-damage", false);
        assertTrue(damage(skull, victim).isCancelled());
    }

    private CreatureSpawnEvent spawnEvent(LivingEntity entity) {
        var event = new CreatureSpawnEvent(entity, CreatureSpawnEvent.SpawnReason.NATURAL);
        server.getPluginManager().callEvent(event);
        return event;
    }

    private EntityExplodeEvent explosion(Entity source) {
        var event = new EntityExplodeEvent(source, world.getSpawnLocation(),
                new ArrayList<>(List.of(world.getBlockAt(0, 64, 0))), 1, ExplosionResult.DESTROY);
        server.getPluginManager().callEvent(event);
        return event;
    }

    private EntityDamageByEntityEvent damage(Entity source, Entity victim) {
        var event = new EntityDamageByEntityEvent(source, victim,
                EntityDamageEvent.DamageCause.ENTITY_EXPLOSION,
                DamageSource.builder(DamageType.EXPLOSION).withDirectEntity(source).build(),
                Collections.singletonMap(EntityDamageEvent.DamageModifier.BASE, 4.0),
                Collections.singletonMap(EntityDamageEvent.DamageModifier.BASE, damage -> 0.0), false);
        server.getPluginManager().callEvent(event);
        return event;
    }
}
