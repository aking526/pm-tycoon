package org.pmtycoon.tycoon;

import java.util.Map;
import java.util.HashMap;

public class SellOrder extends Order {
    private Map<Double, Integer> filledBuyOrders;

    public SellOrder(int quantity, double price) {
        super(quantity, price, "SELL");

        this.filledBuyOrders = new HashMap<>();

        this.printDescription();
    }

    @Override
    public void printDescription() {
        System.out.println("SOLD " + getQuantity() + " shares @ $" + getPrice());
    }

    public void addFill(int quantity, double price) {
        filledBuyOrders.put(price, quantity);
    }
}
