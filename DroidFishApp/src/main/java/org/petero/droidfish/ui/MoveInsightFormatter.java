package org.petero.droidfish.ui;

import android.content.Context;
import org.petero.droidfish.R;
import org.petero.droidfish.gamelogic.MoveInsight;
import org.petero.droidfish.gamelogic.Piece;
import org.petero.droidfish.gamelogic.TextIO;

final class MoveInsightFormatter {
    private static final int[] names = {0, R.string.coach_king, R.string.queen, R.string.rook,
            R.string.bishop, R.string.knight, R.string.coach_pawn};

    static String describe(Context c, MoveInsight fact) {
        String from = fact.origin < 0 ? "" : TextIO.squareToString(fact.origin);
        String to = TextIO.squareToString(fact.target);
        String second = fact.second < 0 ? "" : TextIO.squareToString(fact.second);
        String piece = fact.piece == Piece.EMPTY ? "" :
                c.getString(names[Piece.makeWhite(fact.piece)]).toLowerCase(c.getResources().getConfiguration().locale);
        switch (fact.kind) {
        case MATE: return c.getString(R.string.coach_mate, to);
        case STALEMATE: return c.getString(R.string.coach_stalemate);
        case CHECK: return c.getString(R.string.coach_check, to);
        case CASTLE: return c.getString(R.string.coach_castle, to,
                TextIO.squareToString((fact.origin + fact.target) / 2));
        case PROMOTE: return c.getString(R.string.coach_promotion, piece, to);
        case CAPTURE: return c.getString(R.string.coach_capture, piece, to);
        case EN_PASSANT: return c.getString(R.string.coach_ep, second, to);
        case ATTACK: return c.getString(R.string.coach_attack, piece, to);
        case UNDEFENDED: return c.getString(R.string.coach_undefended, piece, to);
        case DEFEND: return c.getString(R.string.coach_defense, piece, to);
        case OCCUPY: return c.getString(R.string.coach_occupy, to);
        case CONTROL: return fact.second < 0 ? c.getString(R.string.coach_control, to) :
                c.getString(R.string.coach_two, to, second);
        case OPEN_LINE: return c.getString(R.string.coach_line, from, to, piece);
        case CLEAR_CASTLE: return fact.second < 0 ? c.getString(R.string.coach_clear, to) :
                c.getString(R.string.coach_blocked, to, piece, second);
        case DEVELOP: return c.getString(R.string.coach_develop, piece, from, to);
        default: return c.getString(R.string.coach_move, piece, from, to);
        }
    }

    private MoveInsightFormatter() {}
}
