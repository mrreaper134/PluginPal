package com.example.landclaim.claim;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.storage.dao.ClaimDAO;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Spatial index design:
 * Claims are bucketed by 16x16 chunk key ("world,chunkX,chunkZ" -> set of claim ids that
 * overlap that chunk). Movement checks only ever touch the bucket for the chunk the player
 * is currently standing in (O(1) average, worst case = number of overlapping claims in one
 * chunk, which is normally 0-1), instead of iterating every claim on the server per move event.
 */
public class ClaimManager {

    private final ClaimPlugin plugin;
    private final ClaimDAO dao;

    private final Map<Integer, Claim> claimsById = new ConcurrentHashMap<>();
    private final Map<String, Set<Integer>> chunkIndex = new ConcurrentHashMap<>();

    public ClaimManager(ClaimPlugin plugin, ClaimDAO dao) {
        this.plugin = plugin;
        this.dao = dao;
        for (Claim c : dao.loadAll()) {
            claimsById.put(c.getId(), c);
            indexClaim(c);
        }
    }

    private String chunkKey(String world, int chunkX, int chunkZ) {
        return world + "," + chunkX + "," + chunkZ;
    }

    private void indexClaim(Claim c) {
        int minChunkX = c.getMinX() >> 4, maxChunkX = c.getMaxX() >> 4;
        int minChunkZ = c.getMinZ() >> 4, maxChunkZ = c.getMaxZ() >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                chunkIndex.computeIfAbsent(chunkKey(c.getWorld(), cx, cz), k -> ConcurrentHashMap.newKeySet())
                        .add(c.getId());
            }
        }
    }

    private void unindexClaim(Claim c) {
        int minChunkX = c.getMinX() >> 4, maxChunkX = c.getMaxX() >> 4;
        int minChunkZ = c.getMinZ() >> 4, maxChunkZ = c.getMaxZ() >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                Set<Integer> bucket = chunkIndex.get(chunkKey(c.getWorld(), cx, cz));
                if (bucket != null) bucket.remove(c.getId());
            }
        }
    }

    /** Hot path - called from PlayerMoveEvent / block-break checks. Only scans the local chunk bucket. */
    public Claim getClaimAt(String world, int x, int z) {
        Set<Integer> bucket = chunkIndex.get(chunkKey(world, x >> 4, z >> 4));
        if (bucket == null || bucket.isEmpty()) return null;
        for (int id : bucket) {
            Claim c = claimsById.get(id);
            if (c != null && c.contains(world, x, z)) return c;
        }
        return null;
    }

    public boolean overlapsExisting(String world, int minX, int minZ, int maxX, int maxZ) {
        int minChunkX = minX >> 4, maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4, maxChunkZ = maxZ >> 4;
        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                Set<Integer> bucket = chunkIndex.get(chunkKey(world, cx, cz));
                if (bucket == null) continue;
                for (int id : bucket) {
                    Claim c = claimsById.get(id);
                    if (c == null) continue;
                    boolean overlap = !(maxX < c.getMinX() || minX > c.getMaxX()
                            || maxZ < c.getMinZ() || minZ > c.getMaxZ());
                    if (overlap) return true;
                }
            }
        }
        return false;
    }

    public Claim createClaim(String world, int minX, int minZ, int maxX, int maxZ, UUID ownerPlayer, UUID ownerTeam) {
        Claim claim = dao.insert(world, minX, minZ, maxX, maxZ, ownerPlayer, ownerTeam);
        claimsById.put(claim.getId(), claim);
        indexClaim(claim);
        return claim;
    }

    public void deleteClaim(Claim claim) {
        dao.delete(claim.getId());
        claimsById.remove(claim.getId());
        unindexClaim(claim);
    }

    public void saveTrust(Claim claim) {
        dao.updateTrust(claim);
    }

    public Collection<Claim> getClaimsOwnedByPlayer(UUID player) {
        List<Claim> out = new ArrayList<>();
        for (Claim c : claimsById.values()) {
            if (player.equals(c.getOwnerPlayer())) out.add(c);
        }
        return out;
    }

    public Collection<Claim> getClaimsOwnedByTeam(UUID teamId) {
        List<Claim> out = new ArrayList<>();
        for (Claim c : claimsById.values()) {
            if (teamId.equals(c.getOwnerTeam())) out.add(c);
        }
        return out;
    }

    public Collection<Claim> all() {
        return claimsById.values();
    }
}
