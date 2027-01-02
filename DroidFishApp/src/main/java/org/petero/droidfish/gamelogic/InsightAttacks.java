package org.petero.droidfish.gamelogic;

import static org.petero.droidfish.gamelogic.Piece.*;

final class InsightAttacks {
    private InsightAttacks() {}

    /** Geometry first, then reject any transfer that exposes the moving king.
     * A friendly target models the square after that piece has been captured. */
    static boolean controls(Position p, int from, int to) {
        int piece = p.getPiece(from);
        if (piece == EMPTY || from == to || makeWhite(p.getPiece(to)) == WKING) return false;
        int dx = Position.getX(to) - Position.getX(from);
        int dy = Position.getY(to) - Position.getY(from);
        int x = Math.abs(dx), y = Math.abs(dy);
        switch (makeWhite(piece)) {
        case WPAWN:
            if (x != 1 || dy != (isWhite(piece) ? 1 : -1)) return false;
            break;
        case WKNIGHT:
            if (x * y != 2) return false;
            break;
        case WKING:
            if (Math.max(x, y) != 1) return false;
            break;
        default:
            if (x != y && x != 0 && y != 0) return false;
            if (makeWhite(piece) == WBISHOP && x != y) return false;
            if (makeWhite(piece) == WROOK && x == y) return false;
            int step = Integer.signum(dx) + 8 * Integer.signum(dy);
            for (int sq = from + step; sq != to; sq += step)
                if (p.getPiece(sq) != EMPTY) return false;
        }
        Position copy = new Position(p);
        copy.setWhiteMove(isWhite(piece));
        copy.setPiece(from, EMPTY);
        copy.setPiece(to, piece);
        return !MoveGen.inCheck(copy);
    }

    /** Verify the moved piece can recapture after an actual legal attack on a teammate. */
    static boolean canRecapture(Position pos, java.util.List<Move> replies, int defender, int target) {
        for (Move capture : replies) {
            if (capture.to != target) continue;
            Position copy = new Position(pos);
            copy.makeMove(capture, new UndoInfo());
            for (Move reply : MoveGen.instance.legalMoves(copy))
                if (reply.from == defender && reply.to == target) return true;
        }
        return false;
    }

    /** Test legal recaptures after the hypothetical capture, including discovered pins. */
    static boolean undefended(Position pos, int from, int to) {
        Position copy = new Position(pos);
        copy.setWhiteMove(isWhite(pos.getPiece(from)));
        copy.setEpSquare(-1);
        if (makeWhite(copy.getPiece(from)) == WPAWN && (to < 8 || to >= 56)) return false;
        copy.makeMove(new Move(from, to, EMPTY), new UndoInfo());
        for (Move reply : MoveGen.instance.legalMoves(copy))
            if (reply.to == to) return false;
        return true;
    }
}
