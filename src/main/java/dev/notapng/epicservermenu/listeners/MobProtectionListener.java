package dev.notapng.epicservermenu.listeners;

import dev.notapng.epicservermenu.features.Feature;
import dev.notapng.epicservermenu.features.FeatureManager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.LargeFireball;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Wither;
import org.bukkit.entity.WitherSkull;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;

public final class MobProtectionListener implements Listener {

    private final FeatureManager features;

    public MobProtectionListener(FeatureManager features) {
        this.features = features;
    }

    @EventHandler(ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getEntity() instanceof Phantom && features.isEnabled(Feature.NO_PHANTOMS)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrime(ExplosionPrimeEvent event) {
        if (protectedFeature(event.getEntity()) != null) {
            event.setFire(false);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        if (protectedFeature(event.getEntity()) != null) {
            event.blockList().clear();
            event.setYield(0);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onChangeBlock(EntityChangeBlockEvent event) {
        if (protectedFeature(event.getEntity()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        if (protectedFeature(event.getIgnitingEntity()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (blocksDamage(event.getDamager())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCombust(EntityCombustByEntityEvent event) {
        if (blocksDamage(event.getCombuster())) {
            event.setCancelled(true);
        }
    }

    private boolean blocksDamage(Entity source) {
        Feature feature = protectedFeature(source);
        return feature != null && !features.isMobDamageEnabled(feature);
    }

    private Feature protectedFeature(Entity entity) {
        Feature feature = switch (entity) {
            case Wither ignored -> Feature.NO_WITHER_GRIEF;
            case WitherSkull ignored -> Feature.NO_WITHER_GRIEF;
            case Ghast ignored -> Feature.NO_GHAST_GRIEF;
            // Includes reflected Ghast fireballs, whose shooter may now be a player.
            case LargeFireball ignored -> Feature.NO_GHAST_GRIEF;
            case null, default -> null;
        };
        return feature != null && features.isEnabled(feature) ? feature : null;
    }
}
