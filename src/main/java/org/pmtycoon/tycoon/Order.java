package org.pmtycoon.tycoon;

public abstract class Order {
    private int quantity; // quantity can change but price is fixed
    private final double price;
    private final String orderType;

    public Order(int quantity, double price, String orderType) {
        this.quantity = quantity;
        this.price = price;
        this.orderType = orderType;
    }

    public int getQuantity() {
        return quantity;
    }

    public void updateQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getPrice() {
        return price;
    }

    public String getOrderType() {
        return orderType;
    }

    public double fixedValue() {
        return quantity * price;
    }

    // Abstract methods
    public abstract void printDescription();
}
