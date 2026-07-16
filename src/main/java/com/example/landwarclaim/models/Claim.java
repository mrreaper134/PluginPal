package com.example.landwarclaim.models;

import java.util.UUID;

public class Claim {
    private final String id;
    private final String worldName;
    private final int minX, minZ;
    private final int maxX, maxZ;
    private final UUID ownerId; // Team UUID or Player UUID
    private final boolean isTeamOwned;

    public Claim(String id, String worldName, int x1, int z1, int x2, int z2, UUID ownerId, boolean isTeamOwned) {
        this.id = id;
        this.worldName = worldName;
        this.minX = Math.min(x1, x2);
        this.minZ = Math.min(z1, z2);
        this.maxX = Math.max(x1, x2);
        this.maxZ = Math.max(z1, z2);
        this.ownerId = ownerId;
        this.isTeamOwned = isTeamOwned;
    }

    public boolean contains(String world, int x, int z) {
        return this.worldName.equalsIgnoreCase(world) && x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    } 

    public String getId() { return id; }
    public String getWorldName() { return worldName; }
    public int getMinX() { return minX; }
    public int getMinZ() { return minZ; }
    public int getMaxX() { return maxX; }
    public int getMaxZ() { return maxZ; }
    public UUID getOwnerId() { return ownerId; }
    public boolean isTeamOwned() { return isTeamOwned; }
}