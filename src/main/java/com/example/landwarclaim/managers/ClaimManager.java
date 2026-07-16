package com.example.landwarclaim.managers;

import com.example.landwarclaim.LandWarClaim;
import com.example.landwarclaim.models.Claim;
import org.bukkit.Location;

import java.util.*;

public class ClaimManager {
    private final LandWarClaim plugin;
    // Spatial Partition Index representation: key maps "WorldName:ChunkX,ChunkZ" to claims
    private final Map<String, List<Claim>> chunkClaimsMap = new HashMap<>();
    private final List<Claim> allClaims = new ArrayList<>();

    public ClaimManager(LandWarClaim plugin) {
        this.plugin = plugin;
    }

    public boolean createClaim(String id, Location loc1, Location loc2, UUID ownerUuid, boolean isTeam) {
        Claim claim = new Claim(id, loc1.getWorld().getName(), loc1.getBlockX(), loc1.getBlockZ(), loc2.getBlockX(), loc2.getBlockZ(), ownerUuid, isTeam);

        // Overlapping verification check
        if (doesOverlap(claim)) return false;

        allClaims.add(claim);
        addClaimToChunkCache(claim);
        return true;
    }

    public Claim getClaimAt(Location loc) {
        int chunkX = loc.getBlockX() >> 4;
        int chunkZ = loc.getBlockZ() >> 4;
        String chunkKey = loc.getWorld().getName() + ":" + chunkX + "," + chunkZ;
        List<Claim> list = chunkClaimsMap.get(chunkKey);
        if (list == null) return null;

        for (Claim c : list) {
            if (c.contains(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockZ())) {
                return c;
            }
        }
        return null;
    }

    private boolean doesOverlap(Claim newClaim) {
        for (Claim c : allClaims) {
            if (!c.getWorldName().equalsIgnoreCase(newClaim.getWorldName())) continue;
            if (newClaim.getMinX() <= c.getMaxX() && newClaim.getMaxX() >= c.getMinX() &&
                newClaim.getMinZ() <= c.getMaxZ() && newClaim.getMaxZ() >= c.getMinZ()) {
                return true;
            }
        }
        return false;
    }

    private void addClaimToChunkCache(Claim claim) {
        int minChunkX = claim.getMinX() >> 4;
        int maxChunkX = claim.getMaxX() >> 4;
        int minChunkZ = claim.getMinZ() >> 4;
        int maxChunkZ = claim.getMaxZ() >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                String chunkKey = claim.getWorldName() + ":" + cx + "," + cz;
                chunkClaimsMap.computeIfAbsent(chunkKey, k -> new ArrayList<>()).add(claim);
            }
        }
    }
}