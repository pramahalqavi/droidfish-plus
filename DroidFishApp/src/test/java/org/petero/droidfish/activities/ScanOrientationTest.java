package org.petero.droidfish.activities;

import org.junit.Test;
import static org.junit.Assert.*;

public class ScanOrientationTest {
    private final String[][] board = new String[8][8];
    private final float[][] confidence = new float[8][8];

    private void load(String... rows) {
        for (int r = 0; r < 8; r++)
            for (int c = 0; c < 8; c++) {
                char piece = rows[r].charAt(c);
                board[r][c] = piece == '.' ? "" : String.valueOf(piece);
                confidence[r][c] = piece == '.' ? 0 : 1;
            }
    }

    private void checkPerspectives(String... rows) {
        load(rows);
        String[][] expected = board.clone();
        for (int i = 0; i < 8; i++)
            expected[i] = board[i].clone();
        ScanOrientation upright = ScanOrientation.normalize(board, confidence);
        assertFalse(upright.flipped);
        assertSame(board, upright.board);
        String[] reversed = new String[8];
        for (int i = 0; i < 8; i++)
            reversed[i] = new StringBuilder(rows[7-i]).reverse().toString();
        load(reversed);
        ScanOrientation scan = ScanOrientation.normalize(board, confidence);
        assertTrue(scan.flipped);
        String[][] result = scan.board;
        assertArrayEquals(expected, result);
        assertEquals(reversed[0], rowText(board[0]));
        load(rows);
        assertSame(result, ScanOrientation.normalize(result, confidence).board);
    }

    private String rowText(String[] row) {
        StringBuilder text = new StringBuilder();
        for (String piece : row)
            text.append(piece.isEmpty() ? "." : piece);
        return text.toString();
    }

    @Test public void bothPerspectives() {
        checkPerspectives("rnbqkbnr","pppppppp","........","........",
                          "........","........","PPPPPPPP","RNBQKBNR");
        checkPerspectives("r.bq.rk.","ppp..ppp","..n..n..","...p....",
                          "...PP...","..N..N..","PP...PPP","R.BQ.RK.");
    }

    @Test public void insufficientEvidence() {
        load("........","........","........","........","........","........","........","........");
        assertFalse(ScanOrientation.shouldRotate180(board, confidence));
        load("....K...","........","........","........","........","........","........","....k...");
        assertFalse(ScanOrientation.shouldRotate180(board, confidence));
        load("....K...","PPPP....","........","........","........","........","........","....k...");
        assertFalse(ScanOrientation.shouldRotate180(board, confidence));
        load("....K...","PP......","........","........","........","........","pp......","....k...");
        confidence[1][0] = 0.49f;
        assertFalse(ScanOrientation.shouldRotate180(board, confidence));
        confidence[1][0] = 0.5f;
        assertTrue(ScanOrientation.shouldRotate180(board, confidence));
    }

    @Test public void ambiguousOrConflictingEvidence() {
        load("........","Pp......","........","........","........","........","Pp......","........");
        assertFalse(ScanOrientation.shouldRotate180(board, confidence));
        load("RNBQKBNR","........","........","pp......","PP......","........","........","rnbqkbnr");
        assertFalse(ScanOrientation.shouldRotate180(board, confidence));
        // Three pawns at distance 3 and five at distance 1 give exactly -14/56.
        load("........","........","PPP.....","P.......","pppp....","........","........","........");
        assertFalse(ScanOrientation.shouldRotate180(board, confidence));
    }

    @Test public void noisyDetectionStillRotatesWithBoard() {
        load("RNBKQBNR","PPPPPPPP","........","..q.....","........","........","pppppppp","rnbkqbnr");
        confidence[3][2] = 0.2f;
        assertEquals("q", ScanOrientation.normalize(board, confidence).board[4][5]);
        assertEquals("q", board[3][2]);
        assertEquals(0.2f, confidence[3][2], 0);
    }
}
