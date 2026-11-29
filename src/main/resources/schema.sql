-- Lost and Found Portal - Complete Database Schema

CREATE DATABASE IF NOT EXISTS lost_found_portal;
USE lost_found_portal;

-- 1. Categories Table
CREATE TABLE IF NOT EXISTS categories (
  category_id INT NOT NULL AUTO_INCREMENT,
  category_name VARCHAR(50) NOT NULL UNIQUE,
  PRIMARY KEY (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Seed Default Categories
INSERT IGNORE INTO categories (category_id, category_name) VALUES
(1, 'Electronics'),
(2, 'Accessories'),
(3, 'Documents'),
(4, 'Clothing'),
(5, 'Bags'),
(6, 'Others');

-- 2. Users Table
CREATE TABLE IF NOT EXISTS users (
  user_id INT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
  PRIMARY KEY (user_id),
  CONSTRAINT users_chk_1 CHECK (role IN ('STUDENT', 'ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. Items Table
CREATE TABLE IF NOT EXISTS items (
  item_id INT NOT NULL AUTO_INCREMENT,
  user_id INT NOT NULL,
  item_name VARCHAR(100) NOT NULL,
  category_id INT NOT NULL,
  description VARCHAR(500) DEFAULT NULL,
  location VARCHAR(150) NOT NULL,
  item_type VARCHAR(10) NOT NULL,
  item_date DATE NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
  PRIMARY KEY (item_id),
  CONSTRAINT items_fk_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
  CONSTRAINT items_fk_category FOREIGN KEY (category_id) REFERENCES categories (category_id),
  CONSTRAINT items_chk_1 CHECK (item_type IN ('LOST', 'FOUND')),
  CONSTRAINT items_chk_2 CHECK (status IN ('OPEN', 'RETURNED', 'CLOSED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 4. Claims Table
CREATE TABLE IF NOT EXISTS claims (
  claim_id INT NOT NULL AUTO_INCREMENT,
  item_id INT NOT NULL,
  user_id INT NOT NULL,
  claim_reason VARCHAR(500) NOT NULL,
  claim_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  claim_date TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  reviewed_by INT DEFAULT NULL,
  reviewed_at TIMESTAMP NULL DEFAULT NULL,
  PRIMARY KEY (claim_id),
  UNIQUE KEY uq_item_user (item_id, user_id),
  CONSTRAINT claims_fk_item FOREIGN KEY (item_id) REFERENCES items (item_id) ON DELETE CASCADE,
  CONSTRAINT claims_fk_user FOREIGN KEY (user_id) REFERENCES users (user_id) ON DELETE CASCADE,
  CONSTRAINT claims_fk_reviewer FOREIGN KEY (reviewed_by) REFERENCES users (user_id) ON DELETE SET NULL,
  CONSTRAINT claims_chk_1 CHECK (claim_status IN ('PENDING', 'APPROVED', 'REJECTED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
