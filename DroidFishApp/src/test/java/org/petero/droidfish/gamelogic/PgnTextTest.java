package org.petero.droidfish.gamelogic;

import org.junit.Test;
import org.petero.droidfish.PGNOptions;
import static org.junit.Assert.*;

public class PgnTextTest {
    private final PGNOptions options = new PGNOptions();

    @Test public void acceptsPlainAndTaggedGames() throws Exception {
        options.imp.variations = true;
        assertTrue(GameTree.isPlayablePgn("1. e4 e5 2. Nf3 Nc6 *", options));
        assertTrue(GameTree.isPlayablePgn("[Event \"Test\"]\n\n1. d4 d5 (1... Nf6) *", options));
    }

    @Test public void rejectsEmptyAndUnplayableText() throws Exception {
        assertFalse(GameTree.isPlayablePgn("", options));
        assertFalse(GameTree.isPlayablePgn("not a game", options));
        assertFalse(GameTree.isPlayablePgn("[Event \"Test\"]\n\n1. e5 *", options));
    }
}
