package com.example.landclaim.storage.dao;

import com.example.landclaim.claim.Claim;
import com.example.landclaim.claim.TrustLevel;
import com.example.landclaim.storage.StorageManager;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Plain JDBC DAO (works against SQLite or MySQL identically - both accept standard
 * parameterized SQL). Kept deliberately storage-agnostic; StorageManager decides which
 * driver actually backs getConnection().
 */
public class ClaimDAO {

    private final StorageManager storage;
    private final Logger logger;

    public ClaimDAO(StorageManager storage, Logger logger) {
        this.storage = storage;
        this.logger = logger;
    }

    public List<Claim> loadAll() {
        List<Claim> claims = new ArrayList<>();
        String sql = "SELECT id, world, min_x, min_z, max_x, max_z, owner_player, owner_team FROM claims";
        try (var conn = storage.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String ownerPlayerStr = rs.getString("owner_player");
                String ownerTeamStr = rs.getString("owner_team");
                Claim claim = new Claim(
                        rs.getInt("id"), rs.getString("world"),
                        rs.getInt("min_x"), rs.getInt("min_z"), rs.getInt("max_x"), rs.getInt("max_z"),
                        ownerPlayerStr == null ? null : UUID.fromString(ownerPlayerStr),
                        ownerTeamStr == null ? null : UUID.fromString(ownerTeamStr)
                );
                loadTrust(conn, claim);
                claims.add(claim);
            }
        } catch (SQLException e) {
            logger.severe("Failed to load claims: " + e.getMessage());
        }
        return claims;
    }

    private void loadTrust(java.sql.Connection conn, Claim claim) throws SQLException {
        String sql = "SELECT player, trust_level FROM claim_trust WHERE claim_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, claim.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    claim.setTrust(UUID.fromString(rs.getString("player")), TrustLevel.valueOf(rs.getString("trust_level")));
                }
            }
        }
    }

    public Claim insert(String world, int minX, int minZ, int maxX, int maxZ, UUID ownerPlayer, UUID ownerTeam) {
        String sql = "INSERT INTO claims (world, min_x, min_z, max_x, max_z, owner_player, owner_team) VALUES (?,?,?,?,?,?,?)";
        try (var conn = storage.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, world);
            ps.setInt(2, minX);
            ps.setInt(3, minZ);
            ps.setInt(4, maxX);
            ps.setInt(5, maxZ);
            ps.setString(6, ownerPlayer == null ? null : ownerPlayer.toString());
            ps.setString(7, ownerTeam == null ? null : ownerTeam.toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                int id = keys.getInt(1);
                return new Claim(id, world, minX, minZ, maxX, maxZ, ownerPlayer, ownerTeam);
            }
        } catch (SQLException e) {
            logger.severe("Failed to insert claim: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public void delete(int id) {
        try (var conn = storage.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM claims WHERE id = ?");
             PreparedStatement ps2 = conn.prepareStatement("DELETE FROM claim_trust WHERE claim_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            ps2.setInt(1, id);
            ps2.executeUpdate();
        } catch (SQLException e) {
            logger.severe("Failed to delete claim: " + e.getMessage());
        }
    }

    public void updateTrust(Claim claim) {
        String delete = "DELETE FROM claim_trust WHERE claim_id = ?";
        String insert = "INSERT INTO claim_trust (claim_id, player, trust_level) VALUES (?,?,?)";
        try (var conn = storage.getConnection()) {
            try (PreparedStatement del = conn.prepareStatement(delete)) {
                del.setInt(1, claim.getId());
                del.executeUpdate();
            }
            try (PreparedStatement ins = conn.prepareStatement(insert)) {
                for (var entry : claim.getTrustMap().entrySet()) {
                    ins.setInt(1, claim.getId());
                    ins.setString(2, entry.getKey().toString());
                    ins.setString(3, entry.getValue().name());
                    ins.addBatch();
                }
                ins.executeBatch();
            }
        } catch (SQLException e) {
            logger.severe("Failed to update trust for claim " + claim.getId() + ": " + e.getMessage());
        }
    }
}
