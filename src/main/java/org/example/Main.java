
    package org.example;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        UserDAO userDAO = new UserDAO();
        ItemDAO itemDAO = new ItemDAO();
        ClaimDAO claimDAO = new ClaimDAO();
        AdminDAO adminDAO = new AdminDAO();

        boolean running = true;

        while (running) {
            System.out.println("\n=================================");
            System.out.println("    LOST AND FOUND PORTAL");
            System.out.println("=================================");
            System.out.println("1. Register");
            System.out.println("2. Login");
            System.out.println("3. Exit");

            int choice = readInt(sc, "Enter choice (1-3): ", 1, 3);

            if (choice == 1) {
                System.out.println("\n--- USER REGISTRATION ---");
                String name = readNonEmptyString(sc, "Enter name: ");
                String email = readNonEmptyString(sc, "Enter email: ");
                String password = readNonEmptyString(sc, "Enter password: ");

                User user = new User(name, email, password);

                if (userDAO.registerUser(user)) {
                    System.out.println("Registration successful! You can now log in.");
                }

            } else if (choice == 2) {
                System.out.println("\n--- USER LOGIN ---");
                String email = readNonEmptyString(sc, "Enter email: ");
                String password = readNonEmptyString(sc, "Enter password: ");

                User currentUser = userDAO.authenticate(email, password);

                if (currentUser == null) {
                    System.out.println("Invalid email or password!");
                    continue;
                }

                System.out.println("\nLogin successful! Welcome, " + currentUser.getName() + " (" + currentUser.getRole() + ")");

                if ("ADMIN".equalsIgnoreCase(currentUser.getRole())) {
                    runAdminDashboard(sc, currentUser, itemDAO, claimDAO, adminDAO);
                } else {
                    runStudentDashboard(sc, currentUser, itemDAO, claimDAO);
                }

            } else if (choice == 3) {
                System.out.println("Thank you for using Lost and Found Portal. Goodbye!");
                running = false;
            }
        }

        sc.close();
    }

    private static void runStudentDashboard(Scanner sc, User user, ItemDAO itemDAO, ClaimDAO claimDAO) {
        boolean inStudentMenu = true;

        while (inStudentMenu) {
            System.out.println("\n=================================");
            System.out.println("         STUDENT MENU");
            System.out.println("=================================");
            System.out.println("1. Report Lost Item");
            System.out.println("2. Report Found Item");
            System.out.println("3. View Available Reports");
            System.out.println("4. Claim a Found Item");
            System.out.println("5. View My Reported Items");
            System.out.println("6. View My Submitted Claims");
            System.out.println("7. Mark My Reported Item as Resolved / Closed");
            System.out.println("8. Logout");

            int studentChoice = readInt(sc, "Enter choice (1-8): ", 1, 8);

            switch (studentChoice) {
                case 1:
                case 2: {
                    String itemType = (studentChoice == 1) ? "LOST" : "FOUND";
                    System.out.println("\n--- REPORT " + itemType + " ITEM ---");

                    String itemName = readNonEmptyString(sc, "Enter item name: ");

                    System.out.println("\nCategories:");
                    System.out.println("1. Electronics");
                    System.out.println("2. Accessories");
                    System.out.println("3. Documents");
                    System.out.println("4. Clothing");
                    System.out.println("5. Bags");
                    System.out.println("6. Others");
                    int categoryId = readInt(sc, "Enter category ID (1-6): ", 1, 6);

                    String description = readNonEmptyString(sc, "Enter description: ");
                    String location = readNonEmptyString(sc, "Enter location: ");
                    LocalDate itemDate = readDate(sc, "Enter date (YYYY-MM-DD or 'today'): ");

                    Item item = new Item(
                            user.getUserId(),
                            itemName,
                            categoryId,
                            description,
                            location,
                            itemType,
                            itemDate
                    );

                    if (itemDAO.reportItem(item)) {
                        System.out.println("Item reported successfully!");
                    }
                    break;
                }

                case 3: {
                    System.out.println("\nFilter options: 1. All Reports | 2. Lost Items Only | 3. Found Items Only");
                    int filterChoice = readInt(sc, "Choose filter (1-3): ", 1, 3);
                    String filter = "ALL";
                    if (filterChoice == 2) filter = "LOST";
                    else if (filterChoice == 3) filter = "FOUND";

                    itemDAO.viewItems(filter);
                    break;
                }

                case 4: {
                    System.out.println("\n--- CLAIM A FOUND ITEM ---");
                    System.out.println("Tip: Only items reported as 'FOUND' that are currently 'OPEN' can be claimed.");
                    itemDAO.viewItems("FOUND");

                    int itemId = readInt(sc, "Enter Item ID to claim (or 0 to cancel): ", 0, Integer.MAX_VALUE);
                    if (itemId == 0) {
                        System.out.println("Claim cancelled.");
                        break;
                    }

                    String reason = readNonEmptyString(sc, "Why do you think this item belongs to you? (Proof/Description): ");
                    Claim claim = new Claim(itemId, user.getUserId(), reason);

                    if (claimDAO.submitClaim(claim)) {
                        System.out.println("Claim submitted successfully! An administrator will review your claim.");
                    }
                    break;
                }

                case 5: {
                    itemDAO.viewUserItems(user.getUserId());
                    break;
                }

                case 6: {
                    claimDAO.viewUserClaims(user.getUserId());
                    break;
                }

                case 7: {
                    System.out.println("\n--- RESOLVE / CLOSE MY REPORTED ITEM ---");
                    itemDAO.viewUserItems(user.getUserId());
                    int itemId = readInt(sc, "Enter Item ID to close (or 0 to cancel): ", 0, Integer.MAX_VALUE);
                    if (itemId == 0) {
                        break;
                    }

                    if (itemDAO.closeItem(itemId, user.getUserId(), false)) {
                        System.out.println("Item report closed successfully!");
                    } else {
                        System.out.println("Unable to close item report. Ensure the ID is valid, belongs to you, and is currently OPEN.");
                    }
                    break;
                }

                case 8: {
                    System.out.println("Logging out from Student account...");
                    inStudentMenu = false;
                    break;
                }
            }
        }
    }

    private static void runAdminDashboard(Scanner sc, User admin, ItemDAO itemDAO, ClaimDAO claimDAO, AdminDAO adminDAO) {
        boolean inAdminMenu = true;

        while (inAdminMenu) {
            System.out.println("\n=================================");
            System.out.println("         ADMIN DASHBOARD");
            System.out.println("=================================");
            System.out.println("1. View All Reports");
            System.out.println("2. Manage Claims (Approve / Reject)");
            System.out.println("3. Mark Item as Returned");
            System.out.println("4. Close / Resolve an Item Report");
            System.out.println("5. Logout");

            int adminChoice = readInt(sc, "Enter choice (1-5): ", 1, 5);

            switch (adminChoice) {
                case 1: {
                    System.out.println("\nFilter: 1. All Reports | 2. Lost Items Only | 3. Found Items Only");
                    int filterChoice = readInt(sc, "Choose filter (1-3): ", 1, 3);
                    String filter = "ALL";
                    if (filterChoice == 2) filter = "LOST";
                    else if (filterChoice == 3) filter = "FOUND";

                    itemDAO.viewItems(filter);
                    break;
                }

                case 2: {
                    boolean hasClaims = adminDAO.viewAllClaims();
                    if (!hasClaims) {
                        break;
                    }

                    int claimId = readInt(sc, "Enter Claim ID to review (or 0 to cancel): ", 0, Integer.MAX_VALUE);
                    if (claimId == 0) {
                        break;
                    }

                    System.out.println("1. Approve Claim (Will auto-reject other rival claims)");
                    System.out.println("2. Reject Claim");
                    System.out.println("3. Cancel");
                    int claimChoice = readInt(sc, "Enter choice (1-3): ", 1, 3);

                    String status = null;
                    if (claimChoice == 1) {
                        status = "APPROVED";
                    } else if (claimChoice == 2) {
                        status = "REJECTED";
                    }

                    if (status != null) {
                        if (adminDAO.updateClaimStatus(claimId, status, admin.getUserId())) {
                            System.out.println("Claim status updated to " + status + " successfully!");
                        } else {
                            System.out.println("Claim could not be updated.");
                        }
                    }
                    break;
                }

                case 3: {
                    boolean hasClaims = adminDAO.viewAllClaims();
                    if (!hasClaims) {
                        break;
                    }

                    int claimId = readInt(sc, "Enter approved Claim ID to mark item as RETURNED (or 0 to cancel): ", 0, Integer.MAX_VALUE);
                    if (claimId == 0) {
                        break;
                    }

                    if (adminDAO.markItemReturned(claimId)) {
                        System.out.println("Item successfully marked as RETURNED!");
                    } else {
                        System.out.println("Unable to mark item as returned. Ensure the claim is APPROVED and item status is OPEN.");
                    }
                    break;
                }

                case 4: {
                    itemDAO.viewItems("ALL");
                    int itemId = readInt(sc, "Enter Item ID to close (or 0 to cancel): ", 0, Integer.MAX_VALUE);
                    if (itemId == 0) {
                        break;
                    }

                    if (adminDAO.closeItemReport(itemId)) {
                        System.out.println("Item ID " + itemId + " marked as CLOSED.");
                    } else {
                        System.out.println("Unable to close item report. Ensure the ID is valid and currently OPEN.");
                    }
                    break;
                }

                case 5: {
                    System.out.println("Logging out from Admin dashboard...");
                    inAdminMenu = false;
                    break;
                }
            }
        }
    }

    // --- SAFE SCANNER HELPERS ---

    private static int readInt(Scanner sc, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            try {
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("Invalid input! Please enter a valid number.");
            }
        }
    }

    private static String readNonEmptyString(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            if (!line.isEmpty()) {
                return line;
            }
            System.out.println("Input cannot be empty. Please try again.");
        }
    }

    private static LocalDate readDate(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            if ("today".equalsIgnoreCase(input)) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(input);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format! Please use YYYY-MM-DD (e.g. 2026-11-29) or type 'today'.");
            }
        }
    }
}
