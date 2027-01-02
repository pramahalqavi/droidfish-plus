package org.petero.droidfish.gamelogic;

/** Detached from the game tree, including the position before the selected move. */
public final class MoveInsightInput {
    final Position before, after;
    final Move move;

    MoveInsightInput(Position current, Move last, UndoInfo undo) {
        move = new Move(last);
        after = new Position(current);
        before = new Position(current);
        before.unMakeMove(move, undo);
    }
}
