
package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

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
                System.out.println("No claims found.");
            }
            return found;

        } catch (SQLException e) {
            System.out.println("Unable to retrieve claims!");
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateClaimStatus(int claimId, String status, int adminId) {

        String findClaim = "SELECT item_id, claim_status FROM claims WHERE claim_id = ?";
        String lockItem = "SELECT status FROM items WHERE item_id = ? FOR UPDATE";
        String checkApproved = "SELECT COUNT(*) FROM claims WHERE item_id = ? AND claim_status = 'APPROVED'";
        String updateClaim = "UPDATE claims SET claim_status = ?, reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP WHERE claim_id = ?";
        String autoRejectOthers = "UPDATE claims SET claim_status = 'REJECTED', reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP WHERE item_id = ? AND claim_id != ? AND claim_status = 'PENDING'";

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {
                int itemId;
                String currentClaimStatus;

                // 1. Find the claim
                try (PreparedStatement ps = con.prepareStatement(findClaim)) {
                    ps.setInt(1, claimId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            System.out.println("Claim ID " + claimId + " not found.");
                            con.rollback();
                            return false;
                        }
                        itemId = rs.getInt("item_id");
                        currentClaimStatus = rs.getString("claim_status");
                    }
                }

                if (!"PENDING".equalsIgnoreCase(currentClaimStatus)) {
                    System.out.println("Claim ID " + claimId + " is already " + currentClaimStatus + " and cannot be updated.");
                    con.rollback();
                    return false;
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
}
