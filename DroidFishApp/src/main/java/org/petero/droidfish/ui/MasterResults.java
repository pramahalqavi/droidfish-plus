package org.petero.droidfish.ui;

import java.util.Locale;

/** Historical results are always from White's perspective regardless of board orientation. */
public final class MasterResults {
    public final long white, draws, black, total;

    public MasterResults(long white, long draws, long black) {
        if (white < 0 || draws < 0 || black < 0)
            throw new IllegalArgumentException("Invalid game counts");
        this.white = white;
        this.draws = draws;
        this.black = black;
        total = white + draws + black;
    }

    public String percent(long count) {
        if (total == 0) return "\u2014";
        double value = 100.0 * count / total;
        if (count > 0 && value < 0.1) return "<0.1%";
        if (count < total && value > 99.9) return ">99.9%";
        return String.format(Locale.getDefault(), value == Math.rint(value) ? "%.0f%%" : "%.1f%%", value);
    }
}
