package org.petero.droidfish.gamelogic;

/** A verifiable effect of one move. Negative origins mark squares without arrows. */
public final class MoveInsight {
    public enum Kind {
        MATE, STALEMATE, CHECK, CASTLE, PROMOTE, CAPTURE, EN_PASSANT,
        ATTACK, UNDEFENDED, DEFEND, OCCUPY, CONTROL, OPEN_LINE, CLEAR_CASTLE,
        DEVELOP, MOVE
    }

    public final Kind kind;
    public final int piece, origin, target, second;

    MoveInsight(Kind kind, int piece, int origin, int target) {
        this(kind, piece, origin, target, -1);
    }

    MoveInsight(Kind kind, int piece, int origin, int target, int second) {
        this.kind = kind;
        this.piece = piece;
        this.origin = origin;
        this.target = target;
        this.second = second;
    }
}
