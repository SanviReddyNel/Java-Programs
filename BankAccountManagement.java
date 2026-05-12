/**
 * REAL-TIME SCENARIO: Bank Account Management System
 * Topics: OOP, Singleton, Strategy, Inheritance
 *
 * Simulates a basic banking system where:
 * - A Bank (Singleton) manages all accounts
 * - Different account types (Savings, Current) extend a base Account
 * - Interest calculation strategy changes based on account type
 */

import java.util.*;

// Strategy Pattern - Interest Calculation
interface InterestStrategy {
    double calculateInterest(double balance);
}

class SavingsInterest implements InterestStrategy {
    @Override
    public double calculateInterest(double balance) {
        return balance * 0.06; // 6% annual interest
    }
}

class CurrentInterest implements InterestStrategy {
    @Override
    public double calculateInterest(double balance) {
        return balance * 0.02; // 2% annual interest
    }
}

// Abstract Base Class
abstract class Account {
    private String accountNumber;
    private String holderName;
    protected double balance;
    private InterestStrategy interestStrategy;
    private List<String> transactionHistory = new ArrayList<>();

    public Account(String accountNumber, String holderName, double initialBalance, InterestStrategy strategy) {
        this.accountNumber = accountNumber;
        this.holderName = holderName;
        this.balance = initialBalance;
        this.interestStrategy = strategy;
        transactionHistory.add("Account opened with balance: ₹" + initialBalance);
    }

    public void deposit(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Deposit amount must be positive.");
        balance += amount;
        transactionHistory.add("Deposited: ₹" + amount + " | Balance: ₹" + balance);
        System.out.println("✔ Deposited ₹" + amount + " to " + holderName + "'s account.");
    }

    public void withdraw(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Withdrawal amount must be positive.");
        if (amount > balance) throw new IllegalStateException("Insufficient balance.");
        balance -= amount;
        transactionHistory.add("Withdrawn: ₹" + amount + " | Balance: ₹" + balance);
        System.out.println("✔ Withdrawn ₹" + amount + " from " + holderName + "'s account.");
    }

    public void applyInterest() {
        double interest = interestStrategy.calculateInterest(balance);
        balance += interest;
        transactionHistory.add("Interest applied: ₹" + interest + " | Balance: ₹" + balance);
        System.out.println("✔ Interest of ₹" + interest + " applied to " + holderName + "'s account.");
    }

    public void printStatement() {
        System.out.println("\n--- Statement for " + holderName + " [" + accountNumber + "] ---");
        transactionHistory.forEach(t -> System.out.println("  " + t));
        System.out.println("  Current Balance: ₹" + balance);
        System.out.println("----------------------------------------------");
    }

    public String getAccountNumber() { return accountNumber; }
    public double getBalance() { return balance; }
}

// Concrete Account Types
class SavingsAccount extends Account {
    public SavingsAccount(String accNo, String name, double balance) {
        super(accNo, name, balance, new SavingsInterest());
    }
}

class CurrentAccount extends Account {
    private double overdraftLimit = 10000;

    public CurrentAccount(String accNo, String name, double balance) {
        super(accNo, name, balance, new CurrentInterest());
    }

    @Override
    public void withdraw(double amount) {
        if (amount > balance + overdraftLimit)
            throw new IllegalStateException("Exceeds overdraft limit of ₹" + overdraftLimit);
        balance -= amount;
        System.out.println("✔ Withdrawn ₹" + amount + " (overdraft may apply).");
    }
}

// Singleton Bank
class Bank {
    private static Bank instance;
    private Map<String, Account> accounts = new HashMap<>();

    private Bank() {}

    public static Bank getInstance() {
        if (instance == null) instance = new Bank();
        return instance;
    }

    public void addAccount(Account account) {
        accounts.put(account.getAccountNumber(), account);
        System.out.println("✔ Account " + account.getAccountNumber() + " registered with the bank.");
    }

    public Account getAccount(String accNo) {
        Account acc = accounts.get(accNo);
        if (acc == null) throw new NoSuchElementException("Account not found: " + accNo);
        return acc;
    }

    public void transfer(String fromAccNo, String toAccNo, double amount) {
        Account from = getAccount(fromAccNo);
        Account to = getAccount(toAccNo);
        from.withdraw(amount);
        to.deposit(amount);
        System.out.println("✔ Transferred ₹" + amount + " from " + fromAccNo + " to " + toAccNo);
    }
}

// Main
public class BankAccountManagement {
    public static void main(String[] args) {
        Bank bank = Bank.getInstance();

        // Create accounts
        Account savings = new SavingsAccount("SAV001", "Sanvi Reddy", 50000);
        Account current = new CurrentAccount("CUR001", "Ravi Kumar", 100000);

        bank.addAccount(savings);
        bank.addAccount(current);

        // Operations
        savings.deposit(10000);
        savings.withdraw(5000);
        savings.applyInterest();

        current.deposit(20000);
        current.withdraw(15000);
        current.applyInterest();

        // Transfer
        bank.transfer("CUR001", "SAV001", 5000);

        // Statements
        savings.printStatement();
        current.printStatement();
    }
}
