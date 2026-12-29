package org.petero.droidfish.gamelogic;

import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import org.petero.droidfish.gamelogic.SearchListener.PvInfo;
import static org.junit.Assert.*;

public class ArEngineSessionTest {
    @Test public void scoresUseWhitePerspective() {
        PvInfo line = pv(10);
        line.score = 42;
        assertEquals("+0.42", ArEngineSession.evaluation(line, true));
        assertEquals("-0.42", ArEngineSession.evaluation(line, false));
        line.score = -3;
        line.isMate = true;
        assertEquals("+M3", ArEngineSession.evaluation(line, false));
        assertEquals("-M3", ArEngineSession.evaluation(line, true));
    }

    @Test public void algebraicMoves() throws Exception {
        Position start = TextIO.readFEN(TextIO.startPosFEN);
        assertEquals("Nf3", ArEngineSession.notation(start, new Move(6, 21, 0)));
        Position promotion = TextIO.readFEN("7k/P7/8/8/8/8/8/4K3 w - - 0 1");
        assertEquals("a8=Q+", ArEngineSession.notation(promotion, new Move(48, 56, Piece.WQUEEN)));
    }

    private PvInfo pv(int depth, Move... moves) {
        return new PvInfo(depth, 0,0,0,0,0,0,0,false,false,false,
                new ArrayList<>(Arrays.asList(moves)));
    }

    @Test public void alternativesNotReplies() {
        Move first = new Move(12,28,0), reply = new Move(52,36,0), second = new Move(11,27,0);
        PvInfo a = pv(8, first, reply);
        assertEquals(Arrays.asList(first, second), ArEngineSession.candidates(Arrays.asList(a, pv(8,second))));
        assertEquals(1, ArEngineSession.candidates(Arrays.asList(a, a)).size());
        assertEquals(1, ArEngineSession.candidates(Arrays.asList(a, pv(7,second))).size());
        assertEquals(0, ArEngineSession.candidates(Arrays.asList(pv(0), a)).size());
    }

    @Test public void distinctPromotions() {
        Move q = new Move(48,56,Piece.WQUEEN), n = new Move(48,56,Piece.WKNIGHT);
        assertEquals(2, ArEngineSession.candidates(Arrays.asList(pv(9,q), pv(9,n))).size());
    }
}
