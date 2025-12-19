package org.pmtycoon.tycoon;

public class BuyOrder extends Order {
    public BuyOrder(int quantity, double price) {
        super(quantity, price, "BUY");

        this.printDescription();
    }

    public double unrealizedValue(double currentPrice) {
        return currentPrice * getQuantity();
    }

    public double unrealizedReturn(double currentPrice) {
        return (currentPrice - getPrice()) * getQuantity();
    }

    public double realizeReturn(int sellQuantity, double sellPrice) {
        updateQuantity(getQuantity() - sellQuantity);
        return (sellPrice - getPrice()) * getQuantity();
    }

    @Override
    public void printDescription() {
        System.out.println("BOUGHT " + getQuantity() + " shares @ $" + getPrice());
    }
}
