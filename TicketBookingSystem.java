/**
 * REAL-TIME SCENARIO: Movie / Train Ticket Booking System
 * Topics: Multithreading, synchronized, ReentrantLock, wait/notify, ExecutorService
 *
 * Simulates a BookMyShow/IRCTC-like system where:
 * - Multiple users simultaneously try to book the same seats
 * - Thread-safety ensures no double booking
 * - Booking confirmations are processed concurrently
 */

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.atomic.AtomicInteger;

class SeatInventory {
    private final Map<String, String> seats = new HashMap<>(); // seatId -> status (AVAILABLE/BOOKED)
    private final ReentrantLock lock = new ReentrantLock();
    private final AtomicInteger bookedCount = new AtomicInteger(0);

    public SeatInventory(int totalSeats) {
        for (int i = 1; i <= totalSeats; i++) {
            seats.put("SEAT-" + i, "AVAILABLE");
        }
        System.out.println("🎬 Initialized " + totalSeats + " seats for booking.");
    }

    /**
     * Thread-safe seat booking using ReentrantLock
     */
    public String bookSeat(String userId) {
        lock.lock();
        try {
            Optional<String> availableSeat = seats.entrySet().stream()
                .filter(e -> e.getValue().equals("AVAILABLE"))
                .map(Map.Entry::getKey)
                .findFirst();

            if (availableSeat.isPresent()) {
                String seat = availableSeat.get();
                seats.put(seat, "BOOKED by " + userId);
                bookedCount.incrementAndGet();
                return seat;
            } else {
                return null; // No seats available
            }
        } finally {
            lock.unlock(); // Always release lock
        }
    }

    public void cancelBooking(String seatId, String userId) {
        lock.lock();
        try {
            String status = seats.get(seatId);
            if (status != null && status.contains(userId)) {
                seats.put(seatId, "AVAILABLE");
                bookedCount.decrementAndGet();
                System.out.println("❌ Booking cancelled for " + userId + " | Seat " + seatId + " is now available.");
            } else {
                System.out.println("⚠ Cannot cancel: " + seatId + " not booked by " + userId);
            }
        } finally {
            lock.unlock();
        }
    }

    public void printStatus() {
        System.out.println("\n===== Seat Status =====");
        seats.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(e -> System.out.println("  " + e.getKey() + " → " + e.getValue()));
        System.out.println("Total Booked: " + bookedCount.get() + "/" + seats.size());
    }
}

class BookingTask implements Runnable {
    private final String userId;
    private final SeatInventory inventory;
    private final List<String> bookingResults;

    public BookingTask(String userId, SeatInventory inventory, List<String> bookingResults) {
        this.userId = userId;
        this.inventory = inventory;
        this.bookingResults = bookingResults;
    }

    @Override
    public void run() {
        System.out.println("🔄 " + userId + " is attempting to book a seat...");
        try {
            // Simulate network delay
            Thread.sleep(new Random().nextInt(300));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        String seat = inventory.bookSeat(userId);
        synchronized (bookingResults) {
            if (seat != null) {
                String result = "✅ " + userId + " successfully booked " + seat;
                bookingResults.add(result);
                System.out.println(result);
            } else {
                String result = "❌ " + userId + " could NOT book — all seats taken!";
                bookingResults.add(result);
                System.out.println(result);
            }
        }
    }
}

// Producer-Consumer: Booking confirmation emailer
class ConfirmationQueue {
    private final Queue<String> queue = new LinkedList<>();
    private final int capacity = 5;

    public synchronized void produce(String confirmation) throws InterruptedException {
        while (queue.size() == capacity) {
            System.out.println("📨 Email queue full. Waiting...");
            wait();
        }
        queue.add(confirmation);
        System.out.println("📩 Queued confirmation: " + confirmation);
        notifyAll();
    }

    public synchronized String consume() throws InterruptedException {
        while (queue.isEmpty()) {
            wait();
        }
        String conf = queue.poll();
        notifyAll();
        return conf;
    }
}

public class TicketBookingSystem {
    public static void main(String[] args) throws InterruptedException {

        SeatInventory inventory = new SeatInventory(5); // Only 5 seats
        List<String> results = Collections.synchronizedList(new ArrayList<>());

        // 8 users trying to book at the same time
        String[] users = {"Alice", "Bob", "Charlie", "Deepa", "Eshwar",
                          "Farida", "Gopal", "Hema"};

        System.out.println("\n===== 🎟 Concurrent Booking Starts =====");
        ExecutorService executor = Executors.newFixedThreadPool(8);
        for (String user : users) {
            executor.submit(new BookingTask(user, inventory, results));
        }
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        // Print seat status
        inventory.printStatus();

        // Cancel a booking
        System.out.println("\n===== ❌ Cancellation Test =====");
        inventory.cancelBooking("SEAT-3", "Charlie");
        inventory.cancelBooking("SEAT-1", "Bob"); // Wrong user

        // Producer-Consumer: Confirmation emails
        System.out.println("\n===== 📧 Email Confirmation System =====");
        ConfirmationQueue confirmationQueue = new ConfirmationQueue();

        // Producer thread
        Thread producer = new Thread(() -> {
            results.stream().filter(r -> r.startsWith("✅")).forEach(r -> {
                try {
                    confirmationQueue.produce(r);
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        });

        // Consumer thread
        Thread consumer = new Thread(() -> {
            int count = (int) results.stream().filter(r -> r.startsWith("✅")).count();
            for (int i = 0; i < count; i++) {
                try {
                    String conf = confirmationQueue.consume();
                    System.out.println("📬 Email sent for: " + conf);
                    Thread.sleep(150);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });

        producer.start();
        consumer.start();
        producer.join();
        consumer.join();

        System.out.println("\n✅ All bookings processed.");
    }
}
