package com.example.landclaim.team;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public class Team {

    private final UUID id;
    private String name;
    private UUID leader;
    private final Set<UUID> members = new LinkedHashSet<>(); // includes the leader
    private final Set<UUID> invited = new LinkedHashSet<>();

    public Team(UUID id, String name, UUID leader) {
        this.id = id;
        this.name = name;
        this.leader = leader;
        this.members.add(leader);
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public UUID getLeader() { return leader; }
    public void setLeader(UUID leader) { this.leader = leader; }
    public Set<UUID> getMembers() { return members; }
    public Set<UUID> getInvited() { return invited; }
    public boolean isMember(UUID player) { return members.contains(player); }
    public boolean isLeader(UUID player) { return leader.equals(player); }
}
