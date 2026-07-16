package com.example.landclaim.storage.dao;

import com.example.landclaim.storage.StorageManager;
import com.example.landclaim.team.Team;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

public class TeamDAO {

    private final StorageManager storage;
    private final Logger logger;

    public TeamDAO(StorageManager storage, Logger logger) {
        this.storage = storage;
        this.logger = logger;
    }

    public List<Team> loadAll() {
        List<Team> teams = new ArrayList<>();
        try (var conn = storage.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name, leader FROM teams")) {
            while (rs.next()) {
                Team team = new Team(UUID.fromString(rs.getString("id")), rs.getString("name"), UUID.fromString(rs.getString("leader")));
                loadMembers(conn, team);
                teams.add(team);
            }
        } catch (SQLException e) {
            logger.severe("Failed to load teams: " + e.getMessage());
        }
        return teams;
    }

    private void loadMembers(java.sql.Connection conn, Team team) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT player FROM team_members WHERE team_id = ?")) {
            ps.setString(1, team.getId().toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) team.getMembers().add(UUID.fromString(rs.getString("player")));
            }
        }
    }

    public Team insert(String name, UUID leader) {
        UUID id = UUID.randomUUID();
        try (var conn = storage.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO teams (id, name, leader) VALUES (?,?,?)")) {
                ps.setString(1, id.toString());
                ps.setString(2, name);
                ps.setString(3, leader.toString());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement("INSERT INTO team_members (team_id, player) VALUES (?,?)")) {
                ps.setString(1, id.toString());
                ps.setString(2, leader.toString());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            logger.severe("Failed to insert team: " + e.getMessage());
        }
        return new Team(id, name, leader);
    }

    public void saveMembers(Team team) {
        try (var conn = storage.getConnection()) {
            try (PreparedStatement del = conn.prepareStatement("DELETE FROM team_members WHERE team_id = ?")) {
                del.setString(1, team.getId().toString());
                del.executeUpdate();
            }
            try (PreparedStatement ins = conn.prepareStatement("INSERT INTO team_members (team_id, player) VALUES (?,?)")) {
                for (UUID member : team.getMembers()) {
                    ins.setString(1, team.getId().toString());
                    ins.setString(2, member.toString());
                    ins.addBatch();
                }
                ins.executeBatch();
            }
        } catch (SQLException e) {
            logger.severe("Failed to save team members: " + e.getMessage());
        }
    }

    public void saveMeta(Team team) {
        try (var conn = storage.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE teams SET name = ?, leader = ? WHERE id = ?")) {
            ps.setString(1, team.getName());
            ps.setString(2, team.getLeader().toString());
            ps.setString(3, team.getId().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.severe("Failed to save team meta: " + e.getMessage());
        }
    }

    public void delete(UUID teamId) {
        try (var conn = storage.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM teams WHERE id = ?");
             PreparedStatement ps2 = conn.prepareStatement("DELETE FROM team_members WHERE team_id = ?")) {
            ps.setString(1, teamId.toString());
            ps.executeUpdate();
            ps2.setString(1, teamId.toString());
            ps2.executeUpdate();
        } catch (SQLException e) {
            logger.severe("Failed to delete team: " + e.getMessage());
        }
    }
}
