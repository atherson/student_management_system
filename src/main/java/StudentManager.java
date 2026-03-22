import java.io.FileInputStream;
import java.io.IOException;
import java.sql.*;
import java.util.InputMismatchException;
import java.util.Properties;
import java.util.Scanner;

public class StudentManager {

    private static String DB_URL;
    private static String DB_USER;
    private static String DB_PASS;

    static {
        loadConfig();
    }

    private static void loadConfig(){
        Properties prop = new Properties();
        try (FileInputStream input = new FileInputStream("config.properties")){
            prop.load(input);
            DB_URL = prop.getProperty("db.url");
            DB_USER = prop.getProperty("db.user");
            DB_PASS = prop.getProperty("db.pass");

        } catch (IOException ex) {
            System.err.println("[ERROR_!!] Couldnt find the config.properties file!!");
            System.err.println("Make Sure it exists in the project root. ");
            System.exit(1); //Stop the app if can't connect to the config.properties file
        }
    }


    public static void main(String[] args) {
        try {
            Class.forName("org.mariadb.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("[ERROR] MariaDB JDBC driver not found.");
            System.err.println("        Run: sudo pacman -S java-mariadb-jdbc-driver");
            return;
        }

        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        System.out.println("║  College Student Records System      ║");

        while (running) {
            printMenu();
            int choice = readInt(scanner, "Enter choice: ");

            switch (choice) {
                case 1 -> addStudent(scanner);
                case 2 -> viewAllStudents();
                case 3 -> updateStudent(scanner);
                case 4 -> deleteStudent(scanner);
                case 5 -> {
                    System.out.println("\nGoodbye!");
                    running = false;
                }
                default -> System.out.println("[!] Invalid option. Please choose 1–5.\n");
            }
        }

        scanner.close();
    }


    private static void printMenu() {
        System.out.println(" ──────────────────────────────────────");
        System.out.println("│            MAIN MENU                 │");
        System.out.println(" ────────────────────────────────────── ");
        System.out.println("│  1. Add Student                      │");
        System.out.println("│  2. View All Students                │");
        System.out.println("│  3. Update Student                   │");
        System.out.println("│  4. Delete Student                   │");
        System.out.println("│  5. Exit                             │");
        System.out.println(" ────────────────────────────────────── ");
    }


    private static void addStudent(Scanner scanner) {
        System.out.println("\n--- Add New Student ---");

        String name   = readNonEmptyString(scanner, "Student Name   : ");
        String course = readNonEmptyString(scanner, "Course Name    : ");
        int    age    = readPositiveInt(scanner,    "Student Age    : ");

        String sql = "INSERT INTO students (name, course, age) VALUES (?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, name);
            stmt.setString(2, course);
            stmt.setInt(3, age);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                ResultSet keys = stmt.getGeneratedKeys();
                if (keys.next()) {
                    System.out.printf("%n[1] Student added successfully with ID = %d.%n%n",
                                      keys.getInt(1));
                }
            }

        } catch (SQLException e) {
            handleSQLException(e);
        }
    }


    private static void viewAllStudents() {
        System.out.println("\n--- All Students ---");

        String sql = "SELECT id, name, course, age FROM students ORDER BY id";

        try (Connection conn = getConnection();
             Statement  stmt = conn.createStatement();
             ResultSet  rs   = stmt.executeQuery(sql)) {

            // Table header
            System.out.println(" ────── ──────────────────────── ──────────────────────── ───── ");
            System.out.printf( "│ %-4s │ %-22s │ %-22s │ %-3s │%n", "ID", "Name", "Course", "Age |");
            System.out.println(" ────── ──────────────────────── ──────────────────────── ─────  ");

            int count = 0;
            while (rs.next()) {
                System.out.printf("│ %-4d │ %-22s │ %-22s │ %-3d │%n",
                        rs.getInt("id"),
                        truncate(rs.getString("name"),   22),
                        truncate(rs.getString("course"), 22),
                        rs.getInt("age"));
                count++;
            }

            System.out.println(" ────── ──────────────────────── ──────────────────────── ───── ");

            if (count == 0) {
                System.out.println("  (No students found.)");
            } else {
                System.out.printf("  Total: %d student(s)%n", count);
            }
            System.out.println();

        } catch (SQLException e) {
            handleSQLException(e);
        }
    }


    private static void updateStudent(Scanner scanner) {
        System.out.println("\n--- Update Student ---");
        viewAllStudents();

        int id = readPositiveInt(scanner, "Enter Student ID to update: ");

        if (studentExists(id)) {
            System.out.printf("[!] No student with ID %d found.%n%n", id);
            return;
        }

        System.out.println("Enter new details (leave blank to keep existing value):");
        String name   = readOptionalString(scanner, "New Name   : ");
        String course = readOptionalString(scanner, "New Course : ");
        String ageStr = readOptionalString(scanner, "New Age    : ");

        // Build dynamic UPDATE so unchanged fields are not overwritten
        StringBuilder sql = new StringBuilder("UPDATE students SET ");
        boolean hasUpdate = false;

        if (!name.isEmpty())   { sql.append("name = ?, ");   hasUpdate = true; }
        if (!course.isEmpty()) { sql.append("course = ?, "); hasUpdate = true; }
        if (!ageStr.isEmpty()) {
            try { Integer.parseInt(ageStr); }
            catch (NumberFormatException ex) {
                System.out.println("[!] Age must be a number. Update cancelled.\n");
                return;
            }
            sql.append("age = ?, ");
            hasUpdate = true;
        }

        if (!hasUpdate) {
            System.out.println("[!] No changes entered. Update cancelled.\n");
            return;
        }

        sql.setLength(sql.length() - 2);
        sql.append(" WHERE id = ?");

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            int paramIndex = 1;
            if (!name.isEmpty())   stmt.setString(paramIndex++, name);
            if (!course.isEmpty()) stmt.setString(paramIndex++, course);
            if (!ageStr.isEmpty()) stmt.setInt(paramIndex++, Integer.parseInt(ageStr));
            stmt.setInt(paramIndex, id);

            int rows = stmt.executeUpdate();
            System.out.printf("%n[✓] %d record(s) updated successfully.%n%n", rows);

        } catch (SQLException e) {
            handleSQLException(e);
        }
    }

    private static void deleteStudent(Scanner scanner) {
        System.out.println("\n--- Delete Student ---");
        viewAllStudents();

        int id = readPositiveInt(scanner, "Enter Student ID to delete: ");

        if (studentExists(id)) {
            System.out.printf("[!] No student with ID %d found.%n%n", id);
            return;
        }

        System.out.printf("Are you sure you want to delete student ID %d? (yes/no): ", id);
        String confirm = scanner.nextLine().trim().toLowerCase();

        if (!confirm.equals("yes") && !confirm.equals("y")) {
            System.out.println("Deletion cancelled.\n");
            return;
        }

        String sql = "DELETE FROM students WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, id);
            int rows = stmt.executeUpdate();
            System.out.printf("%n[✓] %d record(s) deleted successfully.%n%n", rows);

        } catch (SQLException e) {
            handleSQLException(e);
        }
    }

    private static boolean studentExists(int id) {
        String sql = "SELECT id FROM students WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();
            return !rs.next();
        } catch (SQLException e) {
            handleSQLException(e);
            return true;
        }
    }

    private static Connection getConnection() throws SQLException {
        try {
            return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
        } catch (SQLException e) {
            System.err.println("[ERROR] Unable to connect to the database.");
            System.err.println("        Check that MariaDB is running and credentials are correct.");
            throw e;  // re-throw so callers can handle / skip gracefully
        }
    }

    private static void handleSQLException(SQLException e) {
        System.err.println("\n[DATABASE ERROR] " + e.getMessage());
        // Provide hints for common error codes
        switch (e.getErrorCode()) {
            case 1045 -> System.err.println("  Hint: Access denied – check DB_USER and DB_PASS.");
            case 1049 -> System.err.println("  Hint: Database 'collegeDB' not found – run setup.sql.");
            case 1146 -> System.err.println("  Hint: Table 'students' not found – run setup.sql.");
            case 0    -> System.err.println("  Hint: Cannot reach MariaDB – is the server running? (sudo systemctl start mariadb)");
        }
        System.err.println("  SQL State : " + e.getSQLState());
        System.err.println("  Error Code: " + e.getErrorCode());
        System.out.println();
    }


    /** Read an integer; re-prompt on non-numeric input. */
    private static int readInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int value = scanner.nextInt();
                scanner.nextLine(); // consume newline
                return value;
            } catch (InputMismatchException e) {
                scanner.nextLine(); // discard bad token
                System.out.println("[!] Please enter a whole number.");
            }
        }
    }

    /** Read a positive integer; re-prompt on zero, negative, or non-numeric input. */
    private static int readPositiveInt(Scanner scanner, String prompt) {
        while (true) {
            int value = readInt(scanner, prompt);
            if (value > 0) return value;
            System.out.println("[!] Value must be greater than zero.");
        }
    }

    /** Read a non-empty string; re-prompt on blank input. */
    private static String readNonEmptyString(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) return input;
            System.out.println("[!] This field cannot be empty.");
        }
    }

    /** Read a string that may be left blank (for optional updates). */
    private static String readOptionalString(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    /** Truncate a string to maxLen characters for table formatting. */
    private static String truncate(String s, int maxLen) {
        if (s == null) return "";
        return s.length() <= maxLen ? s : s.substring(0, maxLen - 1) + "…";
    }
}
