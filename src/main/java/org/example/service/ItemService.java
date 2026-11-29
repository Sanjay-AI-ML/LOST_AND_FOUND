package org.example.service;

import org.example.DatabaseConnection;
import org.example.Item;
import org.example.ItemDAO;
import org.example.dto.ApiResponse;
import org.example.dto.ItemReportRequest;
import org.example.dto.ItemResponse;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ItemService {

    private final ItemDAO itemDAO = new ItemDAO();

    public List<ItemResponse> getItems(String filterType) {
        List<ItemResponse> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT i.item_id, i.user_id, i.item_name, i.category_id, c.category_name, " +
                "i.description, i.location, i.item_type, i.item_date, i.status, " +
                "u.name AS user_name, " +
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

        sql.append("ORDER BY i.item_date DESC, i.item_id DESC");

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString());
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                ItemResponse res = mapItemResponse(rs);
                res.setUserName(rs.getString("user_name"));
                res.setApprovedCount(rs.getInt("approved_count"));
                list.add(res);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<ItemResponse> getUserItems(int userId) {
        List<ItemResponse> list = new ArrayList<>();
        String sql = "SELECT i.item_id, i.user_id, i.item_name, i.category_id, c.category_name, " +
                "i.description, i.location, i.item_type, i.item_date, i.status, " +
                "u.name AS user_name, " +
                "(SELECT COUNT(*) FROM claims cl WHERE cl.item_id = i.item_id AND cl.claim_status = 'APPROVED') AS approved_count " +
                "FROM items i " +
                "JOIN categories c ON i.category_id = c.category_id " +
                "JOIN users u ON i.user_id = u.user_id " +
                "WHERE i.user_id = ? " +
                "ORDER BY i.item_date DESC, i.item_id DESC";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemResponse res = mapItemResponse(rs);
                    res.setUserName(rs.getString("user_name"));
                    res.setApprovedCount(rs.getInt("approved_count"));
                    list.add(res);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public ApiResponse<Void> reportItem(int userId, ItemReportRequest req) {
        if (req.getItemName() == null || req.getItemName().trim().isEmpty()) {
            return ApiResponse.error("Item name cannot be empty.");
        }
        if (req.getLocation() == null || req.getLocation().trim().isEmpty()) {
            return ApiResponse.error("Location cannot be empty.");
        }
        if (req.getCategoryId() < 1 || req.getCategoryId() > 6) {
            return ApiResponse.error("Invalid category selected.");
        }
        if (!"LOST".equalsIgnoreCase(req.getItemType()) && !"FOUND".equalsIgnoreCase(req.getItemType())) {
            return ApiResponse.error("Item type must be LOST or FOUND.");
        }

        LocalDate date;
        try {
            if (req.getItemDate() == null || req.getItemDate().trim().isEmpty() || "today".equalsIgnoreCase(req.getItemDate())) {
                date = LocalDate.now();
            } else {
                date = LocalDate.parse(req.getItemDate().trim());
            }
        } catch (Exception e) {
            return ApiResponse.error("Invalid date format. Please use YYYY-MM-DD.");
        }

        Item item = new Item(
                userId,
                req.getItemName().trim(),
                req.getCategoryId(),
                req.getDescription() != null ? req.getDescription().trim() : "",
                req.getLocation().trim(),
                req.getItemType().toUpperCase(),
                date
        );

        boolean success = itemDAO.reportItem(item);
        if (success) {
            return ApiResponse.ok("Item reported successfully!");
        } else {
            return ApiResponse.error("Failed to report item.");
        }
    }

    public ApiResponse<Void> closeItem(int itemId, int userId, boolean isAdmin) {
        boolean success = itemDAO.closeItem(itemId, userId, isAdmin);
        if (success) {
            return ApiResponse.ok("Item report marked as resolved/closed.");
        } else {
            return ApiResponse.error("Unable to close item report. Ensure the ID is valid and currently OPEN.");
        }
    }

    public List<Map<String, Object>> getCategories() {
        List<Map<String, Object>> categories = new ArrayList<>();
        String sql = "SELECT category_id, category_name FROM categories ORDER BY category_id ASC";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> cat = new HashMap<>();
                cat.put("id", rs.getInt("category_id"));
                cat.put("name", rs.getString("category_name"));
                categories.add(cat);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return categories;
    }

    private ItemResponse mapItemResponse(ResultSet rs) throws SQLException {
        ItemResponse res = new ItemResponse();
        res.setItemId(rs.getInt("item_id"));
        res.setUserId(rs.getInt("user_id"));
        res.setItemName(rs.getString("item_name"));
        res.setCategoryId(rs.getInt("category_id"));
        res.setCategoryName(rs.getString("category_name"));
        res.setDescription(rs.getString("description"));
        res.setLocation(rs.getString("location"));
        res.setItemType(rs.getString("item_type"));
        res.setItemDate(rs.getString("item_date"));
        res.setStatus(rs.getString("status"));
        return res;
    }
}
