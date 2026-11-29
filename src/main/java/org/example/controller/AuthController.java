package org.example.controller;

import jakarta.servlet.http.HttpSession;
import org.example.User;
import org.example.dto.ApiResponse;
import org.example.dto.LoginRequest;
import org.example.dto.RegisterRequest;
import org.example.service.UserService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ApiResponse<User> register(@RequestBody RegisterRequest req, HttpSession session) {
        ApiResponse<User> res = userService.register(req);
        if (res.isSuccess() && res.getData() != null) {
            session.setAttribute("user", res.getData());
        }
        return res;
    }

    @PostMapping("/login")
    public ApiResponse<User> login(@RequestBody LoginRequest req, HttpSession session) {
        ApiResponse<User> res = userService.login(req);
        if (res.isSuccess() && res.getData() != null) {
            session.setAttribute("user", res.getData());
        }
        return res;
    }

    @GetMapping("/me")
    public ApiResponse<User> me(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            return ApiResponse.ok("Authenticated", user);
        } else {
            return ApiResponse.error("Not authenticated");
        }
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpSession session) {
        session.invalidate();
        return ApiResponse.ok("Logged out successfully.");
    }
}
