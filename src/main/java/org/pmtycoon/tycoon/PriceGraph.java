package org.pmtycoon.tycoon;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class PriceGraph extends JPanel {

    // vars
    private final List<Double> prices = new ArrayList<>();

    // var related stuff
    private static final int MAX_POINTS_VISIBLE = 300;
    private boolean clipOldPrices = false;

    // config stuff
    private static final double DEFAULT_START_PRICE = 50.0;
    private static final double BINARY_MIN_PRICE = 0.0;
    private static final double BINARY_MAX_PRICE = 100.0;

    // graphics config stuff
    private static final Color GRID_LINE_COLOR = new Color(220, 220, 220);
    private static final Color PRICE_LINE_COLOR = new Color(30, 144, 255);

    public PriceGraph() {
        setBackground(Color.WHITE);
    }

    public void reset() {
        prices.clear();
        repaint();
    }

    public void addPrice(double price) {
        synchronized (prices) {
            prices.add(price);
            if (clipOldPrices && prices.size() > MAX_POINTS_VISIBLE) { // in case of performance
                                                                       // issues, could be removed?
                prices.remove(0);
            }
        }
        // repaint the graph everytime a new price is added
        repaint();
    }

    public double getLastPrice() {
        synchronized (prices) {
            if (prices.isEmpty()) {
                return DEFAULT_START_PRICE;
            }
            return prices.get(prices.size() - 1);
        }
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        // g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
        // RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        int leftPad = 50;
        int rightPad = 20;
        int topPad = 20;
        int bottomPad = 40;

        // Draw axes
        int xAxisY = h - bottomPad;
        int yAxisX = leftPad;

        g2.setColor(Color.DARK_GRAY);
        // Draw the y-axis
        g2.drawLine(yAxisX, topPad, yAxisX, xAxisY);
        // Draw the x-axis
        g2.drawLine(yAxisX, xAxisY, w - rightPad, xAxisY);

        List<Double> data = new ArrayList<>();
        synchronized (prices) {
            data.addAll(prices);
        }

        if (data.size() < 2) {
            // we dont care about this
            g2.dispose();
            return;
        }

        double xScale = (double) (w - leftPad - rightPad) / (Math.max(data.size() - 1, 1));
        double yScale = (double) (h - topPad - bottomPad) / (BINARY_MAX_PRICE - BINARY_MIN_PRICE);

        // horizontal grid lines
        g2.setFont(g2.getFont().deriveFont(10f));
        g2.setColor(GRID_LINE_COLOR);
        int gridLines = 5;
        for (int i = 0; i < gridLines; i++) {
            int y = topPad + (int) ((double) i / gridLines * (h - topPad - bottomPad));
            g2.drawLine(yAxisX, y, w - rightPad, y);
        }

        // Draw price line
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(PRICE_LINE_COLOR);

        int lastX = -1;
        int lastY = -1;
        for (int i = 0; i < data.size() - 1; i++) {
            double p1 = data.get(i);
            double p2 = data.get(i + 1);

            int x1 = yAxisX + (int) (i * xScale);
            int x2 = yAxisX + (int) ((i + 1) * xScale);

            int y1 = xAxisY - (int) ((p1 - BINARY_MIN_PRICE) * yScale);
            int y2 = xAxisY - (int) ((p2 - BINARY_MIN_PRICE) * yScale);

            g2.drawLine(x1, y1, x2, y2);

            if (i == data.size() - 2) {
                lastX = x2;
                lastY = y2;
            }
        }

        // last price label
        double lastPrice = data.get(data.size() - 1);

        int yPriceLabelBuf = lastY < 80 ? 10 : -10;
        int xPriceLabelBuf = -10;

        String label = String.format("%.2f", lastPrice);
        g2.setColor(PRICE_LINE_COLOR);
        g2.setFont(g2.getFont().deriveFont(10f));
        g2.drawString(label, lastX + xPriceLabelBuf, lastY + yPriceLabelBuf);

        String label2 = String.format("Last: %.2f", lastPrice);
        g2.setColor(Color.BLACK);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, 12f));
        g2.drawString(label2, leftPad + 5, topPad + 15);

        g2.dispose();
    }
}