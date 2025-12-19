package org.pmtycoon.tycoon;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

public class EngineTest {
    Engine engine;
    static final double START_CASH = 1000.0;

    @BeforeEach
    public void setUp() {
        engine = new Engine();
    }

    @Test
    public void testInitialState() {
        assertEquals(START_CASH, engine.getCash(), 0.001, "Initial cash should be 1000");
        assertEquals(0, engine.getCurMarketId(), "Should start with market 0");
        assertEquals(0, engine.getCurMarketShares("YES"), "Initial YES shares should be 0");
        assertEquals(0, engine.getCurMarketShares("NO"), "Initial NO shares should be 0");
    }

    @Test
    public void testPlaceBuyOrderYesValid() {
        double price = engine.getCurMarketPrice("YES");
        int qty = 10;
        double cost = price * qty;

        assertTrue(
                engine.placeMarketBuyOrder(engine.getCurMarketId(), qty, "YES"),
                "Buy order should succeed"
        );
        assertEquals(START_CASH - cost, engine.getCash(), 0.001, "Cash should decrease by cost");
        assertEquals(qty, engine.getCurMarketShares("YES"), "YES shares should increase");
    }

    @Test
    public void testPlaceBuyOrderNoValid() {
        double price = engine.getCurMarketPrice("NO");
        int qty = 5;
        double cost = price * qty;

        assertTrue(
                engine.placeMarketBuyOrder(engine.getCurMarketId(), qty, "NO"),
                "Buy order should succeed"
        );
        assertEquals(START_CASH - cost, engine.getCash(), 0.001, "Cash should decrease by cost");
        assertEquals(qty, engine.getCurMarketShares("NO"), "NO shares should increase");
    }

    @Test
    public void testPlaceBuyOrderInsufficientCash() {
        double price = engine.getCurMarketPrice("YES");
        // Try to buy way more than affordable
        int qty = (int) (START_CASH / price) + 100;

        assertFalse(
                engine.placeMarketBuyOrder(
                        engine.getCurMarketId(),
                        qty,
                        "YES"),
                "Buy order should fail"
        );
        assertEquals(START_CASH, engine.getCash(), 0.001, "Cash should not change");
        assertEquals(0, engine.getCurMarketShares("YES"), "Shares should not change");
    }

    @Test
    public void testPlaceBuyOrderInvalidType() {
        assertFalse(
                engine.placeMarketBuyOrder(engine.getCurMarketId(), 10, "INVALID"),
                "Invalid type should fail"
        );
        assertEquals(START_CASH, engine.getCash(), 0.001, "Cash should not change");
    }

    @Test
    public void testSellOrderYesValid() {
        int buyQty = 20;
        engine.placeMarketBuyOrder(engine.getCurMarketId(), buyQty, "YES");
        double cashAfterBuy = engine.getCash();
        double price = engine.getCurMarketPrice("YES");

        int sellQty = 10;
        assertTrue(
                engine.placeMarketSellOrder(engine.getCurMarketId(), sellQty, "YES"),
                "Sell order should succeed"
        );

        double expectedCash = cashAfterBuy + (sellQty * price);
        assertEquals(expectedCash, engine.getCash(), 0.001, "Cash should increase by sale value");
        assertEquals(buyQty - sellQty, engine.getCurMarketShares("YES"), "Shares should decrease");
    }

    @Test
    public void testSellOrderNoValid() {
        int buyQty = 10;
        engine.placeMarketBuyOrder(engine.getCurMarketId(), buyQty, "NO");
        double cashAfterBuy = engine.getCash();
        double price = engine.getCurMarketPrice("NO");

        int sellQty = 5;
        assertTrue(
                engine.placeMarketSellOrder(engine.getCurMarketId(), sellQty, "NO"),
                "Sell order should succeed"
        );

        double expectedCash = cashAfterBuy + (sellQty * price);
        assertEquals(expectedCash, engine.getCash(), 0.001, "Cash should increase by sale value");
        assertEquals(buyQty - sellQty, engine.getCurMarketShares("NO"), "Shares should decrease");
    }

    @Test
    public void testSellOrderInsufficientShares() {
        // Buy 10
        engine.placeMarketBuyOrder(engine.getCurMarketId(), 10, "YES");
        double price = engine.getCurMarketPrice("YES");
        double cashAfterBuy = engine.getCash();

        // Try to sell 20. Expect it to sell the 10 we have and return false.
        assertFalse(
                engine.placeMarketSellOrder(engine.getCurMarketId(), 20, "YES"),
                "Should return false for partial fill"
        );

        double expectedCash = cashAfterBuy + (10 * price);
        assertEquals(
                expectedCash, engine.getCash(), 0.001, "Should have sold all available shares"
        );
        assertEquals(0, engine.getCurMarketShares("YES"), "Should have 0 shares left");
    }

    @Test
    public void testSellOrderNoPosition() {
        assertFalse(
                engine.placeMarketSellOrder(engine.getCurMarketId(), 10, "YES"),
                "Sell with no position should fail"
        );
        assertEquals(START_CASH, engine.getCash(), 0.001, "Cash should remain unchanged");
        assertEquals(0, engine.getCurMarketShares("YES"), "Shares should remain 0");
    }

    @Test
    public void testMarketSwitchingResetsState() {
        engine.placeMarketBuyOrder(engine.getCurMarketId(), 10, "YES");
        assertNotEquals(START_CASH, engine.getCash(), "Cash should change after buy");

        engine.setActiveMarket(1);

        assertEquals(START_CASH, engine.getCash(), 0.001, "Cash should reset after market switch");
        assertEquals(1, engine.getCurMarketId(), "Market ID should update");
        assertEquals(0, engine.getCurMarketShares("YES"), "Shares should be cleared");
    }

    @Test
    public void testTotalValueAndUnrealizedValue() {
        double price = engine.getCurMarketPrice("YES");
        engine.placeMarketBuyOrder(engine.getCurMarketId(), 10, "YES");

        // TV = Cash + Unrealized Assets
        // Cash = 1000 - 10 * price
        // Unrealized = 10 * price
        // Total = 1000
        assertEquals(
                START_CASH, engine.getTotalValue(), 0.001,
                "Total value should be conserved immediately after buy"
        );
        assertEquals(
                10 * price, engine.getUnrealizedAssetsValue(), 0.001, "Unrealized value check"
        );
    }

    @Test
    public void testMarketStep() {
        assertDoesNotThrow(() -> engine.curMarketStep());
    }
}
