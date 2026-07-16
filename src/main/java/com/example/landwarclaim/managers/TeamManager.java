package com.example.landwarclaim.managers;

import com.example.landwarclaim.LandWarClaim;
import com.example.landwarclaim.models.Team;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TeamManager {
    private final LandWarClaim plugin;
    private final Map<String, Team> teamsByName = new HashMap<>();
    private final Map<UUID, Team> playerTeams = new HashMap<>();
    private final Map<UUID, String> pendingInvites = new HashMap<>();

    public TeamManager(LandWarClaim plugin) {
        this.plugin = plugin;
    }

    public Team createTeam(String name, UUID leaderUuid) {
        if (teamsByName.containsKey(name.toLowerCase()) || playerTeams.containsKey(leaderUuid)) {
            return null;
        }
        Team team = new Team(name, leaderUuid);
        teamsByName.put(name.toLowerCase(), team);
        playerTeams.put(leaderUuid, team);
        return team;
    }

    public Team getTeamByName(String name) {
        return teamsByName.get(name.toLowerCase());
    }

    public Team getPlayerTeam(UUID playerUuid) {
        return playerTeams.get(playerUuid);
    }

    public void invitePlayer(UUID player, String teamName) {
        pendingInvites.put(player, teamName.toLowerCase());
    }

    public String getPendingInvite(UUID player) {
        return pendingInvites.get(player);
    }

    public void clearInvite(UUID player) {
        pendingInvites.remove(player);
    }

    public boolean joinTeam(UUID player, String teamName) {
        Team team = getTeamByName(teamName);
        if (team == null) return false;
        if (team.getMembers().size() >= plugin.getConfigManager().getTeamMaxSize()) return false;

        team.addMember(player);
        playerTeams.put(player, team);
        clearInvite(player);
        return true;
    }

    public void leaveTeam(UUID player) {
        Team team = getPlayerTeam(player);
        if (team == null) return;
        team.removeMember(player);
        playerTeams.remove(player);
        if (team.getLeader().equals(player)) {
            disband(team);
        }
    }

    public void disband(Team team) {
        for (UUID member : team.getMembers()) {
            playerTeams.remove(member);
        }
        teamsByName.remove(team.getName().toLowerCase());
    }
}