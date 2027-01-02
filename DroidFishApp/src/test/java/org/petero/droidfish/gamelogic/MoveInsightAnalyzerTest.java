package org.petero.droidfish.gamelogic;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;
import static org.petero.droidfish.gamelogic.MoveInsight.Kind.*;

public class MoveInsightAnalyzerTest {
    private static List<MoveInsight> play(Position pos, String uci) {
        Move move = TextIO.UCIstringToMove(uci);
        assertTrue(uci, MoveGen.instance.legalMoves(pos).contains(move));
        UndoInfo undo = new UndoInfo();
        pos.makeMove(move, undo);
        Position copy = new Position(pos);
        List<MoveInsight> result = MoveInsightAnalyzer.analyze(new MoveInsightInput(pos, move, undo));
        assertEquals(copy, pos);
        assertTrue(result.size() > 0 && result.size() <= 3);
        return result;
    }

    private static void check(MoveInsight fact, MoveInsight.Kind kind, String target) {
        assertEquals(kind, fact.kind);
        assertEquals(target, TextIO.squareToString(fact.target));
    }

    @Test public void opening() throws Exception {
        Position pos = TextIO.readFEN(TextIO.startPosFEN);
        List<MoveInsight> facts = play(pos, "e2e4");
        check(facts.get(0), OCCUPY, "e4");
        check(facts.get(1), CONTROL, "d5");
        assertEquals(TextIO.getSquare("f5"), facts.get(1).second);
        check(facts.get(2), OPEN_LINE, "c4");
        facts = play(pos, "e7e5");
        check(facts.get(2), OPEN_LINE, "c5");
        facts = play(pos, "g1f3");
        check(facts.get(0), UNDEFENDED, "e5");
        check(facts.get(1), CONTROL, "d4");
        check(facts.get(2), CLEAR_CASTLE, "g1");
        assertEquals(TextIO.getSquare("f1"), facts.get(2).second);
        facts = play(pos, "b8c6");
        check(facts.get(0), DEFEND, "e5");
        check(facts.get(1), CONTROL, "d4");
        check(facts.get(2), DEVELOP, "c6");
    }

    @Test public void pinsAndBlockers() throws Exception {
        Position p = TextIO.readFEN("4r1k1/8/8/8/8/8/4N3/4K3 w - - 0 1");
        assertFalse(InsightAttacks.controls(p, TextIO.getSquare("e2"), TextIO.getSquare("d4")));
        p = TextIO.readFEN(TextIO.startPosFEN);
        assertFalse(InsightAttacks.controls(p, 5, 26));
        assertFalse(InsightAttacks.controls(p, 0, 24));
        assertTrue(MoveInsightAnalyzer.analyze(null).isEmpty());
    }

    @Test public void specialMoves() throws Exception {
        Position p = TextIO.readFEN("7k/8/8/3pP3/8/8/8/K7 w - d6 0 1");
        MoveInsight ep = play(p, "e5d6").get(0);
        check(ep, EN_PASSANT, "d6");
        assertEquals(TextIO.getSquare("d5"), ep.second);
        p = TextIO.readFEN("7k/P7/8/8/8/8/8/4K3 w - - 0 1");
        check(play(p, "a7a8q").get(1), PROMOTE, "a8");
        p = TextIO.readFEN("4k2r/8/8/8/8/8/8/K7 b k - 0 23");
        check(play(p, "e8g8").get(0), CASTLE, "g8");
        p = TextIO.readFEN("4k3/8/8/8/8/8/8/4K1NR w - - 0 1");
        for (MoveInsight i : play(p, "g1f3")) assertNotEquals(CLEAR_CASTLE, i.kind);
    }

    @Test public void quietMoveAndDefendedPawn() throws Exception {
        Position p = TextIO.readFEN("7k/8/8/8/8/8/P7/4K3 w - - 0 1");
        check(play(p, "a2a3").get(0), MOVE, "a3");
        p = TextIO.readFEN("6k1/8/2n5/4p3/8/8/8/4K1N1 w - - 0 1");
        check(play(p, "g1f3").get(0), ATTACK, "e5");
    }

    @Test public void terminalPositions() throws Exception {
        Position p = TextIO.readFEN("7k/8/5KQ1/8/8/8/8/8 w - - 0 1");
        check(play(p, "g6g7").get(0), MATE, "h8");
        p = TextIO.readFEN("7k/8/5K2/6Q1/8/8/8/8 w - - 0 1");
        check(play(p, "g5g6").get(0), STALEMATE, "h8");
    }
}
