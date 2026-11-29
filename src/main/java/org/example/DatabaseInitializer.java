package org.example;

import org.mindrot.jbcrypt.BCrypt;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

@Component
public class DatabaseInitializer implements CommandLineRunner {

    @Override
    public void run(String... args) {
        System.out.println("Checking and initializing database schema if needed...");

        try (Connection con = DatabaseConnection.getConnection()) {
            if (con == null) {
                System.err.println("Database connection unavailable during initialization check.");
                return;
            }

            try (Statement stmt = con.createStatement()) {
                // 1. Categories table
                stmt.execute(
                        "CREATE TABLE IF NOT EXISTS categories (" +
                        "  category_id INT NOT NULL AUTO_INCREMENT," +
                        "  category_name VARCHAR(50) NOT NULL UNIQUE," +
                        "  PRIMARY KEY (category_id)" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
                );

                // Seed categories
                stmt.execute(
                        "INSERT IGNORE INTO categories (category_id, category_name) VALUES " +
                        "(1, 'Electronics'), " +
                        "(2, 'Accessories'), " +
                        "(3, 'Documents'), " +
                        "(4, 'Clothing'), " +
                        "(5, 'Bags'), " +
                        "(6, 'Others')"
                );

                // 2. Users table
                stmt.execute(
                        "CREATE TABLE IF NOT EXISTS users (" +
                        "  user_id INT NOT NULL AUTO_INCREMENT," +
                        "  name VARCHAR(100) NOT NULL," +
                        "  email VARCHAR(150) NOT NULL UNIQUE," +
                        "  password VARCHAR(255) NOT NULL," +
                        "  role VARCHAR(20) NOT NULL DEFAULT 'STUDENT'," +
                        "  PRIMARY KEY (user_id)" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
                );

                // Seed Default Admin Account if not present
                try (PreparedStatement checkAdmin = con.prepareStatement("SELECT user_id FROM users WHERE email = ?")) {
                    checkAdmin.setString(1, "admin@lostandfound.com");
                    try (ResultSet rs = checkAdmin.executeQuery()) {
                        if (!rs.next()) {
                            String adminHash = BCrypt.hashpw("Admin@123", BCrypt.gensalt(12));
                            try (PreparedStatement insertAdmin = con.prepareStatement(
                                    "INSERT INTO users (name, email, password, role) VALUES (?, ?, ?, 'ADMIN')")) {
                                insertAdmin.setString(1, "Administrator");
                                insertAdmin.setString(2, "admin@lostandfound.com");
                                insertAdmin.setString(3, adminHash);
                                insertAdmin.executeUpdate();
                                System.out.println("Default admin user created: admin@lostandfound.com / Admin@123");
                            }
                        }
                    }
                }

                // Promote any existing user with 'admin' or 'sanjay' in their email to ADMIN
                stmt.executeUpdate("UPDATE users SET role = 'ADMIN' WHERE email LIKE '%admin%' OR email LIKE '%sanjay%'");

                // 3. Items table
                stmt.execute(
                        "CREATE TABLE IF NOT EXISTS items (" +
                        "  item_id INT NOT NULL AUTO_INCREMENT," +
                        "  user_id INT NOT NULL," +
                        "  item_name VARCHAR(100) NOT NULL," +
                        "  category_id INT NOT NULL," +
                        "  description VARCHAR(500) DEFAULT NULL," +
                        "  location VARCHAR(150) NOT NULL," +
                        "  item_type VARCHAR(10) NOT NULL," +
                        "  item_date DATE NOT NULL," +
                        "  status VARCHAR(20) NOT NULL DEFAULT 'OPEN'," +
                        "  PRIMARY KEY (item_id)," +
                        "  CONSTRAINT items_fk_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE," +
                        "  CONSTRAINT items_fk_category FOREIGN KEY (category_id) REFERENCES categories (category_id)" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
                );

                // 4. Claims table
                stmt.execute(
                        "CREATE TABLE IF NOT EXISTS claims (" +
                        "  claim_id INT NOT NULL AUTO_INCREMENT," +
                        "  item_id INT NOT NULL," +
                        "  user_id INT NOT NULL," +
                        "  claim_reason VARCHAR(500) NOT NULL," +
                        "  claim_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'," +
                        "  claim_date TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP," +
                        "  reviewed_by INT DEFAULT NULL," +
                        "  reviewed_at TIMESTAMP NULL DEFAULT NULL," +
                        "  PRIMARY KEY (claim_id)," +
                        "  UNIQUE KEY uq_item_user (item_id, user_id)," +
                        "  CONSTRAINT claims_fk_item FOREIGN KEY (item_id) REFERENCES items (item_id) ON DELETE CASCADE," +
                        "  CONSTRAINT claims_fk_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE," +
                        "  CONSTRAINT claims_fk_reviewer FOREIGN KEY (reviewed_by) REFERENCES users (user_id) ON DELETE SET NULL" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
                );

                System.out.println("Database schema verification completed successfully.");
            }
        } catch (Exception e) {
            System.err.println("Error verifying database schema: " + e.getMessage());
        }
    }
}
