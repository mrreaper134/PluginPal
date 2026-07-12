package com.customboss.boss;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which live entities are custom bosses, and how much damage each
 * player has contributed to each boss instance (used for loot/economy split).
 */
public class ActiveBossTracker {

    private final Map<UUID, String> entityToBossId = new ConcurrentHashMap<>();
    private final Map<UUID, Map<UUID, Double>> damageMap = new ConcurrentHashMap<>();

    public void register(UUID entityUUID, String bossId) {
        entityToBossId.put(entityUUID, bossId);
        damageMap.put(entityUUID, new HashMap<>());
    }

    public void unregister(UUID entityUUID) {
        entityToBossId.remove(entityUUID);
        damageMap.remove(entityUUID);
    }

    public boolean isTrackedBoss(UUID entityUUID) {
        return entityToBossId.containsKey(entityUUID);
    }

    public String getBossId(UUID entityUUID) {
        return entityToBossId.get(entityUUID);
    }

    public void addDamage(UUID entityUUID, UUID playerUUID, double amount) {
        if (amount <= 0) return;
        Map<UUID, Double> map = damageMap.computeIfAbsent(entityUUID, k -> new HashMap<>());
        map.merge(playerUUID, amount, Double::sum);
    }

    public Map<UUID, Double> getDamageMap(UUID entityUUID) {
        return damageMap.getOrDefault(entityUUID, new HashMap<>());
    }
}
