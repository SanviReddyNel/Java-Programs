/**
 * REAL-TIME SCENARIO: Student Report Card System
 * Topics: File I/O, BufferedReader/Writer, FileWriter, CSV parsing, try-with-resources
 *
 * Simulates a school management system that:
 * - Reads student data from a CSV file
 * - Calculates grades and totals
 * - Writes individual report cards to text files
 * - Generates a class summary report
 *
 * NOTE: This program creates sample input files automatically so you can run it directly.
 */

import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.time.LocalDate;

class StudentRecord {
    String rollNo;
    String name;
    Map<String, Integer> marks = new LinkedHashMap<>();

    public StudentRecord(String rollNo, String name) {
        this.rollNo = rollNo;
        this.name = name;
    }

    public void addMark(String subject, int mark) {
        marks.put(subject, mark);
    }

    public int getTotal() {
        return marks.values().stream().mapToInt(Integer::intValue).sum();
    }

    public double getPercentage() {
        return (double) getTotal() / (marks.size() * 100) * 100;
    }

    public String getGrade() {
        double pct = getPercentage();
        if (pct >= 90) return "A+";
        else if (pct >= 80) return "A";
        else if (pct >= 70) return "B";
        else if (pct >= 60) return "C";
        else if (pct >= 50) return "D";
        else return "F";
    }

    public boolean hasPassed() {
        return marks.values().stream().allMatch(m -> m >= 35);
    }
}

public class StudentReportSystem {

    static final String INPUT_FILE = "students.csv";
    static final String REPORTS_DIR = "reports";

    public static void main(String[] args) {
        try {
            // Step 1: Create sample CSV input
            createSampleCSV();

            // Step 2: Read and parse student data
            List<StudentRecord> students = readStudentsFromCSV(INPUT_FILE);

            // Step 3: Create reports directory
            Files.createDirectories(Paths.get(REPORTS_DIR));

            // Step 4: Generate individual report cards
            for (StudentRecord student : students) {
                generateReportCard(student);
            }

            // Step 5: Generate class summary
            generateClassSummary(students);

            System.out.println("\n✅ All report cards generated in '" + REPORTS_DIR + "/' folder.");
            System.out.println("✅ Class summary saved to '" + REPORTS_DIR + "/class_summary.txt'.");

        } catch (IOException e) {
            System.err.println("❌ File error: " + e.getMessage());
        }
    }

    // Creates a sample students.csv to demonstrate the program
    static void createSampleCSV() throws IOException {
        String[] data = {
            "RollNo,Name,Maths,Science,English,Hindi,Computer",
            "101,Sanvi Reddy,92,88,85,90,95",
            "102,Ravi Kumar,75,70,68,72,80",
            "103,Priya Singh,55,60,58,62,65",
            "104,Ankit Sharma,45,40,38,50,55",
            "105,Deepa Nair,98,95,92,88,97",
            "106,Suresh Babu,30,35,40,28,45",
            "107,Kavya Reddy,82,78,88,80,85",
            "108,Rahul Verma,65,70,60,68,72"
        };

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(INPUT_FILE))) {
            for (String line : data) {
                bw.write(line);
                bw.newLine();
            }
        }
        System.out.println("📄 Sample CSV created: " + INPUT_FILE);
    }

    static List<StudentRecord> readStudentsFromCSV(String filename) throws IOException {
        List<StudentRecord> students = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String headerLine = br.readLine();
            if (headerLine == null) throw new IOException("Empty CSV file.");
            String[] headers = headerLine.split(",");
            String[] subjects = Arrays.copyOfRange(headers, 2, headers.length);

            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split(",");
                StudentRecord student = new StudentRecord(parts[0].trim(), parts[1].trim());
                for (int i = 0; i < subjects.length; i++) {
                    student.addMark(subjects[i].trim(), Integer.parseInt(parts[i + 2].trim()));
                }
                students.add(student);
                System.out.println("📥 Read record: " + student.name);
            }
        }
        return students;
    }

    static void generateReportCard(StudentRecord student) throws IOException {
        String filename = REPORTS_DIR + "/report_" + student.rollNo + "_" + student.name.replace(" ", "_") + ".txt";

        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(filename)))) {
            pw.println("╔══════════════════════════════════════════════════╗");
            pw.println("║           STUDENT REPORT CARD 2024-25            ║");
            pw.println("╚══════════════════════════════════════════════════╝");
            pw.printf("%-20s: %s%n", "Student Name", student.name);
            pw.printf("%-20s: %s%n", "Roll Number", student.rollNo);
            pw.printf("%-20s: %s%n", "Date", LocalDate.now());
            pw.println("──────────────────────────────────────────────────");
            pw.printf("%-20s %-10s %-10s%n", "Subject", "Marks", "Max");
            pw.println("──────────────────────────────────────────────────");
            for (Map.Entry<String, Integer> entry : student.marks.entrySet()) {
                String status = entry.getValue() < 35 ? " ⚠ FAIL" : "";
                pw.printf("%-20s %-10d %-10s%s%n", entry.getKey(), entry.getValue(), "100", status);
            }
            pw.println("──────────────────────────────────────────────────");
            pw.printf("%-20s %-10d %-10s%n", "TOTAL", student.getTotal(), student.marks.size() * 100);
            pw.printf("%-20s %.2f%%%n", "Percentage", student.getPercentage());
            pw.printf("%-20s %s%n", "Grade", student.getGrade());
            pw.printf("%-20s %s%n", "Result", student.hasPassed() ? "✅ PASS" : "❌ FAIL");
            pw.println("══════════════════════════════════════════════════");
        }
        System.out.println("📄 Report card generated: " + filename);
    }

    static void generateClassSummary(List<StudentRecord> students) throws IOException {
        String filename = REPORTS_DIR + "/class_summary.txt";

        students.sort((a, b) -> Double.compare(b.getPercentage(), a.getPercentage()));
        long passed = students.stream().filter(StudentRecord::hasPassed).count();
        double classAvg = students.stream().mapToDouble(StudentRecord::getPercentage).average().orElse(0);

        try (PrintWriter pw = new PrintWriter(new BufferedWriter(new FileWriter(filename)))) {
            pw.println("╔══════════════════════════════════════════════════╗");
            pw.println("║              CLASS PERFORMANCE SUMMARY            ║");
            pw.println("╚══════════════════════════════════════════════════╝");
            pw.printf("%-5s %-20s %-10s %-10s %-6s %-8s%n",
                    "Rank", "Name", "Total", "Percent", "Grade", "Result");
            pw.println("──────────────────────────────────────────────────");
            int rank = 1;
            for (StudentRecord s : students) {
                pw.printf("%-5d %-20s %-10d %-10.2f %-6s %-8s%n",
                        rank++, s.name, s.getTotal(), s.getPercentage(),
                        s.getGrade(), s.hasPassed() ? "PASS" : "FAIL");
            }
            pw.println("──────────────────────────────────────────────────");
            pw.printf("Class Average  : %.2f%%%n", classAvg);
            pw.printf("Total Students : %d%n", students.size());
            pw.printf("Passed         : %d%n", passed);
            pw.printf("Failed         : %d%n", students.size() - passed);
            pw.printf("Pass Rate      : %.1f%%%n", (passed * 100.0) / students.size());
            pw.println("══════════════════════════════════════════════════");
        }
    }
}
