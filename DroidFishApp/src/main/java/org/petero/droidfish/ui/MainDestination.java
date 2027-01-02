package org.petero.droidfish.ui;

import org.petero.droidfish.R;

public enum MainDestination {
    ANALYSIS(R.id.tab_analysis), PLAY(R.id.tab_play), SCAN(R.id.tab_scan),
    FILE(R.id.tab_file), SETTINGS(R.id.tab_settings);

    public final int id;

    MainDestination(int id) { this.id = id; }

    public static MainDestination fromId(int id) {
        for (MainDestination tab : values())
            if (tab.id == id) return tab;
        throw new IllegalArgumentException("Unknown destination " + id);
    }
}
