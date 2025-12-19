package org.pmtycoon.tycoon;

import java.util.Random;

public class NewsEvent {
    private final int eventTime; // when the event is triggered
    private final EventType type; // logic/change to apply
    private final double magnitude; // strength (price change or vol multi)
    private final int duration; // how long event lasts
    private final String headline; // text displayed

    private final Random rng = new Random();
    private final SpeedProfile delayProfile;
    private final int time; // random delay --> when event actually effects price

    public NewsEvent(
            int eventTime, EventType type, double magnitude, int duration, String headline
    ) {
        this.eventTime = eventTime;
        this.type = type;
        this.magnitude = magnitude;
        this.duration = duration;
        this.headline = headline;

        this.delayProfile = randomDelayProfile();
        this.time = this.eventTime
                + geometricSample(this.delayProfile.p, this.delayProfile.maxDelay);
    }

    public int getEventTime() {
        return eventTime;
    }
    public EventType getType() {
        return type;
    }
    public double getMagnitude() {
        return magnitude;
    }
    public int getDuration() {
        return duration;
    }
    public String getHeadline() {
        return headline;
    }
    public int getTime() {
        return time;
    }

    @Override
    public String toString() {
        return String.format("[%d] %s: %s (Mag: %.1f)", time, type, headline, magnitude);
    }

    // Private functions
    private enum SpeedProfile {
        FAST(0.6, 5),
        MEDIUM(0.25, 15),
        SLOW(0.1, 25);

        private final double p;
        private final int maxDelay;

        SpeedProfile(double p, int maxDelay) {
            this.p = p;
            this.maxDelay = maxDelay;
        }
    }

    private SpeedProfile randomDelayProfile() {
        SpeedProfile[] profiles = SpeedProfile.values();
        int index = rng.nextInt(profiles.length);
        return profiles[index];
    }

    private int geometricSample(double p, int limit) {
        int k = 0;
        while (k < limit) {
            double u = rng.nextDouble();
            if (u < p) {
                return k;
            }
            k++;
        }
        return limit;
    }
}
