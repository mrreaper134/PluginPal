package com.example.landwarclaim.models;

import java.util.HashSet;
import java.util.UUID;

public class Team {
    private final String name;
    private final UUID leader;
    private final HashSet<UUID> members;

    public Team(String name, UUID leader) {
        this.name = name;
        this.leader = leader;
        this.members = new HashSet<>();
        this.members.add(leader);
    }

    public String getName() {
        return name;
    }

    public UUID getLeader() {
        return leader;
    }

    public HashSet<UUID> getMembers() {
        return members;
    }

    public boolean addMember(UUID uuid) {
        return members.add(uuid);
    }

    public boolean removeMember(UUID uuid) {
        return members.remove(uuid);
    }
}