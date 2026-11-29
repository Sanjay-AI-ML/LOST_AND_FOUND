# Lost & Found - Campus Recovery Portal

The **Student Lost-and-Found Portal** is a full-stack Java and SQL-based web application designed to help college students recover lost belongings and report items found on campus. Instead of searching everywhere or asking individually, students can report lost items, view found items, claim items with proof of ownership, and track verification statuses.

---

## 🌟 Key Features

### For Students
- **Report Lost Items**: Submit detailed reports with name, category, date, location, and description.
- **Report Found Items**: Post items discovered across campus to help reunite them with rightful owners.
- **Browse & Search**: Filter items by type (`ALL`, `LOST`, `FOUND`), category, and instant keyword search.
- **Claim Found Items**: Submit an ownership claim with identifying details/proof.
- **My Activity Dashboard**: Track reported items (with option to mark resolved) and view claim review statuses (`PENDING`, `APPROVED`, `REJECTED`).

### For Administrators
- **Verification Claims Queue**: Review claims and proof submitted by claimants.
- **Atomic Approval**: Approving a claim automatically rejects rival claims for the same item in an atomic transaction.
- **Mark as Returned**: Mark items as officially returned to verified owners.
- **Close Reports**: Manage and close resolved item listings.

---

## 🛠️ Technology Stack

- **Backend**: Java 17, Spring Boot 3 (REST API, Spring MVC)
- **Database**: MySQL 8.0+ with JDBC & Connection Pooling
- **Security**: BCrypt password hashing (`jbcrypt`)
- **Frontend**: HTML5, Modern CSS (Plus Jakarta Sans, responsive grid, glassmorphism), Vanilla JavaScript SPA
- **Build Tool**: Apache Maven

---

## 🗄️ Database Schema

The application connects to MySQL database `lost_found_portal` with the following schema:
- `users`: User accounts (`user_id`, `name`, `email`, `password`, `role` [STUDENT/ADMIN]).
- `categories`: Item categories (Electronics, Accessories, Documents, Clothing, Bags, Others).
- `items`: Reported items (`item_id`, `user_id`, `item_name`, `category_id`, `description`, `location`, `item_type` [LOST/FOUND], `item_date`, `status` [OPEN/RETURNED/CLOSED]).
- `claims`: Verification claims (`claim_id`, `item_id`, `user_id`, `claim_reason`, `claim_status` [PENDING/APPROVED/REJECTED], `reviewed_by`, `reviewed_at`).

---

## 🚀 How to Run

### 1. Database Configuration
Ensure MySQL is running on port `3306` with the `lost_found_portal` database. Update credentials in `src/main/resources/application.properties` if needed.

### 2. Run as Web Application
Run using Maven:
```bash
mvn spring-boot:run
```
Access the website at: **`http://localhost:8080`**

### 3. Run as Console Application (Optional)
The project also supports terminal-based interactive execution via:
```bash
java -cp target/classes org.example.Main
```
