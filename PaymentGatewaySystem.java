/**
 * REAL-TIME SCENARIO: Online Payment Gateway
 * Topics: Custom Exceptions, multi-catch, retry logic, exception hierarchy,
 *         try-with-resources, checked & unchecked exceptions
 *
 * Simulates a Razorpay/PayTM-like payment system that:
 * - Validates payment details before processing
 * - Handles network failures with retry logic
 * - Uses custom exception hierarchy for different failure types
 */

import java.util.*;

// ── Custom Exception Hierarchy ──

class PaymentException extends Exception {
    private final String txnId;
    private final String errorCode;

    public PaymentException(String txnId, String errorCode, String message) {
        super(message);
        this.txnId = txnId;
        this.errorCode = errorCode;
    }

    public PaymentException(String txnId, String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.txnId = txnId;
        this.errorCode = errorCode;
    }

    public String getTxnId() { return txnId; }
    public String getErrorCode() { return errorCode; }
}

class InsufficientFundsException extends PaymentException {
    private final double required;
    private final double available;

    public InsufficientFundsException(String txnId, double required, double available) {
        super(txnId, "PAY_001", String.format("Insufficient funds. Required: ₹%.2f | Available: ₹%.2f", required, available));
        this.required = required;
        this.available = available;
    }
}

class InvalidCardException extends PaymentException {
    public InvalidCardException(String txnId, String reason) {
        super(txnId, "PAY_002", "Invalid card details: " + reason);
    }
}

class PaymentGatewayTimeoutException extends PaymentException {
    public PaymentGatewayTimeoutException(String txnId) {
        super(txnId, "PAY_003", "Payment gateway timed out. Please retry.");
    }
}

class DailyLimitExceededException extends PaymentException {
    public DailyLimitExceededException(String txnId, double limit) {
        super(txnId, "PAY_004", String.format("Daily transaction limit of ₹%.2f exceeded.", limit));
    }
}

class FraudDetectedException extends PaymentException {
    public FraudDetectedException(String txnId, String reason) {
        super(txnId, "PAY_005", "Transaction flagged for fraud: " + reason);
    }
}

// ── Payment Models ──

class Card {
    String cardNumber;
    String holderName;
    String expiry;
    String cvv;
    double dailyLimit;
    double todaySpent;

    public Card(String cardNumber, String holderName, String expiry, String cvv, double dailyLimit) {
        this.cardNumber = cardNumber;
        this.holderName = holderName;
        this.expiry = expiry;
        this.cvv = cvv;
        this.dailyLimit = dailyLimit;
        this.todaySpent = 0;
    }

    public String getMaskedNumber() {
        return "**** **** **** " + cardNumber.substring(cardNumber.length() - 4);
    }
}

class Wallet {
    private String userId;
    private double balance;
    private List<String> transactions = new ArrayList<>();

    public Wallet(String userId, double balance) {
        this.userId = userId;
        this.balance = balance;
    }

    public double getBalance() { return balance; }

    public void deduct(double amount) throws InsufficientFundsException {
        if (amount > balance) throw new InsufficientFundsException("WALLET_TXN", amount, balance);
        balance -= amount;
        transactions.add(String.format("Debited ₹%.2f | Balance: ₹%.2f", amount, balance));
    }
}

// ── Payment Gateway (with retry) ──

class PaymentGateway implements AutoCloseable {
    private boolean connected = true;
    private static int callCount = 0;

    public String processPayment(String txnId, double amount, Card card) throws PaymentException {
        callCount++;
        // Simulate occasional timeout (every 2nd call times out)
        if (callCount % 2 == 0) {
            System.out.println("⚠ Gateway timeout on attempt " + callCount);
            throw new PaymentGatewayTimeoutException(txnId);
        }
        return "TXN_SUCCESS_" + System.currentTimeMillis();
    }

    @Override
    public void close() {
        connected = false;
        System.out.println("🔌 Payment gateway connection closed.");
    }
}

// ── Payment Service ──

class PaymentService {
    private static final int MAX_RETRIES = 3;
    private static final double FRAUD_THRESHOLD = 50000;

    public void pay(String txnId, double amount, Card card, Wallet wallet) {
        System.out.println("\n──────────────────────────────────────────");
        System.out.printf("💳 Processing TXN: %s | Amount: ₹%.2f | Card: %s%n",
                txnId, amount, card.getMaskedNumber());

        try {
            // Step 1: Validate card
            validateCard(txnId, card);

            // Step 2: Check fraud
            if (amount > FRAUD_THRESHOLD)
                throw new FraudDetectedException(txnId, "Amount exceeds ₹" + FRAUD_THRESHOLD + " threshold");

            // Step 3: Check daily limit
            if (card.todaySpent + amount > card.dailyLimit)
                throw new DailyLimitExceededException(txnId, card.dailyLimit);

            // Step 4: Check wallet balance
            wallet.deduct(amount);

            // Step 5: Call gateway with retry
            String confirmationId = processWithRetry(txnId, amount, card);

            card.todaySpent += amount;
            System.out.printf("✅ Payment SUCCESS! Confirmation ID: %s%n", confirmationId);

        } catch (InsufficientFundsException | DailyLimitExceededException e) {
            // Grouped: similar handling for fund-related issues
            System.out.println("❌ [" + e.getErrorCode() + "] " + e.getMessage());
            System.out.println("   Action: Ask user to add money or increase limit.");

        } catch (InvalidCardException e) {
            System.out.println("❌ [" + e.getErrorCode() + "] " + e.getMessage());
            System.out.println("   Action: Ask user to re-enter card details.");

        } catch (FraudDetectedException e) {
            System.out.println("🚨 [" + e.getErrorCode() + "] " + e.getMessage());
            System.out.println("   Action: Block card and alert user.");

        } catch (PaymentGatewayTimeoutException e) {
            System.out.println("⏱ [" + e.getErrorCode() + "] " + e.getMessage());
            System.out.println("   Action: Show retry option to user.");

        } catch (PaymentException e) {
            System.out.println("❌ Unexpected payment error [" + e.getErrorCode() + "]: " + e.getMessage());

        } finally {
            System.out.println("📝 TXN " + txnId + " audit log recorded.");
        }
    }

    private void validateCard(String txnId, Card card) throws InvalidCardException {
        if (card.cardNumber == null || card.cardNumber.length() != 16)
            throw new InvalidCardException(txnId, "Card number must be 16 digits");
        if (!card.expiry.matches("(0[1-9]|1[0-2])/[0-9]{2}"))
            throw new InvalidCardException(txnId, "Invalid expiry format (MM/YY)");
        if (card.cvv == null || card.cvv.length() != 3)
            throw new InvalidCardException(txnId, "CVV must be 3 digits");
    }

    private String processWithRetry(String txnId, double amount, Card card) throws PaymentException {
        int attempt = 0;
        while (attempt < MAX_RETRIES) {
            attempt++;
            try (PaymentGateway gateway = new PaymentGateway()) {
                System.out.println("🔄 Gateway attempt " + attempt + "...");
                return gateway.processPayment(txnId, amount, card);
            } catch (PaymentGatewayTimeoutException e) {
                if (attempt == MAX_RETRIES) {
                    System.out.println("❌ All " + MAX_RETRIES + " attempts failed.");
                    throw e;
                }
                System.out.println("↩ Retrying...");
            }
        }
        throw new PaymentGatewayTimeoutException(txnId);
    }
}

// ── Main ──
public class PaymentGatewaySystem {
    public static void main(String[] args) {
        PaymentService service = new PaymentService();
        Wallet wallet = new Wallet("sanvi_123", 30000);

        Card validCard   = new Card("1234567812345678", "Sanvi Reddy", "08/27", "123", 25000);
        Card invalidCard = new Card("12345",            "Ravi Kumar",  "13/99", "12",  25000);

        System.out.println("====== 💳 Payment Gateway Simulation ======");

        // 1. Successful payment (with gateway retry)
        service.pay("TXN001", 1500.00, validCard, wallet);

        // 2. Invalid card
        service.pay("TXN002", 500.00, invalidCard, wallet);

        // 3. Insufficient funds
        service.pay("TXN003", 35000.00, validCard, wallet);

        // 4. Daily limit exceeded
        service.pay("TXN004", 24000.00, validCard, wallet);

        // 5. Fraud detection
        service.pay("TXN005", 75000.00, validCard, wallet);

        System.out.println("\n✅ Payment gateway simulation complete.");
        System.out.printf("💰 Remaining wallet balance: ₹%.2f%n", wallet.getBalance());
    }
}
