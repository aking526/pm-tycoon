package org.pmtycoon.tycoon;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;

// We assume there is infinite liquidity at the current price and do not implement an actual order book

public class Position {
    private final int marketId;
    private final String positionType; // "YES" or "NO"

    // history and current
    private ArrayList<BuyOrder> buyOrderHistory;
    private ArrayList<SellOrder> sellOrderHistory;
    private Queue<BuyOrder> shares;

    // global vars tracked across orders
    private int numShares;

    public Position(int marketId, String positionType) {
        this.marketId = marketId;
        this.positionType = positionType;

        this.buyOrderHistory = new ArrayList<>();
        this.sellOrderHistory = new ArrayList<>();
        this.shares = new LinkedList<>();
    }

    public int getNumShares() {
        return numShares;
    }

    public void addBuyOrder(BuyOrder buyOrder) {
        int q = buyOrder.getQuantity();
        double p = buyOrder.getPrice();

        buyOrderHistory.add(buyOrder);
        // create new object b/c potentially make changes to it, but want history as pure
        shares.add(new BuyOrder(q, p));

        numShares += q;
    }

    public double addSellOrder(SellOrder sellOrder) {
        int q = sellOrder.getQuantity();
        double p = sellOrder.getPrice();

        // this error checking logic should already be handled, but just double check
        if (q > numShares) {
            System.out.println("Sell order quantity exceeds existing holdings. Order not executed.");
            return 0;
        }

        double returns = 0;
        int toSell = q;
        while (toSell > 0  && !shares.isEmpty()) {
            BuyOrder front = shares.peek();
            if (front.getQuantity() > toSell) {
                returns += front.realizeReturn(q, p);
                toSell = 0;
                numShares -= q;
                sellOrder.addFill(q, front.getPrice());
            } else {
                int sellNow = front.getQuantity();
                returns += front.realizeReturn(sellNow, p);
                toSell -= sellNow;
                numShares -= sellNow;
                sellOrder.addFill(sellNow, front.getPrice());
                // only remove from queue when all shares from buy order exhausted
                shares.remove();
            }
        }

        sellOrderHistory.add(sellOrder);

        return returns;
    }

    public double[] getUnrealizedReturn(double currentPrice) {
        double returns = 0.0;
        double paid = 0.0;
        for (BuyOrder buyOrder : shares) {
            returns += buyOrder.unrealizedReturn(currentPrice);
            paid += buyOrder.fixedValue();
        }
        if (paid == 0.0) {
            return new double[]{0.0, 0.0};
        }
        return new double[]{returns, returns / paid};
    }

    public double getUnrealizedValue(double currentPrice) {
        double value = 0.0;
        for (BuyOrder buyOrder : shares) {
            value += buyOrder.unrealizedValue(currentPrice);
        }
        return value;
    }

    public double getAvgPrice() {
        if (shares.isEmpty()) {
            return 0.0;
        }

        double value = 0;
        for (BuyOrder buyOrder : shares) {
            value += buyOrder.getPrice();
        }
        return value / ((double) numShares);
    }
}
