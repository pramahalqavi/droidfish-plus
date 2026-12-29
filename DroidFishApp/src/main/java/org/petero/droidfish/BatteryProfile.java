package org.petero.droidfish;

/** Limits for analysis only. Never apply these to a timed game. */
public enum BatteryProfile {
    SAVER("saver", 500, 30000, 1, 1, 16, 3000, 30000),
    BALANCED("balanced", 250, 15000, 2, 2, 20, 5000, 60000),
    PERFORMANCE("performance", 125, 4000, 3, 0, 0, 0, 0);

    public static final String KEY = "batteryProfile";
    public final String key;
    public final int trackingMs, refreshMs, arSeconds, threads, depth, analysisMs, idleMs;

    BatteryProfile(String key, int trackingMs, int refreshMs, int arSeconds,
                   int threads, int depth, int analysisMs, int idleMs) {
        this.key = key;
        this.trackingMs = trackingMs;
        this.refreshMs = refreshMs;
        this.arSeconds = arSeconds;
        this.threads = threads;
        this.depth = depth;
        this.analysisMs = analysisMs;
        this.idleMs = idleMs;
    }

    public static BatteryProfile from(String key) {
        for (BatteryProfile profile : values())
            if (profile.key.equals(key)) return profile;
        return BALANCED;
    }

    public String analysisCommand() {
        return depth == 0 ? "go infinite" : "go depth " + depth + " movetime " + analysisMs;
    }
}
