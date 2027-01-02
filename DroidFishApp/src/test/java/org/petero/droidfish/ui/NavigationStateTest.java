package org.petero.droidfish.ui;

import org.junit.Test;
import org.petero.droidfish.GameMode;
import java.io.File;
import static org.junit.Assert.*;
import static org.petero.droidfish.ui.MainDestination.*;

public class NavigationStateTest {
    @Test public void mapsAllModes() {
        assertEquals(ANALYSIS, NavigationState.board(GameMode.ANALYSIS));
        assertEquals(ANALYSIS, NavigationState.board(GameMode.EDIT_GAME));
        for (int mode : new int[]{GameMode.PLAYER_WHITE, GameMode.PLAYER_BLACK,
                GameMode.TWO_PLAYERS, GameMode.TWO_COMPUTERS})
            assertEquals(PLAY, NavigationState.board(mode));
    }

    @Test public void cancellationDoesNotChangeActiveSurface() {
        NavigationState state = new NavigationState();
        state.open(ANALYSIS, GameMode.PLAYER_BLACK);
        assertTrue(state.onBoard());
        state.open(FILE, GameMode.PLAYER_BLACK);
        state.open(ANALYSIS, GameMode.PLAYER_BLACK);
        assertEquals(FILE, state.visible(GameMode.PLAYER_BLACK));
        state.back();
        assertEquals(PLAY, state.visible(GameMode.PLAYER_BLACK));
    }

    @Test public void repeatedTapsAndRotationPreserveReturnBoard() {
        for (MainDestination page : new MainDestination[]{PLAY, SCAN, FILE, SETTINGS}) {
            NavigationState state = new NavigationState();
            state.open(page, GameMode.EDIT_GAME);
            state.open(page, GameMode.EDIT_GAME);
            NavigationState rotated = new NavigationState();
            rotated.restore(state.save());
            assertEquals(page, rotated.visible(GameMode.EDIT_GAME));
            rotated.back();
            assertTrue(rotated.onBoard());
            assertEquals(ANALYSIS, rotated.visible(GameMode.EDIT_GAME));
        }
    }

    @Test public void recentsKeepTenDistinctReferencesInOrder() {
        RecentFiles files = new RecentFiles("");
        for (int i = 0; i < 14; i++) files.add("game" + i, false);
        files.add("game8", false);
        files.add("game8", true);
        files = new RecentFiles(files.save());
        assertEquals(10, files.list().size());
        assertEquals("Fgame8", files.list().get(0));
        assertEquals("Pgame8", files.list().get(1));
        assertEquals("Pgame13", files.list().get(2));
        assertFalse(files.list().contains("Pgame4"));
    }

    @Test public void clearingOnlyRemovesReferences() throws Exception {
        File file = File.createTempFile("recent", ".pgn");
        try {
            RecentFiles files = new RecentFiles("");
            files.add(file.getPath(), false);
            String entry = files.list().get(0);
            files.clear();
            assertTrue(files.save().isEmpty());
            assertTrue(RecentFiles.available(entry));
            assertFalse(RecentFiles.available(entry + ".missing"));
        } finally {
            file.delete();
        }
    }
}
