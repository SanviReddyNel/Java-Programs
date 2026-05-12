/**
 * REAL-TIME SCENARIO: Hospital Patient Management System
 * Topics: Custom Exceptions, multi-catch, finally, exception chaining, checked vs unchecked
 *
 * Simulates a hospital system where:
 * - Patients are registered and assigned doctors
 * - Custom exceptions handle invalid data, bed unavailability, billing errors
 * - Exception chaining tracks root causes
 */

import java.util.*;
import java.time.LocalDate;

// ── Custom Exception Hierarchy ──

class HospitalException extends Exception {
    private final String errorCode;

    public HospitalException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public HospitalException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() { return errorCode; }
}

class PatientNotFoundException extends HospitalException {
    public PatientNotFoundException(String patientId) {
        super("ERR_PATIENT_404", "Patient not found with ID: " + patientId);
    }
}

class BedNotAvailableException extends HospitalException {
    public BedNotAvailableException(String ward) {
        super("ERR_BED_UNAVAIL", "No beds available in ward: " + ward);
    }
}

class InvalidPatientDataException extends HospitalException {
    public InvalidPatientDataException(String field, String reason) {
        super("ERR_INVALID_DATA", "Invalid patient data - " + field + ": " + reason);
    }
}

class BillingException extends HospitalException {
    public BillingException(String message, Throwable cause) {
        super("ERR_BILLING", message, cause);
    }
}

class DoctorNotAvailableException extends HospitalException {
    public DoctorNotAvailableException(String doctorName, String reason) {
        super("ERR_DOCTOR_UNAVAIL", "Doctor " + doctorName + " unavailable: " + reason);
    }
}

// ── Domain Classes ──

class Patient {
    private String patientId;
    private String name;
    private int age;
    private String bloodGroup;
    private String ward;
    private LocalDate admissionDate;
    private List<String> treatments = new ArrayList<>();

    public Patient(String patientId, String name, int age, String bloodGroup) throws InvalidPatientDataException {
        if (name == null || name.trim().isEmpty()) throw new InvalidPatientDataException("name", "cannot be empty");
        if (age <= 0 || age > 150) throw new InvalidPatientDataException("age", "must be between 1 and 150, got: " + age);
        if (!bloodGroup.matches("(A|B|AB|O)[+-]")) throw new InvalidPatientDataException("bloodGroup", "invalid format: " + bloodGroup);

        this.patientId = patientId;
        this.name = name;
        this.age = age;
        this.bloodGroup = bloodGroup;
        this.admissionDate = LocalDate.now();
    }

    public void addTreatment(String treatment) { treatments.add(treatment); }

    public String getPatientId() { return patientId; }
    public String getName() { return name; }
    public void setWard(String ward) { this.ward = ward; }

    @Override
    public String toString() {
        return String.format("Patient[%s | %s | Age: %d | Blood: %s | Ward: %s]",
                patientId, name, age, bloodGroup, ward != null ? ward : "Not Assigned");
    }
}

class Doctor {
    String name;
    String specialization;
    boolean available;
    int maxPatientsPerDay;
    int currentPatients;

    public Doctor(String name, String specialization, int maxPatients) {
        this.name = name;
        this.specialization = specialization;
        this.maxPatientsPerDay = maxPatients;
        this.available = true;
        this.currentPatients = 0;
    }

    public void assignPatient(String patientName) throws DoctorNotAvailableException {
        if (!available) throw new DoctorNotAvailableException(name, "on leave");
        if (currentPatients >= maxPatientsPerDay)
            throw new DoctorNotAvailableException(name, "daily limit of " + maxPatientsPerDay + " patients reached");
        currentPatients++;
        System.out.println("✅ Dr. " + name + " assigned to patient: " + patientName);
    }
}

class Hospital {
    private final Map<String, Patient> patients = new HashMap<>();
    private final Map<String, Integer> wardBeds = new HashMap<>();
    private final List<Doctor> doctors = new ArrayList<>();

    public Hospital() {
        wardBeds.put("General",    10);
        wardBeds.put("ICU",         3);
        wardBeds.put("Pediatrics",  5);
        wardBeds.put("Cardiology",  4);
    }

    public void addDoctor(Doctor d) { doctors.add(d); }

    public void admitPatient(Patient patient, String ward) throws HospitalException {
        int beds = wardBeds.getOrDefault(ward, 0);
        if (beds <= 0) throw new BedNotAvailableException(ward);
        wardBeds.put(ward, beds - 1);
        patient.setWard(ward);
        patients.put(patient.getPatientId(), patient);
        System.out.println("🏥 Patient admitted: " + patient);
    }

    public Patient getPatient(String id) throws PatientNotFoundException {
        Patient p = patients.get(id);
        if (p == null) throw new PatientNotFoundException(id);
        return p;
    }

    public void assignDoctor(String patientId, String specialization) throws HospitalException {
        Patient patient = getPatient(patientId); // throws PatientNotFoundException
        Doctor doc = doctors.stream()
            .filter(d -> d.specialization.equalsIgnoreCase(specialization))
            .findFirst()
            .orElseThrow(() -> new DoctorNotAvailableException("any", "no doctor with specialization: " + specialization));
        doc.assignPatient(patient.getName());
    }

    public void generateBill(String patientId, double amount) throws HospitalException {
        try {
            Patient patient = getPatient(patientId);
            if (amount < 0) throw new ArithmeticException("Negative billing amount: " + amount);
            System.out.printf("🧾 Bill generated for %s: ₹%.2f%n", patient.getName(), amount);
        } catch (ArithmeticException e) {
            throw new BillingException("Billing calculation failed for patient: " + patientId, e);
        }
    }
}

// ── Main ──
public class HospitalManagement {
    public static void main(String[] args) {

        Hospital hospital = new Hospital();
        hospital.addDoctor(new Doctor("Dr. Sharma",   "Cardiology",  5));
        hospital.addDoctor(new Doctor("Dr. Rao",      "Pediatrics",  8));
        hospital.addDoctor(new Doctor("Dr. Mehta",    "General",    10));

        System.out.println("====== 🏥 Hospital Patient Management ======\n");

        // ── Test 1: Successful flow ──
        System.out.println("── Test 1: Normal Admission ──");
        try {
            Patient p1 = new Patient("P001", "Sanvi Reddy", 23, "B+");
            hospital.admitPatient(p1, "General");
            hospital.assignDoctor("P001", "General");
            hospital.generateBill("P001", 15000.50);
        } catch (HospitalException e) {
            System.out.println("❌ [" + e.getErrorCode() + "] " + e.getMessage());
        }

        // ── Test 2: Invalid patient data ──
        System.out.println("\n── Test 2: Invalid Patient Data ──");
        try {
            Patient p2 = new Patient("P002", "", -5, "XY");
        } catch (InvalidPatientDataException e) {
            System.out.println("❌ [" + e.getErrorCode() + "] " + e.getMessage());
        }

        // ── Test 3: Bed not available (exhaust ICU beds) ──
        System.out.println("\n── Test 3: ICU Bed Exhaustion ──");
        try {
            for (int i = 1; i <= 5; i++) {
                Patient p = new Patient("ICU00" + i, "Patient " + i, 40 + i, "O+");
                hospital.admitPatient(p, "ICU");
            }
        } catch (InvalidPatientDataException e) {
            System.out.println("❌ Data Error: " + e.getMessage());
        } catch (BedNotAvailableException e) {
            System.out.println("❌ [" + e.getErrorCode() + "] " + e.getMessage());
        } catch (HospitalException e) {
            System.out.println("❌ Hospital Error: " + e.getMessage());
        }

        // ── Test 4: Patient not found ──
        System.out.println("\n── Test 4: Patient Not Found ──");
        try {
            hospital.getPatient("P999");
        } catch (PatientNotFoundException e) {
            System.out.println("❌ [" + e.getErrorCode() + "] " + e.getMessage());
        }

        // ── Test 5: Billing error with exception chaining ──
        System.out.println("\n── Test 5: Billing Error (Exception Chaining) ──");
        try {
            hospital.generateBill("P001", -500);
        } catch (BillingException e) {
            System.out.println("❌ [" + e.getErrorCode() + "] " + e.getMessage());
            System.out.println("   Root cause: " + e.getCause().getMessage());
        } catch (HospitalException e) {
            System.out.println("❌ " + e.getMessage());
        }

        // ── Test 6: finally block demonstration ──
        System.out.println("\n── Test 6: finally Block ──");
        Scanner scanner = new Scanner(System.in);
        try {
            System.out.println("Attempting to fetch patient P002...");
            hospital.getPatient("P002");
        } catch (PatientNotFoundException e) {
            System.out.println("❌ Caught: " + e.getMessage());
        } finally {
            scanner.close();
            System.out.println("🔒 Resources released in finally block.");
        }

        System.out.println("\n✅ Hospital system demo complete.");
    }
}
