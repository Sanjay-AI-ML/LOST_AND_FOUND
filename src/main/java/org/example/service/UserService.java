package org.example.service;

import org.example.DatabaseConnection;
import org.example.User;
import org.example.UserDAO;
import org.example.dto.ApiResponse;
import org.example.dto.LoginRequest;
import org.example.dto.RegisterRequest;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserDAO userDAO = new UserDAO();

    public ApiResponse<User> register(RegisterRequest req) {
        if (req.getName() == null || req.getName().trim().isEmpty()) {
            return ApiResponse.error("Name cannot be empty.");
        }
        if (req.getEmail() == null || req.getEmail().trim().isEmpty()) {
            return ApiResponse.error("Email cannot be empty.");
        }
        if (req.getPassword() == null || req.getPassword().trim().isEmpty()) {
            return ApiResponse.error("Password cannot be empty.");
        }

        User user = new User(req.getName().trim(), req.getEmail().trim(), req.getPassword().trim());
        boolean success = userDAO.registerUser(user);

        if (success) {
            User auth = userDAO.authenticate(req.getEmail().trim(), req.getPassword().trim());
            return ApiResponse.ok("Registration successful!", auth);
        } else {
            return ApiResponse.error("Registration failed. Email may already be in use.");
        }
    }

    public ApiResponse<User> login(LoginRequest req) {
        if (req.getEmail() == null || req.getPassword() == null) {
            return ApiResponse.error("Email and password are required.");
        }

        User user = userDAO.authenticate(req.getEmail().trim(), req.getPassword().trim());
        if (user != null) {
            return ApiResponse.ok("Login successful!", user);
        } else {
            return ApiResponse.error("Invalid email or password.");
        }
    }
}
