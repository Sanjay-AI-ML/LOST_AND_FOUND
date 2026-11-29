
package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ItemDAO {

    public boolean reportItem(Item item) {
        if (item == null) {
            System.out.println("Invalid item data.");
            return false;
        }

        if (item.getItemName() == null || item.getItemName().trim().isEmpty()) {
            System.out.println("Item name cannot be empty.");
            return false;
        }

        if (item.getLocation() == null || item.getLocation().trim().isEmpty()) {
            System.out.println("Location cannot be empty.");
            return false;
        }

        if (item.getCategoryId() < 1 || item.getCategoryId() > 6) {
            System.out.println("Invalid category ID! Must be between 1 and 6.");
            return false;
        }

        String sql = "INSERT INTO items " +
                "(user_id, item_name, category_id, description, location, item_type, item_date) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, item.getUserId());
            ps.setString(2, item.getItemName().trim());
            ps.setInt(3, item.getCategoryId());
            ps.setString(4, item.getDescription() != null ? item.getDescription().trim() : "");
            ps.setString(5, item.getLocation().trim());
            ps.setString(6, item.getItemType());
            ps.setDate(7, java.sql.Date.valueOf(item.getItemDate()));

            int rows = ps.executeUpdate();
            return rows > 0;

        } catch (SQLException e) {
            System.out.println("Item report failed due to database error!");
            e.printStackTrace();
            return false;
        }
    }

    public void viewItems() {
        viewItems("ALL");
    }

    public void viewItems(String filterType) {
        StringBuilder sql = new StringBuilder(
                "SELECT i.item_id, i.item_name, c.category_name, " +
                "i.description, i.location, i.item_type, i.item_date, " +
                "u.name, " +
                "(SELECT COUNT(*) FROM claims cl WHERE cl.item_id = i.item_id AND cl.claim_status = 'APPROVED') AS approved_count " +
                "FROM items i " +
                "JOIN categories c ON i.category_id = c.category_id " +
                "JOIN users u ON i.user_id = u.user_id " +
                "WHERE i.status = 'OPEN' "
        );

        if ("LOST".equalsIgnoreCase(filterType)) {
            sql.append("AND i.item_type = 'LOST' ");
        } else if ("FOUND".equalsIgnoreCase(filterType)) {
            sql.append("AND i.item_type = 'FOUND' ");
        }

        sql.append("ORDER BY i.item_date DESC");

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString());
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n===== AVAILABLE ITEM REPORTS (" + filterType.toUpperCase() + ") =====");

            boolean found = false;

            while (rs.next()) {
                found = true;
                int approvedCount = rs.getInt("approved_count");
                String claimTag = "";
                if ("FOUND".equalsIgnoreCase(rs.getString("item_type")) && approvedCount > 0) {
                    claimTag = " [CLAIM APPROVED - PENDING HANDOVER]";
                }

                System.out.println("\nItem ID: " + rs.getInt("item_id") + claimTag);
                System.out.println("Item Name: " + rs.getString("item_name"));
                System.out.println("Category: " + rs.getString("category_name"));
                System.out.println("Description: " + rs.getString("description"));
                System.out.println("Location: " + rs.getString("location"));
                System.out.println("Type: " + rs.getString("item_type"));
                System.out.println("Date: " + rs.getDate("item_date"));
                System.out.println("Reported By: " + rs.getString("name"));
                System.out.println("-----------------------------");
            }

            if (!found) {
                System.out.println("No item reports available.");
            }

        } catch (SQLException e) {
            System.out.println("Unable to retrieve item reports!");
            e.printStackTrace();
        }
    }

    public void viewUserItems(int userId) {
        String sql = "SELECT i.item_id, i.item_name, c.category_name, " +
                "i.description, i.location, i.item_type, i.item_date, i.status " +
                "FROM items i " +
                "JOIN categories c ON i.category_id = c.category_id " +
                "WHERE i.user_id = ? " +
                "ORDER BY i.item_date DESC";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\n===== MY REPORTED ITEMS =====");

                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.println("\nItem ID: " + rs.getInt("item_id"));
                    System.out.println("Item Name: " + rs.getString("item_name"));
                    System.out.println("Category: " + rs.getString("category_name"));
                    System.out.println("Description: " + rs.getString("description"));
                    System.out.println("Location: " + rs.getString("location"));
                    System.out.println("Type: " + rs.getString("item_type"));
                    System.out.println("Date: " + rs.getDate("item_date"));
                    System.out.println("Status: " + rs.getString("status"));
                    System.out.println("-----------------------------");
                }

                if (!found) {
                    System.out.println("You have not reported any items.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Unable to retrieve your reported items!");
            e.printStackTrace();
        }
    }

    public boolean closeItem(int itemId, int userId, boolean isAdmin) {
        String sql;
        if (isAdmin) {
            sql = "UPDATE items SET status = 'CLOSED' WHERE item_id = ? AND status = 'OPEN'";
        } else {
            sql = "UPDATE items SET status = 'CLOSED' WHERE item_id = ? AND user_id = ? AND status = 'OPEN'";
        }

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, itemId);
            if (!isAdmin) {
                ps.setInt(2, userId);
            }

            int rows = ps.executeUpdate();
            return rows > 0;

        } catch (SQLException e) {
            System.out.println("Failed to close item report!");
            e.printStackTrace();
            return false;
        }
    }
}
