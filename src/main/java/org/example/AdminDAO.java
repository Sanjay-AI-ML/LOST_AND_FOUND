package org.example;

import org.example.dto.ItemEditRequest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminDAO {

    public boolean viewAllClaims() {

        String sql = "SELECT c.claim_id, c.item_id, i.item_name, " +
                "u.name, u.email, c.claim_reason, " +
                "c.claim_status, c.claim_date, c.reviewed_at, " +
                "reviewer.name AS reviewer_name " +
                "FROM claims c " +
                "JOIN items i ON c.item_id = i.item_id " +
                "JOIN users u ON c.user_id = u.user_id " +
                "LEFT JOIN users reviewer ON c.reviewed_by = reviewer.user_id " +
                "ORDER BY c.claim_date DESC";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n===== ALL CLAIMS =====");

            boolean found = false;

            while (rs.next()) {

                found = true;

                System.out.println("\nClaim ID: " + rs.getInt("claim_id"));
                System.out.println("Item ID: " + rs.getInt("item_id"));
                System.out.println("Item Name: " + rs.getString("item_name"));
                System.out.println("Claimed By: " + rs.getString("name"));
                System.out.println("Email: " + rs.getString("email"));
                System.out.println("Reason: " + rs.getString("claim_reason"));
                System.out.println("Status: " + rs.getString("claim_status"));
                System.out.println("Date: " + rs.getTimestamp("claim_date"));
                if (rs.getTimestamp("reviewed_at") != null) {
                    System.out.println("Reviewed At: " + rs.getTimestamp("reviewed_at"));
                    System.out.println("Reviewed By: " + (rs.getString("reviewer_name") != null ? rs.getString("reviewer_name") : "Admin"));
                }

                System.out.println("-----------------------------");
            }

            if (!found) {
                System.out.println("No claims available for review.");
                return false;
            }

            return true;

        } catch (SQLException e) {
            System.out.println("Unable to retrieve claims!");
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateClaimStatus(int claimId, String status, int adminId) {

        String getItemIdSql = "SELECT item_id FROM claims WHERE claim_id = ?";
        String updateClaim = "UPDATE claims SET claim_status = ?, reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP WHERE claim_id = ?";
        String autoRejectOthers = "UPDATE claims SET claim_status = 'REJECTED', reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP WHERE item_id = ? AND claim_id != ? AND claim_status = 'PENDING'";
        String lockItem = "SELECT status FROM items WHERE item_id = ? FOR UPDATE";
        String checkApproved = "SELECT COUNT(*) FROM claims WHERE item_id = ? AND claim_status = 'APPROVED'";

        try (Connection con = DatabaseConnection.getConnection()) {

            if (con == null) {
                System.out.println("Database connection unavailable.");
                return false;
            }

            con.setAutoCommit(false);

            try {
                // Find item_id associated with claim
                int itemId = -1;
                try (PreparedStatement ps = con.prepareStatement(getItemIdSql)) {
                    ps.setInt(1, claimId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            itemId = rs.getInt("item_id");
                        } else {
                            System.out.println("Claim ID not found.");
                            con.rollback();
                            return false;
                        }
                    }
                }

                if ("APPROVED".equalsIgnoreCase(status)) {
                    // Lock the item to prevent concurrent approval
                    try (PreparedStatement ps = con.prepareStatement(lockItem)) {
                        ps.setInt(1, itemId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next() || !"OPEN".equalsIgnoreCase(rs.getString("status"))) {
                                System.out.println("Cannot approve: The item is no longer OPEN.");
                                con.rollback();
                                return false;
                            }
                        }
                    }

                    // Check if another claim is already approved for this item
                    try (PreparedStatement ps = con.prepareStatement(checkApproved)) {
                        ps.setInt(1, itemId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next() && rs.getInt(1) > 0) {
                                System.out.println("Cannot approve: Another claim is already APPROVED for this item.");
                                con.rollback();
                                return false;
                            }
                        }
                    }

                    // Approve the selected claim
                    try (PreparedStatement ps = con.prepareStatement(updateClaim)) {
                        ps.setString(1, "APPROVED");
                        ps.setInt(2, adminId);
                        ps.setInt(3, claimId);
                        ps.executeUpdate();
                    }

                    // Automatically reject all other pending claims for this item
                    try (PreparedStatement ps = con.prepareStatement(autoRejectOthers)) {
                        ps.setInt(1, adminId);
                        ps.setInt(2, itemId);
                        ps.setInt(3, claimId);
                        int rejectedCount = ps.executeUpdate();
                        if (rejectedCount > 0) {
                            System.out.println("Automatically rejected " + rejectedCount + " other pending claim(s) for this item.");
                        }
                    }

                } else if ("REJECTED".equalsIgnoreCase(status)) {
                    // Rejecting a claim is always permitted without needing item to be open or free of approvals
                    try (PreparedStatement ps = con.prepareStatement(updateClaim)) {
                        ps.setString(1, "REJECTED");
                        ps.setInt(2, adminId);
                        ps.setInt(3, claimId);
                        ps.executeUpdate();
                    }
                } else {
                    System.out.println("Invalid status: " + status);
                    con.rollback();
                    return false;
                }

                con.commit();
                return true;

            } catch (SQLException e) {
                con.rollback();
                throw e;

            } finally {
                con.setAutoCommit(true);
            }

        } catch (SQLException e) {
            System.out.println("Unable to update claim!");
            e.printStackTrace();
            return false;
        }
    }

    public boolean markItemReturned(int claimId) {

        String sql = "UPDATE items " +
                "SET status = 'RETURNED' " +
                "WHERE item_id = (" +
                "SELECT item_id FROM claims " +
                "WHERE claim_id = ? AND claim_status = 'APPROVED') " +
                "AND status = 'OPEN'";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, claimId);

            int rowsUpdated = ps.executeUpdate();
            return rowsUpdated > 0;

        } catch (SQLException e) {
            System.out.println("Unable to mark item as returned!");
            e.printStackTrace();
            return false;
        }
    }

    public boolean closeItemReport(int itemId) {
        String sql = "UPDATE items SET status = 'CLOSED' WHERE item_id = ? AND status = 'OPEN'";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, itemId);
            int rowsUpdated = ps.executeUpdate();
            return rowsUpdated > 0;

        } catch (SQLException e) {
            System.out.println("Unable to close item report!");
            e.printStackTrace();
            return false;
        }
    }

    // --- FULL ADMIN CONTROLS (EDIT/DELETE ITEMS, USERS, CLAIMS) ---

    public boolean editItem(int itemId, ItemEditRequest req) {
        String sql = "UPDATE items SET item_name = ?, category_id = ?, description = ?, location = ?, item_type = ?, item_date = ?, status = ? WHERE item_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, req.getItemName().trim());
            ps.setInt(2, req.getCategoryId());
            ps.setString(3, req.getDescription() != null ? req.getDescription().trim() : "");
            ps.setString(4, req.getLocation().trim());
            ps.setString(5, req.getItemType().trim().toUpperCase());
            ps.setDate(6, java.sql.Date.valueOf(req.getItemDate()));
            ps.setString(7, req.getStatus().trim().toUpperCase());
            ps.setInt(8, itemId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteItem(int itemId) {
        String sql = "DELETE FROM items WHERE item_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, itemId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Map<String, Object>> getAllUsers() {
        List<Map<String, Object>> list = new ArrayList<>();
        String sql = "SELECT u.user_id, u.name, u.email, u.role, " +
                "(SELECT COUNT(*) FROM items i WHERE i.user_id = u.user_id) AS items_count, " +
                "(SELECT COUNT(*) FROM claims c WHERE c.user_id = u.user_id) AS claims_count " +
                "FROM users u ORDER BY u.user_id ASC";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> map = new HashMap<>();
                map.put("userId", rs.getInt("user_id"));
                map.put("name", rs.getString("name"));
                map.put("email", rs.getString("email"));
                map.put("role", rs.getString("role"));
                map.put("itemsCount", rs.getInt("items_count"));
                map.put("claimsCount", rs.getInt("claims_count"));
                list.add(map);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean updateUserRole(int userId, String role) {
        String sql = "UPDATE users SET role = ? WHERE user_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, role.trim().toUpperCase());
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteUser(int userId) {
        String sql = "DELETE FROM users WHERE user_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteClaim(int claimId) {
        String sql = "DELETE FROM claims WHERE claim_id = ?";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, claimId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
