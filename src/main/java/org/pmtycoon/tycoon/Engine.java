package org.pmtycoon.tycoon;

import java.io.*;
import java.util.HashMap;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;

public class Engine {
    private double cash;

    // ==== consts
    private static final double CASH_START_VALUE = 1_000.0;
    private static final double MAX_PRICE = 100.0;

    // ===== Markets
//    private static final String MARKET_DATA_FOLDER = "./files/market_data";
    private HashMap<Integer, Market> markets;
    private static final int INITIAL_MARKET_ID = 0;
    private int curMarketId;

    // ===== Porfolio
    // Positions: <marketId, position>
    private HashMap<Integer, Position> yesPositions;
    private HashMap<Integer, Position> noPositions;

    // ===== Output
    private static final String SAVE_STATE_FOLDER = "./files/saved_state";

    // ===== Market data (we don't load from file b/c won't compile on gradescope,
    // but in practice prob would)
    private static final String ELECTION_FILENAME = "election";
    private static final String ELECTION_DATA = """
        --- HEADER SECTION ---

        MARKET_NAME|2028 Primary Election
        QUESTION|Will Candidate Smith win the nomination?
        START_PRICE|50.0
        START_VOLATILITY|1.0

        --- EVENT BODY (Time | Type | Mag | Dur | Headline) ---

        Time | Type | Mag   | Dur | Headline

        15     | INSTANT_SHOCK   | -15.0 | 0   | Audio recording of private dinner leaks
        45     | LINEAR_TREND    | 10.0  | 30  | Strong debate performance rallies base
        90     | VOLATILITY_SHIFT| 5.0  | 0   | Polls tighten significantly in swing states
        110    | TEMPORARY_SPIKE | 20.0  | 10  | Major endorsement rumor (later debunked)
        140    | LINEAR_TREND    | 5.0  | 20  | Early voting numbers look positive
        170    | RESOLUTION      | 100.0  | 0   | Market Resolves YES: Nomination secured
        """;
    private static final String ORION_FILENAME = "orion";
    private static final String ORION_DATA = """
        --- HEADER SECTION ---

        MARKET_NAME|Project Orion Release
        QUESTION|Will the 'Orion' AR Glasses ship before Dec 2025?
        START_PRICE|35.0
        START_VOLATILITY|2.00

        --- EVENT BODY (Time | Type | Mag | Dur | Headline) ---

        Time | Type | Mag   | Dur | Headline

        10     | TEMPORARY_SPIKE | 15.0  | 15  | Leaked photo of prototype on Twitter
        30 | LINEAR_TREND  | 20.0 | 40 | Reliable supply chain reports indicate mass production
        80     | VOLATILITY_SHIFT| 8.00  | 0   | CEO posts cryptic tweet, market confused
        120    | INSTANT_SHOCK   | -40.0 | 0   | Major component shortage announced, delay confirmed
        150    | LINEAR_TREND    | -10.0 | 20  | Pre-orders are being cancelled
        180    | RESOLUTION      | 0.00  | 0   | Market Resolves NO: Official delay announcement
        """;

    public Engine() {
        this.cash = CASH_START_VALUE;

        this.markets = new HashMap<>();
        loadMarkets();

        this.curMarketId = !this.markets.isEmpty() ? INITIAL_MARKET_ID : -1;

        this.yesPositions = new HashMap<>();
        this.noPositions = new HashMap<>();

    }

    public int getCurMarketId() {
        return this.curMarketId;
    }

    private static String parseFilename(String fullPath) {
        if (fullPath == null || fullPath.isEmpty()) {
            return fullPath;
        }

        int slashIndex = fullPath.lastIndexOf('/');
        String filename = slashIndex >= 0 ? fullPath.substring(slashIndex + 1) : fullPath;

        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex <= 0) {
            return filename;
        }

        return filename.substring(0, dotIndex);
    }

    public void loadMarkets() {
        markets.put(0, new Market(0, ORION_FILENAME, ORION_DATA));
        markets.put(1, new Market(1, ELECTION_FILENAME, ELECTION_DATA));
        // File folder = new File(MARKET_DATA_FOLDER);
        // if (folder.exists() && folder.isDirectory()) {
        // File[] files = folder.listFiles();

        // if (files != null) {
        // for (int id = 0; id < files.length; id++) {
        // if (files[id].isFile()) {
        // String path = files[id].getPath();
        // Market nm = new Market(id, parseFilename(path), path);
        // markets.put(id, nm);
        // }
        // }
        // }
        // }
    }

    public void setActiveMarket(int marketId) {
        markets.get(curMarketId).reset(); // reset old market
        curMarketId = marketId;
        markets.get(curMarketId).reset(); // ensure new market is reset
        yesPositions.clear();
        noPositions.clear();
        cash = CASH_START_VALUE;
    }

    public void saveSnapshot() {
        /**
         * Note: only store the current active market because switching markets resets
         * state
         * File format:
         * TIMESTEP|<curTimestep>
         * ENGINE|<cash>|<curMarketId>
         * MARKET|<id>|<name>|<filename>|<isResolved>
         * POSITION|YES|<numShares>|<avgPrice>
         * POSITION|NO|<numShares>|<avgPrice>
         */
        if (curMarketId < 0 || !markets.containsKey(curMarketId)) {
            System.err.println("Error: No active market; snapshot not saved.");
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd+HH-mm-ss");
        String timestamp = now.format(formatter);

        // ensure dir exists
        File folder = new File(SAVE_STATE_FOLDER);
        if (!folder.exists()) {
            boolean created = folder.mkdirs();
            if (!created) {
                System.err.println("Could not create save folder: " + SAVE_STATE_FOLDER);
                return;
            }
        }

        String filename = SAVE_STATE_FOLDER + "/snapshot@" + timestamp + ".txt";

        // data to be saved
        Market activeMarket = markets.get(curMarketId);
        Position yesPos = yesPositions.get(curMarketId);
        Position noPos = noPositions.get(curMarketId);

        int yesShares = 0;
        double yesAvgPrice = 0.0;
        if (yesPos != null) {
            yesShares = yesPos.getNumShares();
            yesAvgPrice = yesPos.getAvgPrice();
        }

        int noShares = 0;
        double noAvgPrice = 0.0;
        if (noPos != null) {
            noShares = noPos.getNumShares();
            noAvgPrice = noPos.getAvgPrice();
        }

        try {
            FileWriter fwriter = new FileWriter(filename);
            BufferedWriter writer = new BufferedWriter(fwriter);

            writer.write("TIMESTEP|" + markets.get(curMarketId).getCurTimestep());
            writer.newLine();

            writer.write("ENGINE|" + cash + "|" + curMarketId);
            writer.newLine();

            // metadata
            writer.write(
                    "MARKET|"
                            + activeMarket.getId()
                            + "|" + activeMarket.getName()
                            + "|" + activeMarket.getFilename()
                            + "|" + activeMarket.getIsResolved()
            );
            writer.newLine();

            // yes
            writer.write("POSITION|YES|" + yesShares + "|" + yesAvgPrice);
            writer.newLine();
            // no
            writer.write("POSITION|NO|" + noShares + "|" + noAvgPrice);
            writer.newLine();

            writer.close();
        } catch (IOException e) {
            System.err.println("Failed to write snapshot: " + e.getMessage());
        }
    }

    public List<String> getAvailableSnapshots() {
        List<String> snapshots = new ArrayList<>();
        File folder = new File(SAVE_STATE_FOLDER);
        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles();

            if (files != null) {
                for (File f : files) {
                    if (f.isFile()) {
                        snapshots.add(f.getName());
                    }
                }
            }
        }
        return snapshots;
    }

    public boolean loadSnapshot(String filePath) {
        String fullPath = SAVE_STATE_FOLDER + "/" + filePath;
        File file = new File(fullPath);
        if (!file.exists() || !file.isFile()) {
            System.err.println("Snapshot file not found: " + fullPath);
            return false;
        }

        String timestepLine;
        String engineLine;
        String marketLine;
        String yesPosLine;
        String noPosLine;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            timestepLine = reader.readLine();
            if (timestepLine == null || !timestepLine.startsWith("TIMESTEP|")) {
                System.err.println("Invalid timestamp line in: " + filePath);
                return false;
            }
            int curTimestep = Integer.valueOf(timestepLine.split("\\|")[1]); // not good checking

            engineLine = reader.readLine();
            if (engineLine == null || !engineLine.startsWith("ENGINE|")) {
                System.err.println("Invalid engine line in: " + filePath);
                return false;
            }
            String[] engineParts = engineLine.split("\\|");
            if (engineParts.length != 3) {
                System.err.println("ENGINE line has wrong number of fields");
                return false;
            }
            double snapCash = Double.parseDouble(engineParts[1]);
            int snapCurMarketId = Integer.parseInt(engineParts[2]);

            // metadata
            marketLine = reader.readLine();
            if (marketLine == null || !marketLine.startsWith("MARKET|")) {
                System.err.println("Invalid MARKET line in snapshot");
                return false;
            }
            String[] marketParts = marketLine.split("\\|");
            if (marketParts.length != 5) {
                System.err.println("MARKET line has wrong number of fields");
                return false;
            }
            int snapMarketId = Integer.parseInt(marketParts[1]);
            String snapMarketName = marketParts[2];
            String snapMarketFilename = marketParts[3];
            boolean snapIsResolved = Boolean.parseBoolean(marketParts[4]);

            // YES position
            yesPosLine = reader.readLine();
            if (yesPosLine == null || !yesPosLine.startsWith("POSITION|YES|")) {
                System.err.println("Invalid YES POSITION line in snapshot");
                return false;
            }
            String[] yesParts = yesPosLine.split("\\|");
            if (yesParts.length != 4) {
                System.err.println("YES POSITION line has wrong number of fields");
                return false;
            }
            int yesShares = Integer.parseInt(yesParts[2]);
            double yesAvgPrice = Double.parseDouble(yesParts[3]);

            // NOOO
            noPosLine = reader.readLine();
            if (noPosLine == null || !noPosLine.startsWith("POSITION|NO|")) {
                System.err.println("Invalid NO POSITION line in snapshot");
                return false;
            }
            String[] noParts = noPosLine.split("\\|");
            if (noParts.length != 4) {
                System.err.println("NO POSITION line has wrong number of fields");
                return false;
            }
            int noShares = Integer.parseInt(noParts[2]);
            double noAvgPrice = Double.parseDouble(noParts[3]);

            // Sanity check b/c market id in ENGINE and MARKET lines should match
            if (snapCurMarketId != snapMarketId) {
                System.err.println("Snapshot inconsistent: curMarketId != market.id");
                return false;
            }

            if (!markets.containsKey(snapCurMarketId)) { // market need exist
                System.err.println(
                        "Engine does not have market with id " + snapCurMarketId
                                + " (filename: " + snapMarketFilename + ", name: " + snapMarketName
                                + ")"
                );
                return false;
            }

            setActiveMarket(snapCurMarketId);

            Market m = markets.get(snapCurMarketId);
            // probably unnecessary but just to be safe?
            m.setCurTimestep(curTimestep);
            m.setName(snapMarketName);
            m.setFilename(snapMarketFilename);
            m.setIsResolved(snapIsResolved);

            // Restore cash
            this.cash = snapCash;

            // positions are approximated as one BuyOrder of size yesShares at yesAvgPrice
            if (yesShares > 0) {
                Position yesPos = new Position(snapCurMarketId, "YES");
                yesPositions.put(snapCurMarketId, yesPos);
                BuyOrder boYes = new BuyOrder(yesShares, yesAvgPrice);
                yesPos.addBuyOrder(boYes);
            }
            if (noShares > 0) {
                Position noPos = new Position(snapCurMarketId, "NO");
                noPositions.put(snapCurMarketId, noPos);
                BuyOrder boNo = new BuyOrder(noShares, noAvgPrice);
                noPos.addBuyOrder(boNo);
            }

            return true;
        } catch (IOException | NumberFormatException e) {
            System.err.println("Failed to load snapshot from " + fullPath + ": " + e.getMessage());
            return false;
        }
    }

    public void reset() {
        for (Market market : markets.values()) {
            market.reset();
        }

        curMarketId = INITIAL_MARKET_ID;
        yesPositions.clear();
        noPositions.clear();
        cash = CASH_START_VALUE;
    }

    public boolean placeMarketBuyOrder(int marketId, int quantity, String type) {
        if (!type.equals("NO") && !type.equals("YES")) {
            return false;
        }

        // Conditions: has enough cash
        double mPrice = getMarketPrice(marketId, type);
        if (quantity * mPrice > this.cash) {
            return false;
        }

        if (type.equals("YES")) {
            if (!yesPositions.containsKey(marketId)) {
                yesPositions.put(marketId, new Position(marketId, type));
            }
            Position marketPosition = yesPositions.get(marketId);
            BuyOrder bo = new BuyOrder(quantity, mPrice);
            cash -= bo.fixedValue(); // quantity has not changed so this static rn
            marketPosition.addBuyOrder(bo);
        } else {
            if (!noPositions.containsKey(marketId)) {
                noPositions.put(marketId, new Position(marketId, type));
            }
            Position marketPosition = noPositions.get(marketId);
            BuyOrder bo = new BuyOrder(quantity, mPrice);
            cash -= bo.fixedValue();
            marketPosition.addBuyOrder(bo);
        }

        return true;
    }

    public boolean placeMarketSellOrder(int marketId, int orderQ, String type) {
        // Conditions: has enough quantity
        if (!type.equals("YES") && !type.equals("NO")) {
            return false;
        }

        int haveQ = getMarketShares(marketId, type);
        double mPrice = getMarketPrice(marketId, type);

        boolean fullfilled = true;
        if (orderQ > haveQ) {
            fullfilled = false;
            orderQ = haveQ;
        }

        if (type.equals("YES")) {
            if (yesPositions.containsKey(marketId)) {
                Position marketPosition = yesPositions.get(marketId);
                SellOrder so = new SellOrder(orderQ, mPrice);
                cash += so.fixedValue();
                marketPosition.addSellOrder(so);
            } else {
                fullfilled = false;
            }
        } else {
            if (noPositions.containsKey(marketId)) {
                Position marketPosition = noPositions.get(marketId);
                SellOrder so = new SellOrder(orderQ, mPrice);
                cash += so.fixedValue();
                marketPosition.addSellOrder(so);
            } else {
                fullfilled = false;
            }
        }

        return fullfilled;
    }

    public double getCash() {
        return cash;
    }

    public double getUnrealizedAssetsValue() {
        double total = 0;
        for (Market m : markets.values()) {
            if (yesPositions.containsKey(m.getId())) {
                double mPrice = getMarketPrice(m.getId(), "YES");
                total += yesPositions.get(m.getId()).getUnrealizedValue(mPrice);
            }
            if (noPositions.containsKey(m.getId())) {
                double mPrice = getMarketPrice(m.getId(), "NO");
                total += noPositions.get(m.getId()).getUnrealizedValue(mPrice);
            }
        }
        return total;
    }

    public double getTotalValue() {
        return cash + getUnrealizedAssetsValue();
    }

    // Market action items
    public double getMarketYesPrice(int marketId) {
        return markets.get(marketId).getPrice();
    }

    public double getMarketNoPrice(int marketId) {
        return MAX_PRICE - markets.get(marketId).getPrice();
    }

    public double getMarketPrice(int marketId, String positionType) {
        if (positionType.equals("YES")) {
            return getMarketYesPrice(marketId);
        } else if (positionType.equals("NO")) {
            return getMarketNoPrice(marketId);
        }
        return 0.0;
    }

    public double getCurMarketPrice(String positionType) {
        return getMarketPrice(curMarketId, positionType);
    }

    private static final int NUM_SHARES_FALLBACK = 0;

    public int getMarketYesShares(int marketId) {
        if (yesPositions.containsKey(marketId)) {
            return yesPositions.get(marketId).getNumShares();
        }
        return NUM_SHARES_FALLBACK;
    }

    public int getMarketNoShares(int marketId) {
        if (noPositions.containsKey(marketId)) {
            return noPositions.get(marketId).getNumShares();
        }
        return NUM_SHARES_FALLBACK;
    }

    public int getMarketShares(int marketId, String positionType) {
        if (positionType.equals("YES")) {
            return getMarketYesShares(marketId);
        } else if (positionType.equals("NO")) {
            return getMarketNoShares(marketId);
        }
        return NUM_SHARES_FALLBACK;
    }

    public int getCurMarketShares(String positionType) {
        return getMarketShares(curMarketId, positionType);
    }

    private static final double AVG_PRICE_FALLBACK = 0.0;

    public double getMarketYesAvgPrice(int marketId) {
        if (yesPositions.containsKey(marketId)) {
            return yesPositions.get(marketId).getAvgPrice();
        }
        return AVG_PRICE_FALLBACK;
    }

    public double getMarketNoAvgPrice(int marketId) {
        if (noPositions.containsKey(marketId)) {
            return noPositions.get(marketId).getAvgPrice();
        }
        return AVG_PRICE_FALLBACK;
    }

    public double getCurMarketAvgPrice(String positionType) {
        if (positionType.equals("YES")) {
            return getMarketYesAvgPrice(curMarketId);
        } else if (positionType.equals("NO")) {
            return getMarketNoAvgPrice(curMarketId);
        }
        return AVG_PRICE_FALLBACK;
    }

    private static final double[] UR_FALLBACK = new double[] { 0.0, 0.0 };

    public double[] getMarketYesUnrealizedReturn(int marketId) {
        if (yesPositions.containsKey(marketId)) {
            return yesPositions.get(marketId).getUnrealizedReturn(getMarketPrice(marketId, "YES"));
        }
        return UR_FALLBACK;
    }

    public double[] getMarketNoUnrealizedReturn(int marketId) {
        if (noPositions.containsKey(marketId)) {
            return noPositions.get(marketId).getUnrealizedReturn(getMarketPrice(marketId, "NO"));
        }
        return UR_FALLBACK;
    }

    public double[] getCurMarketUnrealizedReturn(String positionType) {
        if (positionType.equals("YES")) {
            return getMarketYesUnrealizedReturn(curMarketId);
        } else if (positionType.equals("NO")) {
            return getMarketNoUnrealizedReturn(curMarketId);
        }
        return UR_FALLBACK;
    }

    // news stuff
    public String getMarketNews(int marketId) {
        if (!markets.containsKey(marketId)) {
            return null;
        }

        return markets.get(marketId).eventNow();
    }

    public String getCurMarketNews() {
        return getMarketNews(curMarketId);
    }

    // question
    public String getMarketQuestion(int marketId) {
        if (!markets.containsKey(marketId)) {
            return null;
        }

        return markets.get(marketId).getQuestion();
    }

    public String getCurMarketQuestion() {
        return getMarketQuestion(curMarketId);
    }

    // name
    public String getMarketName(int marketId) {
        if (!markets.containsKey(marketId)) {
            return null;
        }
        return markets.get(marketId).getName();
    }

    public String getCurMarketName() {
        return getMarketName(curMarketId);
    }

    public Set<Integer> availableMarkets() {
        return markets.keySet();
    }

    public List<String> getMarketNames() {
        List<String> names = new ArrayList<>();
        for (Market m : markets.values()) {
            names.add(m.getName());
        }
        return names;
    }

    // Action
    public void marketStep(int marketId) {
        markets.get(marketId).step();
    }

    public void curMarketStep() {
        marketStep(curMarketId);
    }

    public boolean marketIsResolved(int marketId) {
        return markets.get(marketId).getIsResolved();
    }

    public boolean curMarketIsResolved() {
        return marketIsResolved(curMarketId);
    }
}
