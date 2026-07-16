package com.example.landwarclaim.models;

import java.util.UUID;

public class WarSession {
    public enum State { PREPARING, ACTIVE, FINISHED }

    private final UUID attackerId;
    private final UUID defenderId;
    private final boolean teamWar;
    private final Claim contestedClaim;
    private State state;
    private int attackerKills = 0;
    private int defenderKills = 0;
    private long stateTimer;

    public WarSession(UUID attackerId, UUID defenderId, boolean teamWar, Claim contestedClaim) {
        this.attackerId = attackerId;
        this.defenderId = defenderId;
        this.teamWar = teamWar;
        this.contestedClaim = contestedClaim;
        this.state = State.PREPARING;
    }

    public UUID getAttackerId() { return attackerId; }
    public UUID getDefenderId() { return defenderId; }
    public boolean isTeamWar() { return teamWar; }
    public Claim getContestedClaim() { return contestedClaim; }
    public State getState() { return state; }
    public void setState(State state) { this.state = state; }

    public int getAttackerKills() { return attackerKills; }
    public void incrementAttackerKills() { this.attackerKills++; }

    public int getDefenderKills() { return defenderKills; }
    public void incrementDefenderKills() { this.defenderKills++; }

    public long getStateTimer() { return stateTimer; }
    public void setStateTimer(long stateTimer) { this.stateTimer = stateTimer; }
}