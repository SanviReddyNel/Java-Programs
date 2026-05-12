/**
 * REAL-TIME SCENARIO: Online Food Order Tracking System
 * Topics: OOP, Observer Pattern, Enums, Interfaces
 *
 * Simulates a Swiggy/Zomato-like order tracking system where:
 * - An Order goes through multiple status stages
 * - Customer and DeliveryAgent are notified at each stage (Observer Pattern)
 */

import java.util.*;

// Order Status Enum
enum OrderStatus {
    PLACED, CONFIRMED, PREPARING, OUT_FOR_DELIVERY, DELIVERED, CANCELLED
}

// Observer Interface
interface OrderObserver {
    void update(String orderId, OrderStatus status);
}

// Concrete Observers
class Customer implements OrderObserver {
    private String name;

    public Customer(String name) { this.name = name; }

    @Override
    public void update(String orderId, OrderStatus status) {
        System.out.println("[Customer - " + name + "] Order #" + orderId + " update: " + status);
    }
}

class DeliveryAgent implements OrderObserver {
    private String agentName;

    public DeliveryAgent(String agentName) { this.agentName = agentName; }

    @Override
    public void update(String orderId, OrderStatus status) {
        if (status == OrderStatus.OUT_FOR_DELIVERY || status == OrderStatus.DELIVERED) {
            System.out.println("[Delivery Agent - " + agentName + "] Assigned to Order #" + orderId + " | Status: " + status);
        }
    }
}

class Restaurant implements OrderObserver {
    private String restaurantName;

    public Restaurant(String restaurantName) { this.restaurantName = restaurantName; }

    @Override
    public void update(String orderId, OrderStatus status) {
        if (status == OrderStatus.CONFIRMED || status == OrderStatus.PREPARING) {
            System.out.println("[Restaurant - " + restaurantName + "] Order #" + orderId + " → " + status);
        }
    }
}

// Food Item
class FoodItem {
    String name;
    double price;
    int quantity;

    public FoodItem(String name, double price, int quantity) {
        this.name = name;
        this.price = price;
        this.quantity = quantity;
    }

    public double getTotal() { return price * quantity; }

    @Override
    public String toString() {
        return quantity + "x " + name + " @ ₹" + price + " = ₹" + getTotal();
    }
}

// Order (Observable)
class Order {
    private String orderId;
    private List<FoodItem> items = new ArrayList<>();
    private OrderStatus status;
    private List<OrderObserver> observers = new ArrayList<>();

    public Order(String orderId) {
        this.orderId = orderId;
        this.status = OrderStatus.PLACED;
    }

    public void addObserver(OrderObserver observer) { observers.add(observer); }

    public void addItem(FoodItem item) { items.add(item); }

    public void updateStatus(OrderStatus newStatus) {
        this.status = newStatus;
        System.out.println("\n>> Order #" + orderId + " status changed to: " + newStatus);
        notifyObservers();
    }

    private void notifyObservers() {
        for (OrderObserver observer : observers) {
            observer.update(orderId, status);
        }
    }

    public void printBill() {
        System.out.println("\n========== BILL for Order #" + orderId + " ==========");
        double total = 0;
        for (FoodItem item : items) {
            System.out.println("  " + item);
            total += item.getTotal();
        }
        double tax = total * 0.05;
        double deliveryFee = 40;
        System.out.println("  ----------------------------------------");
        System.out.println("  Subtotal   : ₹" + total);
        System.out.println("  GST (5%)   : ₹" + tax);
        System.out.println("  Delivery   : ₹" + deliveryFee);
        System.out.println("  TOTAL      : ₹" + (total + tax + deliveryFee));
        System.out.println("==============================================");
    }
}

// Main
public class FoodOrderTracking {
    public static void main(String[] args) throws InterruptedException {
        // Create stakeholders
        Customer customer = new Customer("Sanvi Reddy");
        Restaurant restaurant = new Restaurant("Spice Garden");
        DeliveryAgent agent = new DeliveryAgent("Ramesh");

        // Create order
        Order order = new Order("ORD20250512");
        order.addObserver(customer);
        order.addObserver(restaurant);
        order.addObserver(agent);

        // Add items
        order.addItem(new FoodItem("Paneer Butter Masala", 280, 1));
        order.addItem(new FoodItem("Butter Naan", 60, 3));
        order.addItem(new FoodItem("Mango Lassi", 90, 2));

        // Simulate order lifecycle
        order.updateStatus(OrderStatus.CONFIRMED);
        Thread.sleep(500);
        order.updateStatus(OrderStatus.PREPARING);
        Thread.sleep(500);
        order.updateStatus(OrderStatus.OUT_FOR_DELIVERY);
        Thread.sleep(500);
        order.updateStatus(OrderStatus.DELIVERED);

        // Print final bill
        order.printBill();
    }
}
