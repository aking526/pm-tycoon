package org.pmtycoon.tycoon;

//import java.io.BufferedReader;
//import java.io.FileReader;
//import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * int id: num used to store Market in map structures
 * bool isResolved: whether market is resolved yet
 * str name: name of the market
 * String dataFilePath: file path to read market data from
 * int curTimestep: tracking the current timestep the system is on
 * double basePrice: starting market price
 * double baseVolatility: starting market volatility (random)
 * long gameSeed: used for deterministic noise for every price calculation
 * List<NewsEvent> events: list of NewsEvents that have an effect on the market
 */
public class Market {
    private int id;
    private boolean isResolved;
    private String filename;
    // private final String dataFilePath;
    private final String dataText;

    private int curTimestep;

    // new shit
    private double basePrice;
    private double baseVolatility;
    private long gameSeed;
    private List<NewsEvent> events;
    private List<Integer> eventSchedule;

    // metadata
    private String name;
    private String question;

    public Market(int id, String filename, String dataText) {
        this.id = id;
        this.isResolved = false;
        this.filename = filename;
        // this.dataFilePath = dataFilePath;

        // numbers config
        this.gameSeed = System.currentTimeMillis(); // ensure uniqueness

        // load event
        this.dataText = dataText;
        this.events = loadEventsFromText(this.dataText);
        this.eventSchedule = scheduleEvents();
    }

    public int getId() {
        return id;
    }

    public boolean getIsResolved() {
        return isResolved;
    }

    public String getFilename() {
        return filename;
    }

    public int getCurTimestep() {
        return curTimestep;
    }

    public String getName() {
        return name;
    }
    public String getQuestion() {
        return question;
    }

    public void setCurTimestep(int curTimestep) {
        this.curTimestep = curTimestep;
    }
    public void setName(String name) {
        this.name = name;
    }
    public void setFilename(String filename) {
        this.filename = filename;
    }
    public void setIsResolved(boolean isResolved) {
        this.isResolved = isResolved;
    }

    private List<NewsEvent> loadEventsFromText(String dataText) {
        List<NewsEvent> parsedEvents = new ArrayList<>();

        // try (BufferedReader br = new BufferedReader(new FileReader(fileName))) {
        String[] dataTextLines = dataText.split("\n");
        String line;
        int lineNumber = 0;

        while (lineNumber < dataTextLines.length) {
            line = dataTextLines[lineNumber].trim();
            lineNumber++;

            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            if (Character.isLetter(line.charAt(0))) {
                parseMetadata(line);
            } else if (Character.isDigit(line.charAt(0))) {
                parseEvent(line, parsedEvents, lineNumber);
            }
        }
        //
        // } catch (IOException e) {
        // System.err.println("Could not read file: " + e.getMessage());
        // }

        return parsedEvents;
    }

    private void parseMetadata(String line) {
        String[] parts = line.split("\\|", 2);
        if (parts.length < 2) {
            return;
        }

        String key = parts[0].trim().toUpperCase();
        String val = parts[1].trim();

        switch (key) {
            case "MARKET_NAME":
                name = val;
                break;
            case "QUESTION":
                question = val;
                break;
            case "START_PRICE":
                try {
                    basePrice = Double.parseDouble(val);
                } catch (Exception ignored) {
                }
                break;
            case "START_VOLATILITY":
                try {
                    baseVolatility = Double.parseDouble(val);
                } catch (Exception ignored) {
                }
                break;
            default:
                break;
        }
    }

    private void parseEvent(String line, List<NewsEvent> parsedEvents, int lineNumber) {
        String[] parts = line.split("\\|", 5); // should not contain more than 5

        if (parts.length < 5) {
            System.err.println("Invalid line " + lineNumber + ": " + line);
            return;
        }

        try {
            int time = Integer.parseInt(parts[0].trim());
            EventType type = EventType.valueOf(parts[1].trim().toUpperCase());
            double magnitude = Double.parseDouble(parts[2].trim());
            int duration = Integer.parseInt(parts[3].trim());
            String headline = parts[4].trim();

            parsedEvents.add(new NewsEvent(time, type, magnitude, duration, headline));
        } catch (NumberFormatException e) {
            System.err
                    .println("Error parsing numbers on line " + lineNumber + ": " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.err.println("Unknown EventType on line " + lineNumber + ": " + parts[1]);
        }
    }

    public List<Integer> scheduleEvents() {
        List<Integer> schedule = new ArrayList<>();
        int t = 0;
        int eIdx = 0;
        while (eIdx < events.size()) {
            if (t == events.get(eIdx).getEventTime()) {
                schedule.add(eIdx);
                eIdx++;
            } else {
                schedule.add(-1);
            }
            t++;
        }

        return schedule;
    }

    public String eventNow() {
        if (curTimestep >= eventSchedule.size()) {
            return null;
        }
        int idx = eventSchedule.get(curTimestep);
        if (idx == -1) {
            return null;
        }
        return events.get(idx).getHeadline();
    }

    // CORE FUNCTION
    // Calculates the price at a specific timestep based on
    // 1. Base price
    // 2. cumulative effect of all past news events
    // 3. noise (deterministic)
    public double getPriceAtTime(int currentTime) {
        double currentPrice = basePrice;
        double currentVolatility = baseVolatility;

        // assume last event is always a resolution
        if (events.get(events.size() - 1).getTime() <= currentTime) {
            this.isResolved = true;
            return events.get(events.size() - 1).getMagnitude();
            // magnitude is price for RESOLUTION
        }

        for (NewsEvent e : events) {
            if (currentTime < e.getTime()) {
                // don't act on events that haven't happened yet
                continue;
            }

            int timeSinceEvent = currentTime - e.getTime();

            switch (e.getType()) {
                case INSTANT_SHOCK:
                    currentPrice += e.getMagnitude();
                    break;

                case LINEAR_TREND:
                    double progress = Math.min(timeSinceEvent, e.getDuration());
                    double ratePerTick = e.getMagnitude() / e.getDuration();
                    currentPrice += progress * ratePerTick;
                    break;

                case VOLATILITY_SHIFT:
                    currentVolatility += e.getMagnitude(); // note that for this type event, the var
                                                      // magnitude is considered to be a multiplier
                    break;

                case TEMPORARY_SPIKE:
                    if (timeSinceEvent < e.getDuration()) {
                        // linear decay
                        double decay = 1.0 - ((double) timeSinceEvent / e.getDuration());
                        currentPrice += decay * e.getMagnitude();
                    }
                    break;

                case RESOLUTION:
                    currentPrice = e.getMagnitude();
                    isResolved = true;
                    break;

                default:
                    break;
            }

        }

        Random random = new Random(gameSeed + currentTime);
        double noise = (random.nextDouble() * 2 - 1) * currentVolatility;
        double finalPrice = currentPrice + noise;

        // clamp price
        return Math.min(Math.max(0.01, finalPrice), 99.99);
    }

    public void reset() {
        isResolved = false;
        curTimestep = 0;
    }

    public double getPrice() {
        // if (this.isResolved) {
        // throw new IllegalStateException("Market has already been resolved");
        // }

        return getPriceAtTime(curTimestep);
    }

    public void step() {
        if (isResolved) {
            return;
        }
        curTimestep++;
    }

    // private void readCSV() {
    // String line;
    // String cvsSplitBy = ",";
    //
    // List<List<String>> records = new ArrayList<>();
    //
    // try (BufferedReader br = new BufferedReader(new FileReader(dataFilePath))) {
    // while ((line = br.readLine()) != null) {
    // String[] values = line.split(cvsSplitBy);
    // List<String> row = new ArrayList<>();
    // for (String value : values) {
    // row.add(value.trim()); // Trim whitespace
    // }
    // records.add(row);
    // }
    // } catch (IOException e) {
    // e.printStackTrace();
    // }
    //
    // // convert to num
    // for (int i = 1; i < records.size(); i++) {
    // prices.add(Double.parseDouble(records.get(i).get(1)));
    // }
    // }
}
