package dev.notapng.epicservermenu.features;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.generator.structure.Structure;
import org.bukkit.generator.structure.StructurePiece;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;

public final class TrialOmenManager implements Listener {
    private static final long CHECK_INTERVAL = 10L;
    private static final int EFFECT_DURATION = 30;
    private static final PotionEffect CHAMBER_OMEN =
            new PotionEffect(PotionEffectType.TRIAL_OMEN, EFFECT_DURATION, 0, true, false, true);

    private final JavaPlugin plugin;
    private final FeatureManager features;
    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();

    public TrialOmenManager(JavaPlugin plugin, FeatureManager features) {
        this.plugin = plugin;
        this.features = features;
    }

    public void restoreOnlinePlayers() {
        plugin.getServer().getOnlinePlayers().forEach(this::track);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        track(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Session session = sessions.remove(player.getUniqueId());
        if (session != null) {
            session.clearOmen(player);
        }
    }

    private void track(Player player) {
        UUID id = player.getUniqueId();
        Session session = new Session();
        if (sessions.putIfAbsent(id, session) != null) {
            return;
        }
        Runnable retire = () -> sessions.remove(id, session);
        ScheduledTask task = player.getScheduler().runAtFixedRate(plugin, scheduled -> {
            if (sessions.get(id) == session) {
                session.update(player, features.isEnabled(Feature.TRIAL_OMEN));
            } else {
                scheduled.cancel();
            }
        }, retire, 1L, CHECK_INTERVAL);
        if (task == null) {
            retire.run();
        }
    }

    private record ChamberChunk(World world, int x, int z) {
        static ChamberChunk at(Location location) {
            return new ChamberChunk(location.getWorld(), location.getBlockX() >> 4, location.getBlockZ() >> 4);
        }

        List<BoundingBox> chamberPieces() {
            return world.getStructures(x, z, Structure.TRIAL_CHAMBERS).stream()
                    .flatMap(structure -> structure.getPieces().stream())
                    .map(StructurePiece::getBoundingBox)
                    .toList();
        }
    }

    private static final class Session {
        private ChamberChunk chunk;
        private List<BoundingBox> pieces = List.of();
        private boolean granted;

        void update(Player player, boolean enabled) {
            if (!enabled || player.isDead()) {
                chunk = null;
                pieces = List.of();
                clearOmen(player);
                return;
            }
            Location location = player.getLocation();
            if (!isInChamber(location)) {
                clearOmen(player);
                return;
            }
            PotionEffect current = player.getPotionEffect(PotionEffectType.TRIAL_OMEN);
            if (current == null || (owns(current) && current.getDuration() <= CHECK_INTERVAL)) {
                granted = player.addPotionEffect(CHAMBER_OMEN);
            } else {
                granted = owns(current);
            }
        }

        private boolean isInChamber(Location location) {
            ChamberChunk current = ChamberChunk.at(location);
            if (!current.equals(chunk)) {
                if (!current.world().isChunkLoaded(current.x(), current.z())) {
                    return false;
                }
                pieces = current.chamberPieces();
                chunk = current;
            }
            int x = location.getBlockX();
            int y = location.getBlockY();
            int z = location.getBlockZ();
            // Structure piece bounds are inclusive block coordinates.
            return pieces.stream().anyMatch(box -> x >= box.getMinX() && x <= box.getMaxX()
                    && y >= box.getMinY() && y <= box.getMaxY() && z >= box.getMinZ() && z <= box.getMaxZ());
        }

        private void clearOmen(Player player) {
            if (granted && owns(player.getPotionEffect(PotionEffectType.TRIAL_OMEN))) {
                player.removePotionEffect(PotionEffectType.TRIAL_OMEN);
            }
            granted = false;
        }

        private boolean owns(PotionEffect effect) {
            return granted && effect != null && effect.getAmplifier() == CHAMBER_OMEN.getAmplifier()
                    && !effect.isInfinite() && effect.getDuration() <= EFFECT_DURATION
                    && effect.isAmbient() && !effect.hasParticles() && effect.hasIcon();
        }
    }
}
