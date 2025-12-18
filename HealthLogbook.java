import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.logging.*;

// ----------------- User Class -----------------
class User {
    private String name;
    private int age;

    public User(String name, int age) {
        this.name = name;
        this.age = age;
    }

    public String getName() { return name; }
    public int getAge() { return age; }

    @Override
    public String toString() {
        return "User: " + name + ", Age: " + age;
    }
}

// ----------------- LogEntry Class -----------------
class LogEntry {
    protected LocalDate date;
    protected String notes;

    public LogEntry(LocalDate date, String notes) {
        this.date = date;
        this.notes = notes;
    }

    public LocalDate getDate() { return date; }
    public String getNotes() { return notes; }

    @Override
    public String toString() {
        return date + " | Notes: " + notes;
    }

    public String toCSV() {
        return date + "," + notes + ",";
    }
}

// ----------------- SymptomLogEntry (Inheritance) -----------------
class SymptomLogEntry extends LogEntry {
    private String symptoms;

    public SymptomLogEntry(LocalDate date, String notes, String symptoms) {
        super(date, notes);
        this.symptoms = symptoms;
    }

    public String getSymptoms() { return symptoms; }

    @Override
    public String toString() {
        return super.toString() + " | Symptoms: " + symptoms;
    }

    @Override
    public String toCSV() {
        return date + "," + notes + "," + symptoms;
    }
}

// ----------------- HealthLogbook Main -----------------
public class HealthLogbook {
    private static final String FILE_NAME = "health_logs.txt";
    private static final String CSV_FILE = "health_logs.csv";
    private static final Logger logger = Logger.getLogger("HealthLogbookLogger");
    private static List<LogEntry> entries = new ArrayList<>();

    static {
        try {
            LogManager.getLogManager().reset();
            FileHandler fh = new FileHandler("health_logbook.log", true);
            fh.setFormatter(new SimpleFormatter());
            logger.addHandler(fh);
            logger.setLevel(Level.INFO);
        } catch (IOException e) {
            System.err.println("Logging setup failed: " + e.getMessage());
        }
    }

    // ----------------- File I/O -----------------
    private static void loadEntries() {
        try {
            if (!Files.exists(Paths.get(FILE_NAME))) return;

            List<String> lines = Files.readAllLines(Paths.get(FILE_NAME));
            for (String line : lines) {
                String[] parts = line.split("\\|");
                LocalDate date = LocalDate.parse(parts[0].trim());
                String notes = parts[1].replace("Notes:", "").trim();
                if (line.contains("Symptoms:")) {
                    String symptoms = parts[2].replace("Symptoms:", "").trim();
                    entries.add(new SymptomLogEntry(date, notes, symptoms));
                } else {
                    entries.add(new LogEntry(date, notes));
                }
            }
            logger.info("Entries loaded from file.");
        } catch (Exception e) {
            logger.warning("Error loading entries: " + e.getMessage());
        }
    }

    private static void saveEntries() {
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(FILE_NAME))) {
            for (LogEntry entry : entries) {
                writer.write(entry.toString());
                writer.newLine();
            }
            logger.info("Entries saved to file.");
        } catch (IOException e) {
            logger.severe("Error saving entries: " + e.getMessage());
        }
    }

    private static void exportToCSV() {
        try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(CSV_FILE))) {
            writer.write("Date,Notes,Symptoms");
            writer.newLine();
            for (LogEntry entry : entries) {
                writer.write(entry.toCSV());
                writer.newLine();
            }
            System.out.println("Logs exported to " + CSV_FILE);
            logger.info("Entries exported to CSV.");
        } catch (IOException e) {
            logger.severe("Error exporting to CSV: " + e.getMessage());
        }
    }

    // ----------------- Features -----------------
    private static void reviewLogs() {
        if (entries.isEmpty()) {
            System.out.println("No entries found.");
            return;
        }
        entries.sort(Comparator.comparing(LogEntry::getDate));
        for (LogEntry entry : entries) {
            System.out.println(entry);
        }
        logger.info("Logs reviewed by user.");
    }

    private static void generateSummary() {
        System.out.println("===== Health Summary =====");
        System.out.println("Total Entries: " + entries.size());
        long symptomCount = entries.stream()
                .filter(e -> e instanceof SymptomLogEntry)
                .count();
        System.out.println("Entries with Symptoms: " + symptomCount);
        logger.info("Summary generated.");
    }

    private static void searchLogs(Scanner sc) {
        System.out.print("Enter keyword or date (YYYY-MM-DD): ");
        String query = sc.nextLine();
        boolean found = false;

        for (LogEntry entry : entries) {
            if (entry.toString().contains(query)) {
                System.out.println(entry);
                found = true;
            }
        }

        if (!found) {
            System.out.println("No matching entries found.");
        }
        logger.info("Search performed with query: " + query);
    }

    // ----------------- Add Entry (Auto Date Feature) -----------------
    private static void addEntry(Scanner sc) {
        try {
            LocalDate date;
            System.out.print("Use today's date automatically? (yes/no): ");
            String auto = sc.nextLine();

            if (auto.equalsIgnoreCase("yes")) {
                date = LocalDate.now();
                System.out.println("Date automatically set to: " + date);
            } else {
                System.out.print("Enter date (YYYY-MM-DD): ");
                date = LocalDate.parse(sc.nextLine());
            }

            System.out.print("Enter notes: ");
            String notes = sc.nextLine();

            System.out.print("Any symptoms? (yes/no): ");
            String choice = sc.nextLine();
            if (choice.equalsIgnoreCase("yes")) {
                System.out.print("Enter symptoms: ");
                String symptoms = sc.nextLine();
                entries.add(new SymptomLogEntry(date, notes, symptoms));
            } else {
                entries.add(new LogEntry(date, notes));
            }

            logger.info("New entry added with date: " + date);
        } catch (DateTimeParseException e) {
            System.out.println("Invalid date format. Use YYYY-MM-DD.");
            logger.warning("Invalid date input: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Invalid input. Please try again.");
            logger.warning("Invalid input while adding entry: " + e.getMessage());
        }
    }

    // ----------------- Delete Feature -----------------
    private static void deleteEntry(Scanner sc) {
        if (entries.isEmpty()) {
            System.out.println("No entries to delete.");
            return;
        }

        entries.sort(Comparator.comparing(LogEntry::getDate));
        System.out.println("===== Existing Entries =====");
        for (int i = 0; i < entries.size(); i++) {
            System.out.println((i + 1) + ". " + entries.get(i));
        }

        System.out.print("\nEnter the number of the entry to delete (or 0 to cancel): ");
        try {
            int choice = Integer.parseInt(sc.nextLine());
            if (choice == 0) {
                System.out.println("Deletion canceled.");
                return;
            }
            if (choice < 1 || choice > entries.size()) {
                System.out.println("Invalid selection.");
                return;
            }

            LogEntry removed = entries.remove(choice - 1);
            System.out.println("Deleted: " + removed);
            logger.info("Deleted entry: " + removed);

            // Auto-save after delete
            saveEntries();
            System.out.println("Changes saved.");
        } catch (NumberFormatException e) {
            System.out.println("Invalid input. Please enter a valid number.");
            logger.warning("Invalid delete input: " + e.getMessage());
        }
    }

    // ----------------- Menu -----------------
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("=== Personal Health Logbook ===");

        System.out.print("Enter your name: ");
        String name = sc.nextLine();
        int age = 0;
        while (true) {
            try {
                System.out.print("Enter your age: ");
                age = Integer.parseInt(sc.nextLine());
                break;
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Please enter a valid age.");
            }
        }
        User user = new User(name, age);
        logger.info("User created: " + user);

        loadEntries();

        while (true) {
            System.out.println("\n1. Add Entry");
            System.out.println("2. Review Logs");
            System.out.println("3. Search Logs");
            System.out.println("4. Generate Summary");
            System.out.println("5. Export to CSV");
            System.out.println("6. Delete Entry");
            System.out.println("7. Save & Exit");
            System.out.print("Choose an option: ");
            String choice = sc.nextLine();

            switch (choice) {
                case "1": addEntry(sc); break;
                case "2": reviewLogs(); break;
                case "3": searchLogs(sc); break;
                case "4": generateSummary(); break;
                case "5": exportToCSV(); break;
                case "6": deleteEntry(sc); break;
                case "7": saveEntries();
                          System.out.println("Goodbye!");
                          logger.info("Program exited.");
                          return;
                default: System.out.println("Invalid choice. Try again.");
            }
        }
    }
}
