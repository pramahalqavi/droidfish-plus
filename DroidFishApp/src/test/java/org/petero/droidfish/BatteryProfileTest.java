package org.petero.droidfish;

import org.junit.Test;
import static org.junit.Assert.*;

public class BatteryProfileTest {
    @Test public void defaultsAndLimits() {
        assertSame(BatteryProfile.BALANCED, BatteryProfile.from(null));
        assertSame(BatteryProfile.BALANCED, BatteryProfile.from("unknown"));
        assertEquals("go depth 16 movetime 3000", BatteryProfile.from("saver").analysisCommand());
        assertEquals("go depth 20 movetime 5000", BatteryProfile.from("balanced").analysisCommand());
        assertEquals("go infinite", BatteryProfile.from("performance").analysisCommand());
        assertEquals(0, BatteryProfile.PERFORMANCE.idleMs);
        assertTrue(BatteryProfile.SAVER.refreshMs > BatteryProfile.BALANCED.refreshMs);
        assertTrue(BatteryProfile.BALANCED.trackingMs > BatteryProfile.PERFORMANCE.trackingMs);
    }
}
