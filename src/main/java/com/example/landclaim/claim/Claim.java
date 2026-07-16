package com.example.landclaim.claim;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class Claim {

    private final int id;
    private final String world;
    private int minX, minZ, maxX, maxZ;

    // A claim is owned either by a player OR a team (never both).
    private UUID ownerPlayer; // null if team-owned
    private UUID ownerTeam;   // null if player-owned

    private final Map<UUID, TrustLevel> trust = new HashMap<>();

    // Set by WarManager while a war targeting this claim is ACTIVE; null otherwise.
    private transient UUID activeWarId;

    public Claim(int id, String world, int minX, int minZ, int maxX, int maxZ, UUID ownerPlayer, UUID ownerTeam) {
        this.id = id;
        this.world = world;
        this.minX = Math.min(minX, maxX);
        this.maxX = Math.max(minX, maxX);
        this.minZ = Math.min(minZ, maxZ);
        this.maxZ = Math.max(minZ, maxZ);
        this.ownerPlayer = ownerPlayer;
        this.ownerTeam = ownerTeam;
    }

    public boolean contains(String world, int x, int z) {
        return this.world.equals(world) && x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    public long area() {
        return (long) (maxX - minX + 1) * (maxZ - minZ + 1);
    }

    public TrustLevel getTrust(UUID player) {
        return trust.getOrDefault(player, TrustLevel.NONE);
    }

    public void setTrust(UUID player, TrustLevel level) {
        if (level == TrustLevel.NONE) trust.remove(player);
        else trust.put(player, level);
    }

    // --- getters/setters ---
    public int getId() { return id; }
    public String getWorld() { return world; }
    public int getMinX() { return minX; }
    public int getMinZ() { return minZ; }
    public int getMaxX() { return maxX; }
    public int getMaxZ() { return maxZ; }
    public UUID getOwnerPlayer() { return ownerPlayer; }
    public UUID getOwnerTeam() { return ownerTeam; }
    public boolean isTeamOwned() { return ownerTeam != null; }
    public UUID getActiveWarId() { return activeWarId; }
    public void setActiveWarId(UUID warId) { this.activeWarId = warId; }
    public Map<UUID, TrustLevel> getTrustMap() { return trust; }
}
