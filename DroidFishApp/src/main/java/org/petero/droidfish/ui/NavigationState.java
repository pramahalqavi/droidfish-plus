package org.petero.droidfish.ui;

import org.petero.droidfish.GameMode;
import static org.petero.droidfish.ui.MainDestination.*;

public final class NavigationState {
    private MainDestination page;

    public static MainDestination board(int mode) {
        return mode == GameMode.ANALYSIS || mode == GameMode.EDIT_GAME ? ANALYSIS : PLAY;
    }

    public MainDestination visible(int mode) {
        return page == null ? board(mode) : page;
    }

    public boolean onBoard() { return page == null; }

    public void open(MainDestination tab, int mode) {
        if (tab == ANALYSIS && board(mode) == PLAY) return; // Requires confirmed mode change.
        page = tab == board(mode) ? null : tab;
    }

    public void back() { page = null; }

    public String save() { return page == null ? null : page.name(); }

    public void restore(String saved) {
        page = saved == null ? null : MainDestination.valueOf(saved);
    }
}
