package org.example.controller;

import jakarta.servlet.http.HttpSession;
import org.example.User;
import org.example.dto.ApiResponse;
import org.example.dto.ItemReportRequest;
import org.example.dto.ItemResponse;
import org.example.service.ItemService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping
    public List<ItemResponse> getItems(@RequestParam(defaultValue = "ALL") String filterType) {
        return itemService.getItems(filterType);
    }

    @GetMapping("/my")
    public ApiResponse<List<ItemResponse>> getMyItems(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ApiResponse.error("Please login to view your reported items.");
        }
        List<ItemResponse> myItems = itemService.getUserItems(user.getUserId());
        return ApiResponse.ok("Success", myItems);
    }

    @PostMapping
    public ApiResponse<Void> reportItem(@RequestBody ItemReportRequest req, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ApiResponse.error("Please login to report an item.");
        }
        return itemService.reportItem(user.getUserId(), req);
    }

    @PutMapping("/{id}/close")
    public ApiResponse<Void> closeItem(@PathVariable("id") int itemId, HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user == null) {
            return ApiResponse.error("Please login to close an item report.");
        }
        boolean isAdmin = "ADMIN".equalsIgnoreCase(user.getRole());
        return itemService.closeItem(itemId, user.getUserId(), isAdmin);
    }

    @GetMapping("/categories")
    public List<Map<String, Object>> getCategories() {
        return itemService.getCategories();
    }
}
