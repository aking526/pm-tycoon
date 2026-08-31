# Prediction Market Tycoon

[![Java CI](https://github.com/aking526/pm-tycoon/actions/workflows/ci.yml/badge.svg)](https://github.com/aking526/pm-tycoon/actions/workflows/ci.yml)

> A Java/Swing desktop trading simulation where news events move prediction-market prices.

Prediction Market Tycoon lets you trade YES and NO contracts across simulated markets. React to breaking news, manage your portfolio, and try to maximize your final value before the market resolves.

<p align="center">
  <img src="docs/screenshots/main-screen.png" alt="Main market screen" width="49%" />
  <img src="docs/screenshots/news-event.png" alt="News event and price movement" width="49%" />
</p>

## Features

- Trade YES and NO contracts in prediction markets
- React to news events and changing market prices
- Track cash, holdings, average prices, and portfolio value
- Pause, reset, save, and load game states
- Follow market prices with a custom real-time graph

## Running locally

Requires Java 17 and Maven.

```bash
mvn test
mvn exec:java
```

## How to play

1. Select a market.
2. Click **Start**.
3. Buy YES or NO contracts based on your expectations.
4. Monitor the news feed and price graph.
5. Sell contracts or hold until the market resolves.
6. Try to finish with the highest portfolio value.

## Project structure

- `src/main/java/org/pmtycoon/Game.java` — application entry point
- `src/main/java/org/pmtycoon/tycoon/Engine.java` — game state, trading, portfolio calculations, and save/load logic
- `src/main/java/org/pmtycoon/tycoon/Market.java` — market prices, event scheduling, and resolution
- `src/main/java/org/pmtycoon/tycoon/NewsEvent.java` and `EventType.java` — news-event model
- `src/main/java/org/pmtycoon/tycoon/Order.java`, `BuyOrder.java`, `SellOrder.java`, and `Position.java` — trading and portfolio accounting
- `src/main/java/org/pmtycoon/tycoon/UI.java`, `PriceGraph.java`, and `RunPMTycoon.java` — Swing interface and visualization
- `files/market_data/` — sample market scenario files
- `src/test/` — JUnit tests

## Implementation note

The two included markets are currently initialized from embedded scenario data in `Engine.java`. The files in `files/market_data/` document the scenario format and are retained for future external loading.

## Course project

This project was completed as a final project for UPenn CIS 1200.
