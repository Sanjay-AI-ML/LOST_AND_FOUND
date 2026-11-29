
package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

import org.mindrot.jbcrypt.BCrypt;

public class UserDAO {

    // STUDENT REGISTRATION
    public boolean registerUser(User user) {

        String sql = "INSERT INTO users (name, email, password) VALUES (?, ?, ?)";

        // Convert original password into a secure hash
        String hashedPassword = BCrypt.hashpw(
                user.getPassword(),
                BCrypt.gensalt(12)
        );

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, user.getName());
            ps.setString(2, user.getEmail());
            ps.setString(3, hashedPassword);

            ps.executeUpdate();

            return true;

        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("Registration failed: A user with email '" + user.getEmail() + "' is already registered.");
            return false;
        } catch (SQLException e) {
            System.out.println("Registration failed due to a database error!");
            e.printStackTrace();
            return false;
        }
    }

    // AUTHENTICATE USER AND RETURN USER SESSION OBJECT
    public User authenticate(String email, String password) {

        String sql = "SELECT user_id, name, email, password, role FROM users WHERE email = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    int userId = rs.getInt("user_id");
                    String storedHash = rs.getString("password");
                    boolean passwordMatches = verifyAndUpgradePassword(con, userId, password, storedHash);

                    if (passwordMatches) {
                        return new User(
                                userId,
                                rs.getString("name"),
                                rs.getString("email"),
                                rs.getString("role")
                        );
                    }
                }
            }

        } catch (SQLException e) {
            System.out.println("Authentication failed due to database error!");
            e.printStackTrace();
        }

        return null;
    }

    // STUDENT LOGIN
    public boolean loginUser(String email, String password) {

        String sql = "SELECT user_id, password FROM users WHERE email = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    int userId = rs.getInt("user_id");
                    String storedHash = rs.getString("password");
                    return verifyAndUpgradePassword(con, userId, password, storedHash);
                }
            }

        } catch (SQLException e) {
            System.out.println("Login failed!");
            e.printStackTrace();
        }

        return false;
    }

    private boolean verifyAndUpgradePassword(Connection con, int userId, String rawPassword, String storedPassword) {
        if (rawPassword == null || storedPassword == null) {
            return false;
        }

        try {
            // Check if stored password is a BCrypt hash
            if (storedPassword.startsWith("$2a$") || storedPassword.startsWith("$2b$") || storedPassword.startsWith("$2y$")) {
                return BCrypt.checkpw(rawPassword, storedPassword);
            } else {
                // Legacy plain text check
                if (storedPassword.equals(rawPassword)) {
                    // Upgrade legacy plain-text password to BCrypt hash
                    String newHash = BCrypt.hashpw(rawPassword, BCrypt.gensalt(12));
                    String updateSql = "UPDATE users SET password = ? WHERE user_id = ?";
                    try (PreparedStatement updatePs = con.prepareStatement(updateSql)) {
                        updatePs.setString(1, newHash);
                        updatePs.setInt(2, userId);
                        updatePs.executeUpdate();
                    } catch (SQLException ex) {
                        // Non-fatal, login can still succeed
                    }
                    return true;
                }
            }
        } catch (IllegalArgumentException e) {
            // Stored hash was corrupt or malformed
            return false;
        }
        return false;
    }

    public int getUserId(String email) {

        String sql = "SELECT user_id FROM users WHERE email = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt("user_id");
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return -1;
    }

    public String getUserRole(String email) {

        String sql = "SELECT role FROM users WHERE email = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getString("role");
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return null;
    }
}
