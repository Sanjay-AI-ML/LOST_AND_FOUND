package org.example.controller;

import jakarta.servlet.http.HttpSession;
import org.example.AdminDAO;
import org.example.User;
import org.example.dto.ApiResponse;
import org.example.dto.ItemEditRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminDAO adminDAO = new AdminDAO();

    private boolean isNotAdmin(HttpSession session) {
        User user = (User) session.getAttribute("user");
        return user == null || !"ADMIN".equalsIgnoreCase(user.getRole());
    }

    // --- USER MANAGEMENT ---

    @GetMapping("/users")
    public ApiResponse<List<Map<String, Object>>> getAllUsers(HttpSession session) {
        if (isNotAdmin(session)) {
            return ApiResponse.error("Admin privileges required.");
        }
        List<Map<String, Object>> users = adminDAO.getAllUsers();
        return ApiResponse.ok("Success", users);
    }

    @PutMapping("/users/{id}/role")
    public ApiResponse<Void> updateUserRole(
            @PathVariable("id") int userId,
            @RequestBody Map<String, String> body,
            HttpSession session) {
        if (isNotAdmin(session)) {
            return ApiResponse.error("Admin privileges required.");
        }
        String role = body.get("role");
        if (role == null || (!"ADMIN".equalsIgnoreCase(role) && !"STUDENT".equalsIgnoreCase(role))) {
            return ApiResponse.error("Role must be STUDENT or ADMIN.");
        }
        boolean ok = adminDAO.updateUserRole(userId, role);
        return ok ? ApiResponse.ok("User role updated successfully.") : ApiResponse.error("Failed to update role.");
    }

    @DeleteMapping("/users/{id}")
    public ApiResponse<Void> deleteUser(@PathVariable("id") int userId, HttpSession session) {
        if (isNotAdmin(session)) {
            return ApiResponse.error("Admin privileges required.");
        }
        User currentUser = (User) session.getAttribute("user");
        if (currentUser.getUserId() == userId) {
            return ApiResponse.error("You cannot delete your own admin account.");
        }
        boolean ok = adminDAO.deleteUser(userId);
        return ok ? ApiResponse.ok("User deleted successfully.") : ApiResponse.error("Failed to delete user.");
    }

    // --- ITEM MANAGEMENT ---

    @PutMapping("/items/{id}")
    public ApiResponse<Void> editItem(
            @PathVariable("id") int itemId,
            @RequestBody ItemEditRequest req,
            HttpSession session) {
        if (isNotAdmin(session)) {
            return ApiResponse.error("Admin privileges required.");
        }
        if (req.getItemName() == null || req.getItemName().trim().isEmpty()) {
            return ApiResponse.error("Item name cannot be empty.");
        }
        if (req.getLocation() == null || req.getLocation().trim().isEmpty()) {
            return ApiResponse.error("Location cannot be empty.");
        }
        if (req.getItemDate() == null || req.getItemDate().trim().isEmpty()) {
            return ApiResponse.error("Date cannot be empty.");
        }
        if (req.getCategoryId() < 1 || req.getCategoryId() > 6) {
            return ApiResponse.error("Invalid category.");
        }

        boolean ok = adminDAO.editItem(itemId, req);
        return ok ? ApiResponse.ok("Item updated successfully.") : ApiResponse.error("Failed to update item.");
    }

    @DeleteMapping("/items/{id}")
    public ApiResponse<Void> deleteItem(@PathVariable("id") int itemId, HttpSession session) {
        if (isNotAdmin(session)) {
            return ApiResponse.error("Admin privileges required.");
        }
        boolean ok = adminDAO.deleteItem(itemId);
        return ok ? ApiResponse.ok("Item deleted successfully.") : ApiResponse.error("Failed to delete item.");
    }

    // --- CLAIM MANAGEMENT ---

    @DeleteMapping("/claims/{id}")
    public ApiResponse<Void> deleteClaim(@PathVariable("id") int claimId, HttpSession session) {
        if (isNotAdmin(session)) {
            return ApiResponse.error("Admin privileges required.");
        }
        boolean ok = adminDAO.deleteClaim(claimId);
        return ok ? ApiResponse.ok("Claim deleted successfully.") : ApiResponse.error("Failed to delete claim.");
    }
}
