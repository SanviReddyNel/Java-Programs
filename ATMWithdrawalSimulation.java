/**
 * REAL-TIME SCENARIO: ATM Concurrent Cash Withdrawal
 * Topics: Multithreading, synchronized blocks, volatile, CountDownLatch, Semaphore
 *
 * Simulates multiple people withdrawing from the same bank account
 * simultaneously through different ATMs — race conditions handled safely.
 */

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

class BankAccount {
    private final String accountHolder;
    private volatile double balance;
    private final AtomicInteger transactionCount = new AtomicInteger(0);

    public BankAccount(String accountHolder, double initialBalance) {
        this.accountHolder = accountHolder;
        this.balance = initialBalance;
        System.out.println("💳 Account created for " + accountHolder + " with balance: ₹" + initialBalance);
    }

    /**
     * synchronized ensures only one ATM can debit at a time — prevents race condition
     */
    public synchronized boolean withdraw(double amount, String atmId) {
        String thread = Thread.currentThread().getName();
        System.out.printf("🏧 [%s | %s] Attempting withdrawal of ₹%.0f | Current Balance: ₹%.0f%n",
                atmId, thread, amount, balance);

        if (amount <= 0) {
            System.out.println("⚠ Invalid amount.");
            return false;
        }

        if (balance < amount) {
            System.out.printf("❌ [%s] Insufficient balance. Required: ₹%.0f | Available: ₹%.0f%n",
                    atmId, amount, balance);
            return false;
        }

        // Simulate processing time
        try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }

        balance -= amount;
        transactionCount.incrementAndGet();
        System.out.printf("✅ [%s] Withdrawal successful! ₹%.0f dispensed | New Balance: ₹%.0f%n",
                atmId, amount, balance);
        return true;
    }

    public synchronized void deposit(double amount) {
        balance += amount;
        System.out.printf("💰 Deposited ₹%.0f | New Balance: ₹%.0f%n", amount, balance);
    }

    public double getBalance() { return balance; }
    public int getTransactionCount() { return transactionCount.get(); }
    public String getAccountHolder() { return accountHolder; }
}

class ATMWithdrawalTask implements Runnable {
    private final BankAccount account;
    private final double amount;
    private final String atmId;
    private final CountDownLatch latch;

    public ATMWithdrawalTask(BankAccount account, double amount, String atmId, CountDownLatch latch) {
        this.account = account;
        this.amount = amount;
        this.atmId = atmId;
        this.latch = latch;
    }

    @Override
    public void run() {
        try {
            latch.await(); // Wait for all threads to be ready — simulates simultaneous access
            account.withdraw(amount, atmId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

class ATMNetwork {
    // Semaphore limits how many ATMs can process simultaneously (like real ATM network capacity)
    private final Semaphore semaphore;

    public ATMNetwork(int maxConcurrentATMs) {
        this.semaphore = new Semaphore(maxConcurrentATMs);
        System.out.println("🌐 ATM Network initialized with " + maxConcurrentATMs + " concurrent slots.");
    }

    public void processWithdrawal(BankAccount account, double amount, String atmId) {
        try {
            semaphore.acquire();
            System.out.println("🔐 [" + atmId + "] Acquired ATM network slot.");
            account.withdraw(amount, atmId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            semaphore.release();
            System.out.println("🔓 [" + atmId + "] Released ATM network slot.");
        }
    }
}

public class ATMWithdrawalSimulation {

    public static void main(String[] args) throws InterruptedException {

        // ---- Test 1: Race Condition Demo with CountDownLatch ----
        System.out.println("╔══════════════════════════════════════════════╗");
        System.out.println("║  TEST 1: Concurrent Withdrawals (synchronized) ║");
        System.out.println("╚══════════════════════════════════════════════╝");

        BankAccount account = new BankAccount("Sanvi Reddy", 50000);
        int numThreads = 6;
        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);

        double[] withdrawals = {10000, 15000, 8000, 20000, 12000, 5000};
        String[] atms = {"ATM-HYD-01", "ATM-HYD-02", "ATM-CHN-01", "ATM-BLR-01", "ATM-MUM-01", "ATM-DEL-01"};

        for (int i = 0; i < numThreads; i++) {
            executor.submit(new ATMWithdrawalTask(account, withdrawals[i], atms[i], startLatch));
        }

        Thread.sleep(200); // Let all threads get ready
        System.out.println("\n🚦 All ATMs ready. Releasing simultaneous access...\n");
        startLatch.countDown(); // Release all threads at once

        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        System.out.println("\n📊 Final Balance: ₹" + account.getBalance());
        System.out.println("📊 Total Successful Transactions: " + account.getTransactionCount());

        // ---- Test 2: Semaphore-limited ATM Network ----
        System.out.println("\n╔══════════════════════════════════════════════╗");
        System.out.println("║  TEST 2: ATM Network with Semaphore (max 2)   ║");
        System.out.println("╚══════════════════════════════════════════════╝");

        BankAccount account2 = new BankAccount("Ravi Kumar", 30000);
        ATMNetwork network = new ATMNetwork(2); // Only 2 ATMs can process at once
        ExecutorService executor2 = Executors.newFixedThreadPool(5);

        String[] atms2 = {"ATM-A", "ATM-B", "ATM-C", "ATM-D", "ATM-E"};
        double[] amounts2 = {5000, 4000, 6000, 3000, 7000};

        for (int i = 0; i < 5; i++) {
            final int idx = i;
            executor2.submit(() -> network.processWithdrawal(account2, amounts2[idx], atms2[idx]));
        }

        executor2.shutdown();
        executor2.awaitTermination(10, TimeUnit.SECONDS);

        System.out.println("\n📊 Final Balance: ₹" + account2.getBalance());

        System.out.println("\n✅ ATM Simulation Complete.");
    }
}
