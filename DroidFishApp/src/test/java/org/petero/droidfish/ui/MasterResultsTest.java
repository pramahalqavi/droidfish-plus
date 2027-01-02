package org.petero.droidfish.ui;

import org.junit.Test;
import static org.junit.Assert.*;

public class MasterResultsTest {
    @Test public void percentagesUseTheGamesForThatMove() {
        MasterResults results = new MasterResults(13, 5, 2);
        assertEquals(20, results.total);
        assertEquals("65%", results.percent(results.white));
        assertEquals("25%", results.percent(results.draws));
        assertEquals("10%", results.percent(results.black));
    }

    @Test public void emptyAndRareResults() {
        assertEquals("\u2014", new MasterResults(0, 0, 0).percent(0));
        assertEquals("<0.1%", new MasterResults(1, 2000, 0).percent(1));
        assertEquals("100%", new MasterResults(0, 0, 1).percent(1));
    }
}
