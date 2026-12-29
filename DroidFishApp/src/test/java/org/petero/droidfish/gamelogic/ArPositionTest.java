package org.petero.droidfish.gamelogic;

import org.junit.Test;
import static org.junit.Assert.*;

public class ArPositionTest {
    @Test public void switchesAreIndependentOfTurnAndBlockers() throws Exception {
        String placement = TextIO.startPosFEN.split(" ")[0];
        String[] rights = {"-", "KQ", "kq", "KQkq"};
        for (boolean white : new boolean[]{true, false}) {
            for (int i = 0; i < 4; i++) {
                Position p = ArPosition.parse(placement, white, (i & 1) != 0, (i & 2) != 0);
                assertEquals(placement + (white ? " w " : " b ") + rights[i] + " - 0 1", TextIO.toFEN(p));
                assertEquals(20, MoveGen.instance.legalMoves(p).size());
            }
        }
    }

    @Test public void onlyEligibleWingsSurvive() throws Exception {
        Position p = ArPosition.parse("r3k3/8/8/8/8/8/8/4K2R", true, true, true);
        assertEquals("Kq", TextIO.toFEN(p).split(" ")[2]);
        p = ArPosition.parse("r2k3r/8/8/8/8/8/8/R4K1R", true, true, true);
        assertEquals(0, p.getCastleMask());
        p = ArPosition.parse("4k3/8/8/8/8/8/8/r2BK3", true, true, true);
        assertEquals(0, p.getCastleMask());
    }

    @Test(expected = ChessParseError.class)
    public void rejectMissingKing() throws Exception {
        ArPosition.parse("4k3/8/8/8/8/8/8/8", true, false, false);
    }

    @Test public void terminalAndForcedPositions() throws Exception {
        Position mate = ArPosition.parse("7k/6Q1/5K2/8/8/8/8/8", false, false, false);
        assertTrue(MoveGen.inCheck(mate));
        assertTrue(MoveGen.instance.legalMoves(mate).isEmpty());
        Position stale = ArPosition.parse("7k/5Q2/6K1/8/8/8/8/8", false, false, false);
        assertFalse(MoveGen.inCheck(stale));
        assertTrue(MoveGen.instance.legalMoves(stale).isEmpty());
        Position forced = ArPosition.parse("7k/8/5K2/8/8/8/8/7R", false, false, false);
        assertEquals(1, MoveGen.instance.legalMoves(forced).size());
    }
}
