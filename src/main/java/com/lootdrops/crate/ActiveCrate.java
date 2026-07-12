package com.lootdrops.crate;

import org.bukkit.Location;

import java.util.UUID;

/**
 * Represents a crate that is currently placed somewhere in the world.
 */
public class ActiveCrate {

    private final UUID uniqueId;
    private final String crateTypeId;
    private final Location location;
    private final long spawnedAtMillis;

    public ActiveCrate(UUID uniqueId, String crateTypeId, Location location, long spawnedAtMillis) {
        this.uniqueId = uniqueId;
        this.crateTypeId = crateTypeId;
        this.location = location;
        this.spawnedAtMillis = spawnedAtMillis;
    }

    public UUID getUniqueId() {
        return uniqueId;
    }

    public String getCrateTypeId() {
        return crateTypeId;
    }

    public Location getLocation() {
        return location;
    }

    public long getSpawnedAtMillis() {
        return spawnedAtMillis;
    }

    public boolean isExpired(int lifetimeMinutes) {
        if (lifetimeMinutes <= 0) return false;
        long lifetimeMillis = lifetimeMinutes * 60_000L;
        return System.currentTimeMillis() - spawnedAtMillis >= lifetimeMillis;
    }

    /** Stable string key for map storage, based on block coordinates. */
    public static String keyFor(Location loc) {
        return loc.getWorld().getName() + ";" + loc.getBlockX() + ";" + loc.getBlockY() + ";" + loc.getBlockZ();
    }

    public String key() {
        return keyFor(location);
    }
}
