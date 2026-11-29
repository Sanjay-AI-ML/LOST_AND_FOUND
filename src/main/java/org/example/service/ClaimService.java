package org.example.service;

import org.example.AdminDAO;
import org.example.Claim;
import org.example.ClaimDAO;
import org.example.DatabaseConnection;
import org.example.dto.ApiResponse;
import org.example.dto.ClaimRequest;
import org.example.dto.ClaimResponse;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ClaimService {

    private final ClaimDAO claimDAO = new ClaimDAO();
    private final AdminDAO adminDAO = new AdminDAO();

    public ApiResponse<Void> submitClaim(int userId, ClaimRequest req) {
        if (req.getClaimReason() == null || req.getClaimReason().trim().isEmpty()) {
            return ApiResponse.error("Proof / reason for claim cannot be empty.");
        }

        Claim claim = new Claim(req.getItemId(), userId, req.getClaimReason().trim());
        boolean success = claimDAO.submitClaim(claim);

        if (success) {
            return ApiResponse.ok("Claim submitted successfully! An administrator will review your claim.");
        } else {
            return ApiResponse.error("Unable to submit claim. Ensure the item is FOUND, OPEN, not reported by you, and you haven't claimed it yet.");
        }
    }

    public List<ClaimResponse> getUserClaims(int userId) {
        List<ClaimResponse> list = new ArrayList<>();
        String sql = "SELECT c.claim_id, c.item_id, i.item_name, c.user_id, " +
                "u.name AS user_name, u.email AS user_email, c.claim_reason, " +
                "c.claim_status, c.claim_date, c.reviewed_by, c.reviewed_at, " +
                "reviewer.name AS reviewer_name " +
                "FROM claims c " +
                "JOIN items i ON c.item_id = i.item_id " +
                "JOIN users u ON c.user_id = u.user_id " +
                "LEFT JOIN users reviewer ON c.reviewed_by = reviewer.user_id " +
                "WHERE c.user_id = ? " +
                "ORDER BY c.claim_date DESC";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapClaimResponse(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<ClaimResponse> getAllClaims() {
        List<ClaimResponse> list = new ArrayList<>();
        String sql = "SELECT c.claim_id, c.item_id, i.item_name, c.user_id, " +
                "u.name AS user_name, u.email AS user_email, c.claim_reason, " +
                "c.claim_status, c.claim_date, c.reviewed_by, c.reviewed_at, " +
                "reviewer.name AS reviewer_name " +
                "FROM claims c " +
                "JOIN items i ON c.item_id = i.item_id " +
                "JOIN users u ON c.user_id = u.user_id " +
                "LEFT JOIN users reviewer ON c.reviewed_by = reviewer.user_id " +
                "ORDER BY c.claim_date DESC";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapClaimResponse(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public ApiResponse<Void> updateClaimStatus(int claimId, String status, int adminId) {
        if (!"APPROVED".equalsIgnoreCase(status) && !"REJECTED".equalsIgnoreCase(status)) {
            return ApiResponse.error("Invalid claim status. Must be APPROVED or REJECTED.");
        }

        boolean success = adminDAO.updateClaimStatus(claimId, status.toUpperCase(), adminId);
        if (success) {
            return ApiResponse.ok("Claim status updated to " + status.toUpperCase() + " successfully!");
        } else {
            return ApiResponse.error("Failed to update claim. Ensure the claim is PENDING and the item is OPEN.");
        }
    }

    public ApiResponse<Void> markItemReturned(int claimId) {
        boolean success = adminDAO.markItemReturned(claimId);
        if (success) {
            return ApiResponse.ok("Item successfully marked as RETURNED!");
        } else {
            return ApiResponse.error("Unable to mark item as returned. Ensure the claim is APPROVED and item status is OPEN.");
        }
    }

    public Map<String, Object> getPortalStats() {
        Map<String, Object> stats = new HashMap<>();
        try (Connection con = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM items")) {
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) stats.put("totalItems", rs.getInt(1));
                }
            }
            try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM items WHERE status = 'OPEN'")) {
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) stats.put("openItems", rs.getInt(1));
                }
            }
            try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM claims WHERE claim_status = 'PENDING'")) {
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) stats.put("pendingClaims", rs.getInt(1));
                }
            }
            try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM items WHERE status = 'RETURNED' OR status = 'CLOSED'")) {
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) stats.put("resolvedItems", rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return stats;
    }

    private ClaimResponse mapClaimResponse(ResultSet rs) throws SQLException {
        ClaimResponse res = new ClaimResponse();
        res.setClaimId(rs.getInt("claim_id"));
        res.setItemId(rs.getInt("item_id"));
        res.setItemName(rs.getString("item_name"));
        res.setUserId(rs.getInt("user_id"));
        res.setUserName(rs.getString("user_name"));
        res.setUserEmail(rs.getString("user_email"));
        res.setClaimReason(rs.getString("claim_reason"));
        res.setClaimStatus(rs.getString("claim_status"));
        res.setClaimDate(rs.getString("claim_date"));
        res.setReviewedBy((Integer) rs.getObject("reviewed_by"));
        res.setReviewerName(rs.getString("reviewer_name"));
        res.setReviewedAt(rs.getString("reviewed_at"));
        return res;
    }
}
