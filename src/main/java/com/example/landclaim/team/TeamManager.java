package com.example.landclaim.team;

import com.example.landclaim.ClaimPlugin;
import com.example.landclaim.config.ConfigManager;
import com.example.landclaim.storage.dao.TeamDAO;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TeamManager {

    private final ClaimPlugin plugin;
    private final ConfigManager config;
    private final TeamDAO dao;

    private final Map<UUID, Team> teamsById = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> playerToTeam = new ConcurrentHashMap<>(); // player -> team id

    public TeamManager(ClaimPlugin plugin, TeamDAO dao) {
        this.plugin = plugin;
        this.config = plugin.getConfigManager();
        this.dao = dao;
        for (Team t : dao.loadAll()) {
            teamsById.put(t.getId(), t);
            for (UUID member : t.getMembers()) playerToTeam.put(member, t.getId());
        }
    }

    public Team createTeam(String name, UUID leader) {
        if (playerToTeam.containsKey(leader)) throw new IllegalStateException("Already in a team.");
        Team team = dao.insert(name, leader);
        teamsById.put(team.getId(), team);
        playerToTeam.put(leader, team.getId());
        return team;
    }

    public void invite(Team team, UUID target) {
        team.getInvited().add(target);
    }

    public boolean join(Team team, UUID player) {
        if (!team.getInvited().contains(player)) return false;
        if (team.getMembers().size() >= config.getTeamMaxSize()) return false; // GUI-configurable cap enforced here
        team.getMembers().add(player);
        team.getInvited().remove(player);
        playerToTeam.put(player, team.getId());
        dao.saveMembers(team);
        return true;
    }

    public void leave(Team team, UUID player) {
        team.getMembers().remove(player);
        playerToTeam.remove(player);
        if (team.isLeader(player) && !team.getMembers().isEmpty()) {
            team.setLeader(team.getMembers().iterator().next());
        }
        if (team.getMembers().isEmpty()) {
            teamsById.remove(team.getId());
            dao.delete(team.getId());
        } else {
            dao.saveMembers(team);
        }
    }

    public void kick(Team team, UUID target) {
        leave(team, target);
    }

    public void rename(Team team, String newName) {
        team.setName(newName);
        dao.saveMeta(team);
    }

    public Team getTeamOf(UUID player) {
        UUID id = playerToTeam.get(player);
        return id == null ? null : teamsById.get(id);
    }

    public Team getTeamById(UUID id) { return teamsById.get(id); }

    public Team getTeamByName(String name) {
        for (Team t : teamsById.values()) {
            if (t.getName().equalsIgnoreCase(name)) return t;
        }
        return null;
    }

    public boolean isFriendlyFireEnabled() {
        return config.getTeamFriendlyFire(); // read live from ConfigManager - no restart needed on toggle
    }

    public int getMaxTeamSize() {
        return config.getTeamMaxSize();
    }

    public Collection<Team> all() { return teamsById.values(); }
}
