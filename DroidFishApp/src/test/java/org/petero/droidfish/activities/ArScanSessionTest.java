package org.petero.droidfish.activities;

import org.junit.Test;
import static org.junit.Assert.*;

public class ArScanSessionTest {
    @Test public void transientChangesKeepAnalysisUntilConfirmed() {
        ArScanSession state = new ArScanSession();
        state.frame("A", false, 0, 100);
        state.frame("A", false, 250, 100);
        int id = state.start("A w");
        for (int i = 1; i <= 6; i++) {
            assertFalse(state.frame("B", false, i * 500, 100));
            assertTrue(state.frame("A", false, i * 500 + 250, 100));
            assertTrue(state.stable());
            assertTrue(state.current(id));
        }
        assertFalse(state.frame("A", true, 3500, 100));
        assertFalse(state.flipped(false));
        assertFalse(state.lostBoard());
        assertTrue(state.current(id));
        assertFalse(state.frame("B", true, 3750, 100));
        assertTrue(state.frame("B", true, 4000, 100));
        assertTrue(state.stable());
        assertTrue(state.flipped(false));
        assertEquals("B", state.placement(false));
        assertFalse(state.current(id));
        state.start("B w");
        assertFalse(state.lostBoard());
        assertTrue(state.lostBoard());
    }

    @Test public void slowInferenceCanReachEngine() {
        ArScanSession state = new ArScanSession();
        state.frame("8/K7", false, 9000, 8900);
        assertTrue(state.stable());
        int id = state.start("A w");
        state.frame("8/K7", false, 18000, 8900);
        assertTrue(state.current(id));
        assertTrue(ArScanSession.timeoutMs(8900) > 9000);
        state.reset();
        assertFalse(state.current(id));
    }

    @Test public void stabilityTurnChangeAndLoss() {
        ArScanSession state = new ArScanSession();
        for (int i = 0; i < 3; i++) {
            state.frame("8/K7", false, i * 250, 200);
            assertEquals(i >= 1, state.stable());
        }
        int first = state.start("A w");
        assertEquals(-1, state.start("A w"));
        int second = state.start("A b");
        assertFalse(state.current(first));
        assertTrue(state.current(second));
        assertEquals("7K/8", state.placement(true));
        assertTrue(state.flipped(true));
        state.frame("8/K7", false, 3100, 200);
        assertFalse(state.current(second));
        assertFalse(state.stable());
        state.frame("8/K7", false, 3300, 200);
        state.frame("8/K7", true, 3500, 200);
        assertFalse(state.stable());
        state.reset();
        assertFalse(state.stable());
    }
}
