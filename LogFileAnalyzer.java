/**
 * REAL-TIME SCENARIO: Application Log File Analyzer
 * Topics: File I/O, NIO (Files, Paths), BufferedReader, String parsing, try-with-resources
 *
 * Simulates a DevOps/support tool that:
 * - Reads application log files
 * - Filters ERROR and WARNING entries
 * - Counts log levels
 * - Extracts and saves error summary to a new file
 *
 * NOTE: Automatically creates a sample log file to run directly.
 */

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.stream.*;

public class LogFileAnalyzer {

    static final String LOG_FILE = "application.log";
    static final String ERROR_REPORT = "error_report.txt";

    public static void main(String[] args) {
        try {
            // Generate a sample log file
            generateSampleLog();

            // Analyze it
            analyzeLog();

        } catch (IOException e) {
            System.err.println("❌ Error: " + e.getMessage());
        }
    }

    static void generateSampleLog() throws IOException {
        String[] levels = {"INFO", "INFO", "INFO", "WARN", "ERROR", "DEBUG"};
        String[] messages = {
            "Application started successfully",
            "User login: user_id=1042",
            "Database connection established",
            "Response time exceeded 2s for /api/products",
            "NullPointerException in OrderService.java:142",
            "Cache miss for key: product_7834",
            "Payment gateway timeout for txn_id=TXN9921",
            "User logout: user_id=1042",
            "Failed to connect to inventory service after 3 retries",
            "Scheduled job 'cleanup' started",
            "OutOfMemoryError: Java heap space",
            "Scheduled job 'cleanup' completed",
            "Invalid token for user_id=2031",
            "Order placed successfully: ORD20250512",
            "SocketException: Connection reset by peer",
        };

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        LocalDateTime time = LocalDateTime.now().minusHours(2);

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(LOG_FILE))) {
            Random rand = new Random();
            for (String msg : messages) {
                String level = msg.contains("Exception") || msg.contains("Error") || msg.contains("Failed") || msg.contains("timeout")
                        ? "ERROR"
                        : msg.contains("exceeded") || msg.contains("Invalid") || msg.contains("miss")
                        ? "WARN"
                        : levels[rand.nextInt(3)];
                bw.write("[" + time.format(fmt) + "] [" + level + "] " + msg);
                bw.newLine();
                time = time.plusMinutes(rand.nextInt(10) + 1);
            }
        }
        System.out.println("📄 Sample log file created: " + LOG_FILE);
    }

    static void analyzeLog() throws IOException {
        List<String> allLines = Files.readAllLines(Paths.get(LOG_FILE));

        Map<String, List<String>> grouped = new LinkedHashMap<>();
        grouped.put("ERROR", new ArrayList<>());
        grouped.put("WARN",  new ArrayList<>());
        grouped.put("INFO",  new ArrayList<>());
        grouped.put("DEBUG", new ArrayList<>());

        for (String line : allLines) {
            for (String level : grouped.keySet()) {
                if (line.contains("[" + level + "]")) {
                    grouped.get(level).add(line);
                    break;
                }
            }
        }

        // Console Summary
        System.out.println("\n╔══════════════════════════════════════════╗");
        System.out.println("║         LOG ANALYSIS SUMMARY              ║");
        System.out.println("╚══════════════════════════════════════════╝");
        System.out.printf("  Total log entries : %d%n", allLines.size());
        grouped.forEach((level, lines) ->
            System.out.printf("  %-8s : %d entries%n", level, lines.size()));

        System.out.println("\n─── ERROR Entries ───");
        grouped.get("ERROR").forEach(l -> System.out.println("  🔴 " + l));

        System.out.println("\n─── WARNING Entries ───");
        grouped.get("WARN").forEach(l -> System.out.println("  🟡 " + l));

        // Write error report to file
        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(ERROR_REPORT)))) {
            pw.println("ERROR & WARNING REPORT - Generated: " + LocalDateTime.now());
            pw.println("=".repeat(60));

            pw.println("\n[ERRORS]");
            grouped.get("ERROR").forEach(pw::println);

            pw.println("\n[WARNINGS]");
            grouped.get("WARN").forEach(pw::println);

            pw.println("\n[SUMMARY]");
            pw.println("Total Errors   : " + grouped.get("ERROR").size());
            pw.println("Total Warnings : " + grouped.get("WARN").size());
        }
        System.out.println("\n✅ Error report saved to: " + ERROR_REPORT);

        // Most frequent error keywords
        System.out.println("\n─── Top Error Keywords ───");
        grouped.get("ERROR").stream()
            .flatMap(line -> Arrays.stream(line.split("\\s+")))
            .filter(word -> word.endsWith("Exception") || word.endsWith("Error") || word.endsWith("timeout"))
            .collect(Collectors.groupingBy(w -> w, Collectors.counting()))
            .entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
            .forEach(e -> System.out.println("  " + e.getKey() + " → " + e.getValue() + " occurrence(s)"));
    }
}
