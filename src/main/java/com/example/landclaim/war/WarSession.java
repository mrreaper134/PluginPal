package com.example.landclaim.war;

import com.example.landclaim.claim.Claim;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One instance per active/pending war. All tunable numbers (kill targets, durations, etc.)
 * are pulled from ConfigManager at the moment the session is created, so mid-war config
 * changes don't retroactively rewrite an in-progress war's terms - only future wars use
 * the new values. This snapshot also means the GUI's "live state" view can show exactly
 * what was actually agreed to when the war started.
 */
public class WarSession {

    private final UUID id = UUID.randomUUID();

    private final UUID attackerTeamId;   // may represent a lone player using a synthetic 1-member team
    private final UUID defenderTeamId;
    private final int claimId;

    private WarState state = WarState.PENDING_CONSENT;

    // Snapshotted config at declaration time
    private final WarBehaviorMode behaviorMode;
    private final int attackerKillsRequired;
    private final int defenderKillsRequired;
    private final String warCoreBlockType;
    private final boolean rollbackOnEnd;
    private final int prepareDurationMinutes;
    private final int activeDurationMinutes;

    private long prepareStartedAt;
    private long activeStartedAt;

    private final Map<UUID, Integer> attackerKillsOnDefenders = new HashMap<>();
    private final Map<UUID, Integer> defenderKillsOnAttackers = new HashMap<>();
    private int totalAttackerKills = 0;
    private int totalDefenderKills = 0;

    // Locations of blocks broken/placed during ACTIVE phase, for optional rollback
    private final Map<String, String> blockChangeLog = new HashMap<>(); // "world,x,y,z" -> pre-war material name

    public WarSession(UUID attackerTeamId, UUID defenderTeamId, int claimId,
                       WarBehaviorMode behaviorMode, int attackerKillsRequired, int defenderKillsRequired,
                       String warCoreBlockType, boolean rollbackOnEnd,
                       int prepareDurationMinutes, int activeDurationMinutes) {
        this.attackerTeamId = attackerTeamId;
        this.defenderTeamId = defenderTeamId;
        this.claimId = claimId;
        this.behaviorMode = behaviorMode;
        this.attackerKillsRequired = attackerKillsRequired;
        this.defenderKillsRequired = defenderKillsRequired;
        this.warCoreBlockType = warCoreBlockType;
        this.rollbackOnEnd = rollbackOnEnd;
        this.prepareDurationMinutes = prepareDurationMinutes;
        this.activeDurationMinutes = activeDurationMinutes;
    }

    public void recordAttackerKill(UUID attacker) {
        attackerKillsOnDefenders.merge(attacker, 1, Integer::sum);
        totalAttackerKills++;
    }

    public void recordDefenderKill(UUID defender) {
        defenderKillsOnAttackers.merge(defender, 1, Integer::sum);
        totalDefenderKills++;
    }

    public void logBlockChange(String worldXYZ, String previousMaterial) {
        blockChangeLog.putIfAbsent(worldXYZ, previousMaterial); // keep the ORIGINAL, first-seen state
    }

    public boolean attackerHasWonByKills() { return totalAttackerKills >= attackerKillsRequired; }
    public boolean defenderHasWonByKills() { return totalDefenderKills >= defenderKillsRequired; }

    public long prepareEndsAt() { return prepareStartedAt + prepareDurationMinutes * 60_000L; }
    public long activeEndsAt() { return activeStartedAt + activeDurationMinutes * 60_000L; }

    // --- getters/setters ---
    public UUID getId() { return id; }
    public UUID getAttackerTeamId() { return attackerTeamId; }
    public UUID getDefenderTeamId() { return defenderTeamId; }
    public int getClaimId() { return claimId; }
    public WarState getState() { return state; }
    public void setState(WarState state) { this.state = state; }
    public WarBehaviorMode getBehaviorMode() { return behaviorMode; }
    public int getAttackerKillsRequired() { return attackerKillsRequired; }
    public int getDefenderKillsRequired() { return defenderKillsRequired; }
    public String getWarCoreBlockType() { return warCoreBlockType; }
    public boolean isRollbackOnEnd() { return rollbackOnEnd; }
    public int getTotalAttackerKills() { return totalAttackerKills; }
    public int getTotalDefenderKills() { return totalDefenderKills; }
    public long getPrepareStartedAt() { return prepareStartedAt; }
    public void setPrepareStartedAt(long t) { this.prepareStartedAt = t; }
    public long getActiveStartedAt() { return activeStartedAt; }
    public void setActiveStartedAt(long t) { this.activeStartedAt = t; }
    public Map<String, String> getBlockChangeLog() { return blockChangeLog; }
}
