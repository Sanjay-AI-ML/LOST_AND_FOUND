
package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

public class ClaimDAO {

    public boolean submitClaim(Claim claim) {
        if (claim == null) {
            System.out.println("Invalid claim data.");
            return false;
        }

        if (claim.getClaimReason() == null || claim.getClaimReason().trim().isEmpty()) {
            System.out.println("Claim reason cannot be empty.");
            return false;
        }

        // First verify item details to give clear feedback
        String checkItemSql = "SELECT user_id, item_type, status FROM items WHERE item_id = ?";
        String checkApprovedSql = "SELECT COUNT(*) FROM claims WHERE item_id = ? AND claim_status = 'APPROVED'";
        String insertClaimSql = "INSERT INTO claims (item_id, user_id, claim_reason) VALUES (?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection()) {
            // Check item existence and type
            try (PreparedStatement psCheck = con.prepareStatement(checkItemSql)) {
                psCheck.setInt(1, claim.getItemId());
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("Error: Item ID " + claim.getItemId() + " does not exist.");
                        return false;
                    }

                    int ownerId = rs.getInt("user_id");
                    String itemType = rs.getString("item_type");
                    String status = rs.getString("status");

                    if (!"OPEN".equalsIgnoreCase(status)) {
                        System.out.println("Error: Item is no longer open (status: " + status + ").");
                        return false;
                    }

                    if (!"FOUND".equalsIgnoreCase(itemType)) {
                        System.out.println("Error: You can only claim items that have been reported as 'FOUND'.");
                        return false;
                    }

                    if (ownerId == claim.getUserId()) {
                        System.out.println("Error: You cannot claim an item that you reported finding!");
                        return false;
                    }
                }
            }

            // Check if claim already approved for this item
            try (PreparedStatement psApproved = con.prepareStatement(checkApprovedSql)) {
                psApproved.setInt(1, claim.getItemId());
                try (ResultSet rs = psApproved.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        System.out.println("Error: A claim for this item has already been approved.");
                        return false;
                    }
                }
            }

            // Insert claim
            try (PreparedStatement psInsert = con.prepareStatement(insertClaimSql)) {
                psInsert.setInt(1, claim.getItemId());
                psInsert.setInt(2, claim.getUserId());
                psInsert.setString(3, claim.getClaimReason().trim());

                int rows = psInsert.executeUpdate();
                return rows > 0;
            } catch (SQLIntegrityConstraintViolationException e) {
                System.out.println("Error: You have already submitted a claim for this item.");
                return false;
            }

        } catch (SQLException e) {
            System.out.println("Claim submission failed due to a database error!");
            e.printStackTrace();
            return false;
        }
    }

    public void viewUserClaims(int userId) {
        String sql = "SELECT c.claim_id, c.item_id, i.item_name, c.claim_reason, " +
                "c.claim_status, c.claim_date, c.reviewed_at " +
                "FROM claims c " +
                "JOIN items i ON c.item_id = i.item_id " +
                "WHERE c.user_id = ? " +
                "ORDER BY c.claim_date DESC";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\n===== MY CLAIMS =====");

                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.println("\nClaim ID: " + rs.getInt("claim_id"));
                    System.out.println("Item ID: " + rs.getInt("item_id"));
                    System.out.println("Item Name: " + rs.getString("item_name"));
                    System.out.println("Reason: " + rs.getString("claim_reason"));
                    System.out.println("Status: " + rs.getString("claim_status"));
                    System.out.println("Submitted At: " + rs.getTimestamp("claim_date"));
                    java.sql.Timestamp reviewedAt = rs.getTimestamp("reviewed_at");
                    if (reviewedAt != null) {
                        System.out.println("Reviewed At: " + reviewedAt);
                    }
                    System.out.println("-----------------------------");
                }

                if (!found) {
                    System.out.println("You have not submitted any claims.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Unable to retrieve your claims!");
            e.printStackTrace();
        }
    }
}
