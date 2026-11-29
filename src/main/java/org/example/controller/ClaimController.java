package org.example.controller;

import jakarta.servlet.http.HttpSession;
import org.example.User;
import org.example.dto.ApiResponse;
import org.example.dto.ClaimRequest;
import org.example.dto.ClaimResponse;
import org.example.dto.ClaimStatusRequest;
import org.example.service.ClaimService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @PostMapping
    public ApiResponse<Void> submitClaim(@RequestBody ClaimRequest req, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ApiResponse.error("Please login to claim an item.");
        }
        return claimService.submitClaim(user.getUserId(), req);
    }

    @GetMapping("/my")
    public ApiResponse<List<ClaimResponse>> getMyClaims(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ApiResponse.error("Please login to view your claims.");
        }
        List<ClaimResponse> myClaims = claimService.getUserClaims(user.getUserId());
        return ApiResponse.ok("Success", myClaims);
    }

    @GetMapping("/all")
    public ApiResponse<List<ClaimResponse>> getAllClaims(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            return ApiResponse.error("Access denied. Admin privileges required.");
        }
        List<ClaimResponse> allClaims = claimService.getAllClaims();
        return ApiResponse.ok("Success", allClaims);
    }

    @PutMapping("/{id}/status")
    public ApiResponse<Void> updateClaimStatus(
            @PathVariable("id") int claimId,
            @RequestBody ClaimStatusRequest req,
            HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            return ApiResponse.error("Access denied. Admin privileges required.");
        }
        return claimService.updateClaimStatus(claimId, req.getStatus(), user.getUserId());
    }

    @PutMapping("/{id}/return")
    public ApiResponse<Void> markItemReturned(@PathVariable("id") int claimId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            return ApiResponse.error("Access denied. Admin privileges required.");
        }
        return claimService.markItemReturned(claimId);
    }

    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        return claimService.getPortalStats();
    }
}
