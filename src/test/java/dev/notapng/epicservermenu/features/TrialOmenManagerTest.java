package dev.notapng.epicservermenu.features;

import dev.notapng.epicservermenu.NotapngEpicServerMenuPlugin;
import java.util.Collection;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.generator.structure.GeneratedStructure;
import org.bukkit.generator.structure.Structure;
import org.bukkit.generator.structure.StructurePiece;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrialOmenManagerTest {
    private ServerMock server;
    private WorldMock world;
    private NotapngEpicServerMenuPlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = new ChamberWorld();
        server.addWorld(world);
        world.loadChunk(0, 0);
        plugin = MockBukkit.load(NotapngEpicServerMenuPlugin.class);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void grantsAndRestoresTrialOmenOnlyInsideActualChamberPieces() {
        moveAndCheck(3, -20, 3);
        var type = PotionEffectType.TRIAL_OMEN;
        PotionEffect granted = player.getPotionEffect(type);
        assertNotNull(granted);
        assertEquals(0, granted.getAmplifier());

        player.removePotionEffect(type);
        server.getScheduler().performTicks(10);
        assertTrue(player.hasPotionEffect(type));

        moveAndCheck(5, -20, 3);
        assertFalse(player.hasPotionEffect(type));
    }

    @Test
    void outsideChamberDoesNotRemoveTrialOmenGrantedByAnotherSource() {
        moveAndCheck(2, -20, 2);
        var type = PotionEffectType.TRIAL_OMEN;
        assertTrue(player.hasPotionEffect(type));
        player.removePotionEffect(type);
        player.addPotionEffect(new PotionEffect(type, 12_000, 0));

        moveAndCheck(5, -20, 3);

        PotionEffect regularOmen = player.getPotionEffect(type);
        assertNotNull(regularOmen);
        assertEquals(0, regularOmen.getAmplifier());
        assertTrue(regularOmen.getDuration() > 30);
    }

    @Test
    void disablingFeatureRemovesItsEffectWithoutLeavingChamber() {
        moveAndCheck(2, -20, 2);
        assertTrue(player.hasPotionEffect(PotionEffectType.TRIAL_OMEN));

        plugin.getConfig().set("features.trial-omen", false);
        server.getScheduler().performTicks(10);

        assertFalse(player.hasPotionEffect(PotionEffectType.TRIAL_OMEN));
    }

    private void moveAndCheck(int x, int y, int z) {
        assertTrue(player.teleport(new Location(world, x + 0.5, y, z + 0.5)));
        server.getScheduler().performTicks(10);
    }

    private static final class ChamberWorld extends WorldMock {
        @Override
        public Collection<GeneratedStructure> getStructures(int x, int z, Structure type) {
            if (x != 0 || z != 0 || !Structure.TRIAL_CHAMBERS.equals(type)) {
                return List.of();
            }
            return List.of(new GeneratedStructure() {
                @Override
                public BoundingBox getBoundingBox() {
                    return new BoundingBox(0, -30, 0, 12, -10, 12);
                }

                @Override
                public Structure getStructure() {
                    return type;
                }

                @Override
                public Collection<StructurePiece> getPieces() {
                    return List.of(() -> new BoundingBox(1, -22, 1, 3, -18, 3));
                }

                @Override
                public PersistentDataContainer getPersistentDataContainer() {
                    throw new AssertionError("Structure data should not be needed");
                }
            });
        }
    }
}
