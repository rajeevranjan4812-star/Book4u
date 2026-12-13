package com.bookexchange.console;

import com.bookexchange.config.DBConnection;
import com.bookexchange.model.Book;
import com.bookexchange.model.Exchange;
import com.bookexchange.model.ExchangeRequest;
import com.bookexchange.model.User;
import com.bookexchange.service.BookService;
import com.bookexchange.service.ExchangeRequestService;
import com.bookexchange.service.ExchangeService;
import com.bookexchange.service.UserService;

import java.io.Console;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

/**
 * ============================================================================
 * Book4uConsole - Interactive Student Peer-to-Peer Book Exchange Console
 * ============================================================================
 * University Campus Textbook Sharing System (Book4u)
 * Technology: Java 21, JDBC, MySQL 8.x
 *
 * Supported sharing modes:
 * - SWAP: Direct book-for-book trade
 * - GIVEAWAY: Altruistic free textbook gift
 * - LENDING: Time-bound temporary loan
 *
 * Features:
 * 1. Student authentication (Registration, Login, Profile, Password Change)
 * 2. Book discovery (Browse all available, search by title/author/subject/mode)
 * 3. Book management (Create listings, view own books, delete listings)
 * 4. Exchange requests (Submit, accept, reject, cancel)
 * 5. Exchange tracking (Physical handover & loan return dual-confirmation)
 * 6. Database diagnostics & in-session credential management
 * ============================================================================
 */
public class Book4uConsole {

    private final UserService userService;
    private final BookService bookService;
    private final ExchangeRequestService exchangeRequestService;
    private final ExchangeService exchangeService;
    private final Scanner scanner;

    private User currentUser = null;
    private boolean running = true;

    public Book4uConsole() {
        this.userService = new UserService();
        this.bookService = new BookService();
        this.exchangeRequestService = new ExchangeRequestService();
        this.exchangeService = new ExchangeService();
        this.scanner = new Scanner(System.in);
    }

    public static void main(String[] args) {
        Book4uConsole app = new Book4uConsole();
        app.start();
    }

    /**
     * Main application loop.
     */
    public void start() {
        printBanner();

        while (running) {
            printDatabaseStatusHeader();
            if (currentUser == null) {
                printGuestMenu();
                int choice = readMenuChoice(0, 5);
                handleGuestChoice(choice);
            } else {
                printUserMenu();
                int choice = readMenuChoice(0, 11);
                handleUserChoice(choice);
            }
        }

        System.out.println();
        System.out.println("==================================================================");
        System.out.println("  Thank you for using Book4u! Goodbye.");
        System.out.println("==================================================================");

        // Clean up MySQL cleanup thread so Maven exec:java terminates instantly
        try {
            com.mysql.cj.jdbc.AbandonedConnectionCleanupThread.checkedShutdown();
        } catch (Throwable ignored) {
        }
    }

    // ========================================================================
    // Menus and UI Display
    // ========================================================================

    private void printBanner() {
        System.out.println("==================================================================");
        System.out.println("  Student Peer-to-Peer Book Exchange System (Book4u)");
        System.out.println("  Your Books. Your Campus. Your Community. (Java 21 Console)");
        System.out.println("==================================================================");
    }

    private void printDatabaseStatusHeader() {
        boolean connected = false;
        try {
            connected = DBConnection.testConnection();
        } catch (Exception ignored) {
        }

        if (connected) {
            System.out.println("[Database Status: CONNECTED] URL=" + DBConnection.getSanitizedUrl());
        } else {
            System.out.println("[Database Status: DISCONNECTED] MySQL connection unavailable.");
            System.out.println("  * Tip: Configure credentials in db.properties / db.properties.local,");
            System.out.println("         set DB_PASSWORD env var, or use Database Diagnostics.");
        }
        System.out.println("------------------------------------------------------------------");
    }

    private void printGuestMenu() {
        System.out.println("------------------------- MAIN MENU ------------------------------");
        System.out.println("  1. Browse Available Textbooks");
        System.out.println("  2. Search Books (Keyword / Author / Subject / Mode)");
        System.out.println("  3. Student Login");
        System.out.println("  4. Register New Student Account");
        System.out.println("  5. Database Diagnostics & Connection Settings");
        System.out.println("  0. Exit");
        System.out.println("------------------------------------------------------------------");
        System.out.print("Select an option [0-5]: ");
    }

    private void printUserMenu() {
        System.out.println("------------------------- STUDENT PORTAL -------------------------");
        System.out.printf("  Logged in as: %s (%s) | %s | %s%n",
                currentUser.getFullName(),
                currentUser.getUniversityId(),
                currentUser.getDepartment(),
                currentUser.getEmail());
        System.out.println("------------------------------------------------------------------");
        System.out.println("  1. Browse Available Textbooks");
        System.out.println("  2. Search Books");
        System.out.println("  3. List a Book for Sharing (SWAP, GIVEAWAY, LENDING)");
        System.out.println("  4. View My Listed Books (Manage / Delete)");
        System.out.println("  5. Send an Exchange Request for a Book");
        System.out.println("  6. View Received Exchange Requests (Accept / Reject)");
        System.out.println("  7. View Sent Exchange Requests (Cancel)");
        System.out.println("  8. View My Active Exchanges (Confirm Handover / Return)");
        System.out.println("  9. My Profile & Password Management");
        System.out.println(" 10. Database Diagnostics & Connection Settings");
        System.out.println(" 11. Logout");
        System.out.println("  0. Exit");
        System.out.println("------------------------------------------------------------------");
        System.out.print("Select an option [0-11]: ");
    }

    // ========================================================================
    // Choice Handlers
    // ========================================================================

    private void handleGuestChoice(int choice) {
        switch (choice) {
            case 1 -> browseAvailableBooks();
            case 2 -> searchBooks();
            case 3 -> login();
            case 4 -> register();
            case 5 -> databaseDiagnostics();
            case 0 -> running = false;
            default -> System.out.println("[!] Invalid choice. Please try again.");
        }
    }

    private void handleUserChoice(int choice) {
        switch (choice) {
            case 1 -> browseAvailableBooks();
            case 2 -> searchBooks();
            case 3 -> listBook();
            case 4 -> viewMyBooks();
            case 5 -> sendExchangeRequest();
            case 6 -> viewReceivedRequests();
            case 7 -> viewSentRequests();
            case 8 -> viewMyExchanges();
            case 9 -> manageProfile();
            case 10 -> databaseDiagnostics();
            case 11 -> logout();
            case 0 -> running = false;
            default -> System.out.println("[!] Invalid choice. Please try again.");
        }
    }

    // ========================================================================
    // Book Browsing & Search
    // ========================================================================

    private void browseAvailableBooks() {
        System.out.println();
        System.out.println("=== AVAILABLE TEXTBOOKS ON CAMPUS ===");
        if (!ensureDatabaseConnected()) {
            return;
        }

        try {
            Long excludeId = currentUser != null ? currentUser.getId() : null;
            List<Book> books = bookService.getAllAvailableBooks(excludeId);

            if (books.isEmpty()) {
                System.out.println("No available books found on the campus exchange at this time.");
                return;
            }

            printBookTable(books);
            System.out.println();
            System.out.print("Enter a Book ID to view full details (or press Enter to return): ");
            String input = readLine();
            if (!input.isBlank()) {
                try {
                    long id = Long.parseLong(input.trim());
                    showBookDetails(id);
                } catch (NumberFormatException e) {
                    System.out.println("[!] Invalid Book ID format.");
                }
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Failed to fetch books from database: " + e.getMessage());
        }
    }

    private void searchBooks() {
        System.out.println();
        System.out.println("=== SEARCH & FILTER TEXTBOOKS ===");
        if (!ensureDatabaseConnected()) {
            return;
        }

        System.out.print("Enter search keyword (Title / Author / Subject, or Enter for all): ");
        String query = readLine();
        System.out.print("Filter by Department (or Enter for all): ");
        String dept = readLine();
        System.out.print("Filter by Sharing Mode [SWAP / GIVEAWAY / LENDING] (or Enter for all): ");
        String mode = readLine();

        if (mode != null && !mode.isBlank()) {
            mode = mode.trim().toUpperCase();
            if (!mode.equals("SWAP") && !mode.equals("GIVEAWAY") && !mode.equals("LENDING")) {
                mode = null;
            }
        } else {
            mode = null;
        }

        try {
            Long excludeId = currentUser != null ? currentUser.getId() : null;
            List<Book> results = bookService.searchAndFilterBooks(
                    query.isBlank() ? null : query.trim(),
                    dept.isBlank() ? null : dept.trim(),
                    null,
                    mode,
                    excludeId
            );

            if (results.isEmpty()) {
                System.out.println("No matching books found for your query.");
                return;
            }

            System.out.println();
            System.out.printf("Found %d matching textbook(s):%n", results.size());
            printBookTable(results);
            System.out.println();
            System.out.print("Enter a Book ID to view full details (or press Enter to return): ");
            String input = readLine();
            if (!input.isBlank()) {
                try {
                    long id = Long.parseLong(input.trim());
                    showBookDetails(id);
                } catch (NumberFormatException e) {
                    System.out.println("[!] Invalid Book ID format.");
                }
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Search query failed: " + e.getMessage());
        }
    }

    private void showBookDetails(long bookId) {
        try {
            Book b = bookService.getBookById(bookId);
            if (b == null) {
                System.out.println("[!] Book with ID " + bookId + " not found.");
                return;
            }

            System.out.println();
            System.out.println("==================================================================");
            System.out.println("  Book Details: " + b.getTitle());
            System.out.println("==================================================================");
            System.out.printf("  ID:                  %d%n", b.getId());
            System.out.printf("  Title:               %s%n", b.getTitle());
            System.out.printf("  Author:              %s%n", b.getAuthor());
            System.out.printf("  Subject / Category:  %s%n", b.getSubject() != null ? b.getSubject() : "N/A");
            System.out.printf("  Course Code:         %s%n", b.getCourseCode() != null ? b.getCourseCode() : "N/A");
            System.out.printf("  Edition:             %s%n", b.getEdition() != null ? b.getEdition() : "N/A");
            System.out.printf("  ISBN:                %s%n", b.getIsbn() != null ? b.getIsbn() : "N/A");
            System.out.printf("  Condition Grade:     %s%n", b.getConditionGrade());
            System.out.printf("  Sharing Mode:        %s%n", b.getSharingMode());
            System.out.printf("  Availability Status: %s%n", b.getStatus());
            if ("LENDING".equalsIgnoreCase(b.getSharingMode())) {
                System.out.printf("  Max Loan Duration:   %s days%n",
                        b.getLendingMaxDurationDays() != null ? b.getLendingMaxDurationDays() : "Not specified");
            }
            if ("SWAP".equalsIgnoreCase(b.getSharingMode())) {
                System.out.printf("  Swap Preferences:    %s%n",
                        b.getSwapPreferences() != null ? b.getSwapPreferences() : "Any relevant academic textbook");
            }
            System.out.printf("  Description:         %s%n", b.getDescription() != null ? b.getDescription() : "None provided");
            System.out.printf("  Owner Student:       %s (%s, %s)%n",
                    b.getOwnerName() != null ? b.getOwnerName() : "Student #" + b.getOwnerId(),
                    b.getOwnerDepartment() != null ? b.getOwnerDepartment() : "Campus",
                    b.getOwnerCampus() != null ? b.getOwnerCampus() : "Main");
            System.out.println("==================================================================");
        } catch (SQLException e) {
            System.out.println("[ERROR] Failed to load book details: " + e.getMessage());
        }
    }

    private void printBookTable(List<Book> books) {
        System.out.println("---------------------------------------------------------------------------------------------------------");
        System.out.printf("%-5s | %-30s | %-20s | %-15s | %-10s | %-10s%n",
                "ID", "Title", "Author", "Subject", "Condition", "Mode");
        System.out.println("---------------------------------------------------------------------------------------------------------");
        for (Book b : books) {
            String title = truncate(b.getTitle(), 30);
            String author = truncate(b.getAuthor(), 20);
            String subject = truncate(b.getSubject() != null ? b.getSubject() : "-", 15);
            String condition = b.getConditionGrade() != null ? b.getConditionGrade() : "-";
            String mode = b.getSharingMode() != null ? b.getSharingMode() : "-";
            System.out.printf("%-5d | %-30s | %-20s | %-15s | %-10s | %-10s%n",
                    b.getId(), title, author, subject, condition, mode);
        }
        System.out.println("---------------------------------------------------------------------------------------------------------");
    }

    // ========================================================================
    // Student Authentication & Profile Management
    // ========================================================================

    private void login() {
        System.out.println();
        System.out.println("=== STUDENT LOGIN ===");
        if (!ensureDatabaseConnected()) {
            return;
        }

        System.out.print("College Email: ");
        String email = readLine().trim();
        if (email.isBlank()) {
            System.out.println("[!] Email cannot be empty.");
            return;
        }

        System.out.print("Password: ");
        String password = readPassword();
        if (password.isBlank()) {
            System.out.println("[!] Password cannot be empty.");
            return;
        }

        try {
            User user = userService.authenticate(email, password);
            if (user != null) {
                currentUser = user;
                System.out.println();
                System.out.printf("[SUCCESS] Welcome back, %s! Successfully logged in.%n", user.getFullName());
            } else {
                System.out.println("[!] Invalid college email or password. Please try again.");
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Authentication failed due to database error: " + e.getMessage());
        }
    }

    private void register() {
        System.out.println();
        System.out.println("=== REGISTER NEW STUDENT ACCOUNT ===");
        if (!ensureDatabaseConnected()) {
            return;
        }

        System.out.print("Full Name: ");
        String fullName = readLine().trim();

        System.out.print("University ID / Roll Number: ");
        String univId = readLine().trim();

        System.out.print("College Email: ");
        String email = readLine().trim();

        System.out.print("Phone Number (optional): ");
        String phone = readLine().trim();

        System.out.print("Department (e.g. Computer Science, Mechanical): ");
        String dept = readLine().trim();

        System.out.print("Current Semester [1-12]: ");
        int semester = readInt(1, 12);

        System.out.print("Campus Name (default: Main Campus): ");
        String campus = readLine().trim();
        if (campus.isBlank()) {
            campus = "Main Campus";
        }

        System.out.print("Password (min 6 characters): ");
        String password = readPassword();

        System.out.print("Confirm Password: ");
        String confirmPassword = readPassword();

        User newUser = new User();
        newUser.setFullName(fullName);
        newUser.setUniversityId(univId);
        newUser.setEmail(email);
        newUser.setPhone(phone.isBlank() ? null : phone);
        newUser.setDepartment(dept);
        newUser.setSemester(semester);
        newUser.setCampusName(campus);

        try {
            User created = userService.registerStudent(newUser, password, confirmPassword);
            System.out.println();
            System.out.printf("[SUCCESS] Account created successfully! Student ID: %d.%n", created.getId());
            System.out.println("You can now log in using your college email and password.");
        } catch (IllegalArgumentException e) {
            System.out.println("[!] Validation error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("[ERROR] Registration failed in database: " + e.getMessage());
        }
    }

    private void logout() {
        if (currentUser != null) {
            System.out.println();
            System.out.println("[INFO] Logged out student: " + currentUser.getFullName());
            currentUser = null;
        }
    }

    private void manageProfile() {
        System.out.println();
        System.out.println("=== MY PROFILE ===");
        if (!ensureDatabaseConnected()) {
            return;
        }

        try {
            User u = userService.getStudentById(currentUser.getId());
            if (u == null) {
                System.out.println("[!] Unable to load current student profile.");
                return;
            }
            currentUser = u;

            System.out.printf("  ID:            %d%n", u.getId());
            System.out.printf("  Full Name:     %s%n", u.getFullName());
            System.out.printf("  University ID: %s (Immutable)%n", u.getUniversityId());
            System.out.printf("  Email:         %s (Immutable)%n", u.getEmail());
            System.out.printf("  Phone:         %s%n", u.getPhone() != null ? u.getPhone() : "Not set");
            System.out.printf("  Department:    %s%n", u.getDepartment());
            System.out.printf("  Semester:      %d%n", u.getSemester());
            System.out.printf("  Campus:        %s%n", u.getCampusName());
            System.out.println("------------------------------------------------------------------");
            System.out.println("  1. Update Profile (Name, Phone, Department, Semester, Campus)");
            System.out.println("  2. Change Password");
            System.out.println("  0. Back to Main Menu");
            System.out.print("Select an option [0-2]: ");
            int option = readMenuChoice(0, 2);

            switch (option) {
                case 1 -> {
                    System.out.print("New Full Name [" + u.getFullName() + "]: ");
                    String name = readLine().trim();
                    if (name.isBlank()) name = u.getFullName();

                    System.out.print("New Phone Number [" + (u.getPhone() != null ? u.getPhone() : "none") + "]: ");
                    String ph = readLine().trim();
                    if (ph.isBlank()) ph = u.getPhone();

                    System.out.print("New Department [" + u.getDepartment() + "]: ");
                    String dep = readLine().trim();
                    if (dep.isBlank()) dep = u.getDepartment();

                    System.out.print("New Semester [1-12] (current: " + u.getSemester() + "): ");
                    int sem = readInt(1, 12);

                    System.out.print("New Campus [" + u.getCampusName() + "]: ");
                    String camp = readLine().trim();
                    if (camp.isBlank()) camp = u.getCampusName();

                    User updated = userService.updateProfile(u.getId(), name, ph, dep, sem, camp);
                    currentUser = updated;
                    System.out.println("[SUCCESS] Profile updated successfully!");
                }
                case 2 -> {
                    System.out.print("Current Password: ");
                    String currentPass = readPassword();
                    System.out.print("New Password (min 6 characters): ");
                    String newPass = readPassword();
                    System.out.print("Confirm New Password: ");
                    String confirmNewPass = readPassword();

                    userService.changePassword(u.getId(), currentPass, newPass, confirmNewPass);
                    System.out.println("[SUCCESS] Password changed successfully!");
                }
            }
        } catch (IllegalArgumentException e) {
            System.out.println("[!] " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("[ERROR] Database operation failed: " + e.getMessage());
        }
    }

    // ========================================================================
    // Book Listing Management
    // ========================================================================

    private void listBook() {
        System.out.println();
        System.out.println("=== LIST A TEXTBOOK FOR SHARING ===");
        if (!ensureDatabaseConnected()) {
            return;
        }

        System.out.print("Book Title: ");
        String title = readLine().trim();

        System.out.print("Author: ");
        String author = readLine().trim();

        System.out.print("Subject / Academic Category (e.g. Computer Science, Physics): ");
        String subject = readLine().trim();

        System.out.print("Course Code (optional, e.g. CS201): ");
        String course = readLine().trim();

        System.out.print("Edition (optional, e.g. 5th Edition): ");
        String edition = readLine().trim();

        System.out.print("ISBN (optional, 10 or 13 digits): ");
        String isbn = readLine().trim();

        System.out.println("Condition Grade:");
        System.out.println("  1. LIKE_NEW (Pristine, no markings)");
        System.out.println("  2. GOOD (Clean, minor highlights/notes)");
        System.out.println("  3. FAIR (Intact, noticeable shelf wear)");
        System.out.print("Select condition [1-3]: ");
        int condChoice = readMenuChoice(1, 3);
        String conditionGrade = switch (condChoice) {
            case 1 -> "LIKE_NEW";
            case 2 -> "GOOD";
            case 3 -> "FAIR";
            default -> "GOOD";
        };

        System.out.println("Sharing Mode (Note: Strictly peer sharing, NO selling/buying):");
        System.out.println("  1. SWAP (Trade for another course textbook)");
        System.out.println("  2. GIVEAWAY (Altruistic free gift to junior peers)");
        System.out.println("  3. LENDING (Temporary loan with scheduled return)");
        System.out.print("Select mode [1-3]: ");
        int modeChoice = readMenuChoice(1, 3);
        String sharingMode = switch (modeChoice) {
            case 1 -> "SWAP";
            case 2 -> "GIVEAWAY";
            case 3 -> "LENDING";
            default -> "SWAP";
        };

        Integer maxLendingDays = null;
        if ("LENDING".equals(sharingMode)) {
            System.out.print("Maximum lending loan duration in days (1-180): ");
            maxLendingDays = readInt(1, 180);
        }

        String swapPref = null;
        if ("SWAP".equals(sharingMode)) {
            System.out.print("Swap preferences (what textbooks or subjects are you looking for?): ");
            swapPref = readLine().trim();
        }

        System.out.print("Description / Physical condition notes (optional): ");
        String description = readLine().trim();

        Book book = new Book();
        book.setTitle(title);
        book.setAuthor(author);
        book.setSubject(subject);
        book.setCourseCode(course.isBlank() ? null : course);
        book.setEdition(edition.isBlank() ? null : edition);
        book.setIsbn(isbn.isBlank() ? null : isbn);
        book.setConditionGrade(conditionGrade);
        book.setSharingMode(sharingMode);
        book.setLendingMaxDurationDays(maxLendingDays);
        book.setSwapPreferences(swapPref != null && !swapPref.isBlank() ? swapPref : null);
        book.setDescription(description.isBlank() ? null : description);

        try {
            boolean created = bookService.createBookListing(book, currentUser.getId());
            if (created) {
                System.out.println();
                System.out.println("[SUCCESS] Your textbook has been listed successfully on Book4u!");
            } else {
                System.out.println("[!] Failed to create book listing.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("[!] Validation failed: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("[ERROR] Database insertion error: " + e.getMessage());
        }
    }

    private void viewMyBooks() {
        System.out.println();
        System.out.println("=== MY LISTED TEXTBOOKS ===");
        if (!ensureDatabaseConnected()) {
            return;
        }

        try {
            List<Book> myBooks = bookService.getMyBooks(currentUser.getId(), null);
            if (myBooks.isEmpty()) {
                System.out.println("You have not listed any textbooks yet.");
                return;
            }

            System.out.println("---------------------------------------------------------------------------------------------------------");
            System.out.printf("%-5s | %-30s | %-15s | %-10s | %-12s | %-12s%n",
                    "ID", "Title", "Subject", "Mode", "Condition", "Status");
            System.out.println("---------------------------------------------------------------------------------------------------------");
            for (Book b : myBooks) {
                System.out.printf("%-5d | %-30s | %-15s | %-10s | %-12s | %-12s%n",
                        b.getId(),
                        truncate(b.getTitle(), 30),
                        truncate(b.getSubject() != null ? b.getSubject() : "-", 15),
                        b.getSharingMode(),
                        b.getConditionGrade(),
                        b.getStatus());
            }
            System.out.println("---------------------------------------------------------------------------------------------------------");

            System.out.println();
            System.out.println("Actions: [1] Delete a Listing | [0] Back to Menu");
            System.out.print("Select option [0-1]: ");
            int opt = readMenuChoice(0, 1);
            if (opt == 1) {
                System.out.print("Enter Book ID to delete: ");
                long bookId = readLong();
                if (bookId > 0) {
                    try {
                        boolean deleted = bookService.deleteBookListing(bookId, currentUser.getId());
                        if (deleted) {
                            System.out.println("[SUCCESS] Book listing #" + bookId + " removed.");
                        } else {
                            System.out.println("[!] Could not delete book. Either it was not found, not yours, or in an active exchange.");
                        }
                    } catch (IllegalArgumentException e) {
                        System.out.println("[!] " + e.getMessage());
                    } catch (SQLException e) {
                        System.out.println("[ERROR] " + e.getMessage());
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Failed to retrieve your books: " + e.getMessage());
        }
    }

    // ========================================================================
    // Exchange Requests
    // ========================================================================

    private void sendExchangeRequest() {
        System.out.println();
        System.out.println("=== SUBMIT AN EXCHANGE REQUEST ===");
        if (!ensureDatabaseConnected()) {
            return;
        }

        System.out.print("Enter the ID of the textbook you wish to request: ");
        long bookId = readLong();
        if (bookId <= 0) {
            return;
        }

        try {
            Book targetBook = bookService.getBookById(bookId);
            if (targetBook == null) {
                System.out.println("[!] Book with ID " + bookId + " does not exist.");
                return;
            }
            if (targetBook.getOwnerId().equals(currentUser.getId())) {
                System.out.println("[!] You cannot request your own listed textbook.");
                return;
            }
            if (!"AVAILABLE".equalsIgnoreCase(targetBook.getStatus())) {
                System.out.println("[!] This book is currently " + targetBook.getStatus() + " and not open for requests.");
                return;
            }

            System.out.println();
            System.out.printf("Requesting: '%s' by %s%n", targetBook.getTitle(), targetBook.getAuthor());
            System.out.printf("Sharing Mode: %s | Owner: %s (%s)%n",
                    targetBook.getSharingMode(), targetBook.getOwnerName(), targetBook.getOwnerDepartment());

            Long offeredBookId = null;
            Integer proposedDuration = null;

            if ("SWAP".equalsIgnoreCase(targetBook.getSharingMode())) {
                System.out.println();
                System.out.println("This is a SWAP exchange. You must offer one of your available books in exchange.");
                List<Book> myAvailable = bookService.getMyBooks(currentUser.getId(), "AVAILABLE");
                if (myAvailable.isEmpty()) {
                    System.out.println("[!] You have no AVAILABLE books listed to offer for a SWAP.");
                    System.out.println("    Please list a textbook first (Option 3 in Student Portal).");
                    return;
                }
                System.out.println("Your available textbooks:");
                for (Book b : myAvailable) {
                    System.out.printf("  [#%d] %s (Subject: %s)%n", b.getId(), b.getTitle(), b.getSubject());
                }
                System.out.print("Enter the ID of your book to offer: ");
                offeredBookId = readLong();
            } else if ("LENDING".equalsIgnoreCase(targetBook.getSharingMode())) {
                int maxDays = targetBook.getLendingMaxDurationDays() != null ? targetBook.getLendingMaxDurationDays() : 30;
                System.out.printf("This is a LENDING arrangement (Max duration: %d days).%n", maxDays);
                System.out.printf("How many days do you need this textbook? [1-%d]: ", maxDays);
                proposedDuration = readInt(1, maxDays);
            }

            System.out.print("Proposed Campus Handover Location (e.g. Central Library 2nd floor, Student Cafe): ");
            String location = readLine().trim();
            if (location.isBlank()) {
                location = "Campus Central Library";
            }

            System.out.print("Message to the textbook owner (optional): ");
            String msg = readLine().trim();

            ExchangeRequest req = exchangeRequestService.createRequest(
                    currentUser.getId(),
                    bookId,
                    targetBook.getSharingMode(),
                    offeredBookId,
                    proposedDuration,
                    msg.isBlank() ? null : msg,
                    location
            );

            System.out.println();
            System.out.printf("[SUCCESS] Exchange request #%d submitted! Status: %s%n", req.getId(), req.getStatus());
            System.out.println("The owner has been notified and can review your request.");
        } catch (IllegalArgumentException e) {
            System.out.println("[!] Validation error: " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("[ERROR] Failed to submit exchange request: " + e.getMessage());
        }
    }

    private void viewReceivedRequests() {
        System.out.println();
        System.out.println("=== RECEIVED EXCHANGE REQUESTS ===");
        if (!ensureDatabaseConnected()) {
            return;
        }

        try {
            List<ExchangeRequest> requests = exchangeRequestService.getReceivedRequests(currentUser.getId());
            if (requests.isEmpty()) {
                System.out.println("You have not received any exchange requests.");
                return;
            }

            System.out.println("---------------------------------------------------------------------------------------------------------");
            System.out.printf("%-5s | %-25s | %-20s | %-10s | %-10s | %-15s%n",
                    "ReqID", "Book Requested", "From Student", "Mode", "Status", "Handover Spot");
            System.out.println("---------------------------------------------------------------------------------------------------------");
            for (ExchangeRequest r : requests) {
                System.out.printf("%-5d | %-25s | %-20s | %-10s | %-10s | %-15s%n",
                        r.getId(),
                        truncate(r.getBookTitle(), 25),
                        truncate(r.getRequesterName() != null ? r.getRequesterName() : "Student #" + r.getRequesterId(), 20),
                        r.getExchangeMode(),
                        r.getStatus(),
                        truncate(r.getHandoverLocation() != null ? r.getHandoverLocation() : "TBD", 15));
            }
            System.out.println("---------------------------------------------------------------------------------------------------------");

            System.out.println();
            System.out.println("Actions: [1] Accept a Request | [2] Reject a Request | [0] Back");
            System.out.print("Select option [0-2]: ");
            int opt = readMenuChoice(0, 2);

            if (opt == 1) {
                System.out.print("Enter Request ID to ACCEPT: ");
                long reqId = readLong();
                if (reqId > 0) {
                    System.out.print("Confirm agreed campus meeting spot: ");
                    String loc = readLine().trim();
                    System.out.print("Handover notes / contact info for student: ");
                    String notes = readLine().trim();

                    Exchange ex = exchangeRequestService.acceptRequest(reqId, currentUser.getId(), loc, notes);
                    System.out.println();
                    System.out.printf("[SUCCESS] Request accepted! Exchange #%d initialized.%n", ex.getId());
                    System.out.println("Both students must meet on campus and confirm physical handover (Option 8).");
                }
            } else if (opt == 2) {
                System.out.print("Enter Request ID to REJECT: ");
                long reqId = readLong();
                if (reqId > 0) {
                    System.out.print("Reason for rejection: ");
                    String reason = readLine().trim();
                    boolean rejected = exchangeRequestService.rejectRequest(reqId, currentUser.getId(), reason);
                    if (rejected) {
                        System.out.println("[INFO] Request #" + reqId + " has been declined.");
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            System.out.println("[!] " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("[ERROR] Failed processing request: " + e.getMessage());
        }
    }

    private void viewSentRequests() {
        System.out.println();
        System.out.println("=== MY SENT EXCHANGE REQUESTS ===");
        if (!ensureDatabaseConnected()) {
            return;
        }

        try {
            List<ExchangeRequest> requests = exchangeRequestService.getSentRequests(currentUser.getId());
            if (requests.isEmpty()) {
                System.out.println("You have not sent any exchange requests yet.");
                return;
            }

            System.out.println("---------------------------------------------------------------------------------------------------------");
            System.out.printf("%-5s | %-25s | %-20s | %-10s | %-12s | %-15s%n",
                    "ReqID", "Book Requested", "Owner", "Mode", "Status", "Handover Spot");
            System.out.println("---------------------------------------------------------------------------------------------------------");
            for (ExchangeRequest r : requests) {
                System.out.printf("%-5d | %-25s | %-20s | %-10s | %-12s | %-15s%n",
                        r.getId(),
                        truncate(r.getBookTitle(), 25),
                        truncate(r.getOwnerName() != null ? r.getOwnerName() : "Student #" + r.getOwnerId(), 20),
                        r.getExchangeMode(),
                        r.getStatus(),
                        truncate(r.getHandoverLocation() != null ? r.getHandoverLocation() : "TBD", 15));
            }
            System.out.println("---------------------------------------------------------------------------------------------------------");

            System.out.println();
            System.out.println("Actions: [1] Cancel a Pending Request | [0] Back");
            System.out.print("Select option [0-1]: ");
            int opt = readMenuChoice(0, 1);
            if (opt == 1) {
                System.out.print("Enter Request ID to cancel: ");
                long reqId = readLong();
                if (reqId > 0) {
                    boolean cancelled = exchangeRequestService.cancelRequest(reqId, currentUser.getId());
                    if (cancelled) {
                        System.out.println("[SUCCESS] Request #" + reqId + " has been cancelled.");
                    } else {
                        System.out.println("[!] Could not cancel. Only PENDING requests can be cancelled.");
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            System.out.println("[!] " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("[ERROR] Failed to fetch sent requests: " + e.getMessage());
        }
    }

    // ========================================================================
    // Physical Exchange & Loan Handover
    // ========================================================================

    private void viewMyExchanges() {
        System.out.println();
        System.out.println("=== MY ACTIVE & PAST EXCHANGES ===");
        if (!ensureDatabaseConnected()) {
            return;
        }

        try {
            List<Exchange> exchanges = exchangeService.getStudentExchanges(currentUser.getId());
            if (exchanges.isEmpty()) {
                System.out.println("No active or historical exchanges found.");
                return;
            }

            System.out.println("---------------------------------------------------------------------------------------------------------");
            System.out.printf("%-5s | %-25s | %-8s | %-16s | %-14s | %-14s%n",
                    "ExID", "Book Title", "Mode", "Status", "Owner Confirmed", "Requester Confirmed");
            System.out.println("---------------------------------------------------------------------------------------------------------");
            for (Exchange ex : exchanges) {
                System.out.printf("%-5d | %-25s | %-8s | %-16s | %-15s | %-15s%n",
                        ex.getId(),
                        truncate(ex.getBookTitle(), 25),
                        ex.getExchangeMode(),
                        ex.getStatus(),
                        ex.isOwnerHandoverConfirmed() ? "YES" : "NO",
                        ex.isRequesterHandoverConfirmed() ? "YES" : "NO");
            }
            System.out.println("---------------------------------------------------------------------------------------------------------");

            System.out.println();
            System.out.println("Actions: [1] Confirm Handover | [2] Confirm Return (Lending) | [0] Back");
            System.out.print("Select option [0-2]: ");
            int opt = readMenuChoice(0, 2);

            if (opt == 1) {
                System.out.print("Enter Exchange ID to confirm textbook physical handover: ");
                long exId = readLong();
                if (exId > 0) {
                    Exchange updated = exchangeService.confirmHandover(exId, currentUser.getId());
                    System.out.println();
                    System.out.printf("[SUCCESS] Handover confirmed! Exchange status is now: %s%n", updated.getStatus());
                    if ("COMPLETED".equals(updated.getStatus())) {
                        System.out.println("Both parties confirmed handover! Book ownership has been updated.");
                    } else if ("ACTIVE".equals(updated.getStatus())) {
                        System.out.printf("Both parties confirmed handover! Loan is now ACTIVE until %s.%n", updated.getDueDate());
                    } else {
                        System.out.println("Waiting for the other student to also confirm physical handover.");
                    }
                }
            } else if (opt == 2) {
                System.out.print("Enter Exchange ID to confirm borrowed book was RETURNED: ");
                long exId = readLong();
                if (exId > 0) {
                    Exchange updated = exchangeService.confirmReturn(exId, currentUser.getId());
                    System.out.println();
                    System.out.printf("[SUCCESS] Return confirmed! Exchange status: %s%n", updated.getStatus());
                    if ("RETURNED".equals(updated.getStatus())) {
                        System.out.println("Both parties confirmed return! Book status restored to AVAILABLE.");
                    } else {
                        System.out.println("Waiting for the other party to also confirm return.");
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            System.out.println("[!] " + e.getMessage());
        } catch (SQLException e) {
            System.out.println("[ERROR] Exchange operation failed: " + e.getMessage());
        }
    }

    // ========================================================================
    // Database Diagnostics & Settings
    // ========================================================================

    private void databaseDiagnostics() {
        System.out.println();
        System.out.println("=== DATABASE DIAGNOSTICS & CONNECTION SETTINGS ===");

        boolean connected = false;
        try {
            connected = DBConnection.testConnection();
        } catch (Exception ignored) {
        }

        System.out.printf("  Active JDBC URL:   %s%n", DBConnection.getSanitizedUrl());
        System.out.printf("  Connection State:  %s%n", connected ? "CONNECTED" : "DISCONNECTED");
        if (!connected) {
            System.out.println("  Diagnostic:        Cannot establish connection to MySQL.");
            System.out.println("  How to fix credentials securely:");
            System.out.println("   Option A (Recommended): Create/edit 'src/main/resources/db.properties.local'");
            System.out.println("     db.driver=com.mysql.cj.jdbc.Driver");
            System.out.println("     db.url=jdbc:mysql://localhost:3306/book_exchange_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true");
            System.out.println("     db.username=root");
            System.out.println("     db.password=YOUR_MYSQL_PASSWORD");
            System.out.println("   Option B: In PowerShell: $env:DB_PASSWORD=\"YOUR_PASSWORD\"");
            System.out.println("   Option C: Set temporary password in-memory for this console session (Option 2 below)");
        }
        System.out.println("------------------------------------------------------------------");
        System.out.println("  1. Reload Configuration from files/environment and retest");
        System.out.println("  2. Enter MySQL password for this session (in-memory only)");
        System.out.println("  0. Back to Menu");
        System.out.print("Select an option [0-2]: ");
        int opt = readMenuChoice(0, 2);

        switch (opt) {
            case 1 -> {
                System.out.println("Reloading properties from files and environment...");
                DBConnection.reloadProperties();
                if (DBConnection.testConnection()) {
                    System.out.println("[SUCCESS] Successfully connected to MySQL database!");
                } else {
                    System.out.println("[!] Still unable to connect. Please verify your credentials and MySQL status.");
                }
            }
            case 2 -> {
                System.out.print("Enter MySQL root password for this session: ");
                String sessionPass = readPassword();
                String testUrl = "jdbc:mysql://localhost:3306/book_exchange_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
                DBConnection.setTestConfig(testUrl, "root", sessionPass, "com.mysql.cj.jdbc.Driver");
                if (DBConnection.testConnection()) {
                    System.out.println("[SUCCESS] Connection verified and active for this console session!");
                } else {
                    System.out.println("[ERROR] Failed to authenticate with provided password.");
                    DBConnection.resetConfig();
                }
            }
        }
    }

    private boolean ensureDatabaseConnected() {
        try {
            if (DBConnection.testConnection()) {
                return true;
            }
        } catch (Exception ignored) {
        }
        System.out.println("[!] Database connection is required for this action, but MySQL is currently DISCONNECTED.");
        System.out.println("    Please open option 'Database Diagnostics' to configure your password or start MySQL.");
        return false;
    }

    // ========================================================================
    // Input Helpers (Safe against EOF, closed streams, invalid formats)
    // ========================================================================

    private int readMenuChoice(int min, int max) {
        while (true) {
            if (!scanner.hasNextLine()) {
                running = false;
                return 0; // EOF reached, cleanly exit
            }
            String line = scanner.nextLine().trim();
            try {
                int val = Integer.parseInt(line);
                if (val >= min && val <= max) {
                    return val;
                }
                System.out.printf("[!] Please enter a number between %d and %d: ", min, max);
            } catch (NumberFormatException e) {
                System.out.printf("[!] Invalid input. Enter a number between %d and %d: ", min, max);
            }
        }
    }

    private int readInt(int min, int max) {
        while (true) {
            if (!scanner.hasNextLine()) {
                running = false;
                return min;
            }
            String line = scanner.nextLine().trim();
            try {
                int val = Integer.parseInt(line);
                if (val >= min && val <= max) {
                    return val;
                }
                System.out.printf("[!] Please enter an integer between %d and %d: ", min, max);
            } catch (NumberFormatException e) {
                System.out.printf("[!] Invalid number. Enter an integer between %d and %d: ", min, max);
            }
        }
    }

    private long readLong() {
        while (true) {
            if (!scanner.hasNextLine()) {
                running = false;
                return -1;
            }
            String line = scanner.nextLine().trim();
            if (line.isBlank()) {
                return -1;
            }
            try {
                return Long.parseLong(line);
            } catch (NumberFormatException e) {
                System.out.print("[!] Invalid integer ID. Try again: ");
            }
        }
    }

    private String readLine() {
        if (!scanner.hasNextLine()) {
            running = false;
            return "";
        }
        return scanner.nextLine();
    }

    private String readPassword() {
        Console console = System.console();
        if (console != null) {
            char[] chars = console.readPassword();
            return chars != null ? new String(chars) : "";
        }
        // Fallback for non-TTY environments (IDE console, exec:java without console hook)
        return readLine().trim();
    }

    private static String truncate(String text, int maxLen) {
        if (text == null) return "-";
        if (text.length() <= maxLen) return text;
        return text.substring(0, maxLen - 3) + "...";
    }
}
