package org.petero.droidfish.gamelogic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.petero.droidfish.gamelogic.MoveInsight.Kind.*;
import static org.petero.droidfish.gamelogic.Piece.*;
import static org.petero.droidfish.gamelogic.InsightAttacks.controls;

public final class MoveInsightAnalyzer {
    private MoveInsightAnalyzer() {}

    public static List<MoveInsight> analyze(MoveInsightInput input) {
        if (input == null) return Collections.emptyList();
        Position before = input.before, after = input.after;
        Move m = input.move;
        int piece = before.getPiece(m.from);
        if (piece == EMPTY || m.from == m.to || before.whiteMove == after.whiteMove)
            return Collections.emptyList();
        int type = makeWhite(piece);
        boolean white = before.whiteMove;
        List<MoveInsight> facts = new ArrayList<>();
        boolean check = MoveGen.inCheck(after);
        List<Move> replies = MoveGen.instance.legalMoves(after);
        boolean terminal = replies.isEmpty();
        if (terminal || check) {
            facts.add(new MoveInsight(terminal ? (check ? MATE : STALEMATE) : CHECK,
                    piece, -1, after.getKingSq(!white)));
        }
        if (type == WKING && Math.abs(m.from - m.to) == 2)
            facts.add(new MoveInsight(CASTLE, piece, m.from, m.to));
        if (m.promoteTo != EMPTY)
            facts.add(new MoveInsight(PROMOTE, m.promoteTo, m.from, m.to));
        int victim = before.getPiece(m.to);
        if (victim != EMPTY)
            facts.add(new MoveInsight(CAPTURE, victim, m.from, m.to));
        else if (type == WPAWN && m.to == before.getEpSquare()) {
            int captured = m.to + (white ? -8 : 8);
            facts.add(new MoveInsight(EN_PASSANT, before.getPiece(captured), -1, m.to, captured));
        }

        if (!terminal) {
            int attack = -1, defense = -1;
            int[] centers = type == WPAWN && (m.to == 27 || m.to == 28 || m.to == 35 || m.to == 36)
                    ? new int[]{m.to, m.to + (white ? 7 : -9), m.to + (white ? 9 : -7)}
                    : new int[]{27, 28, 35, 36}; // d4, e4, d5, e5
            for (int sq = 0; sq < 64; sq++) {
                int other = after.getPiece(sq);
                if (other == EMPTY || sq == m.to || !controls(after, m.to, sq)
                        || controls(before, m.from, sq)) continue;
                if (isWhite(other) == white) {
                    if ((defense < 0 || makeWhite(other) < makeWhite(after.getPiece(defense)))
                            && InsightAttacks.canRecapture(after, replies, m.to, sq))
                        defense = sq;
                } else if (attack < 0 || makeWhite(other) < makeWhite(after.getPiece(attack))) {
                    attack = sq;
                }
            }
            if (attack >= 0)
                facts.add(new MoveInsight(InsightAttacks.undefended(after, m.to, attack)
                        ? UNDEFENDED : ATTACK, after.getPiece(attack), m.to, attack));
            if (defense >= 0)
                facts.add(new MoveInsight(DEFEND, after.getPiece(defense), m.to, defense));
            int first = -1, second = -1;
            for (int center : centers) {
                if (center == m.to) facts.add(new MoveInsight(OCCUPY, piece, m.from, m.to));
                if (center != defense && controls(after, m.to, center) && !controls(before, m.from, center)) {
                    if (first < 0) first = center;
                    else if (second < 0) second = center;
                }
            }
            if (first >= 0 && (second >= 0 || (first != attack && first != defense)))
                facts.add(new MoveInsight(CONTROL, piece, m.to, first, second));

            int home = white ? 0 : 56;
            if (type == WPAWN) addOpenedLine(facts, before, after, m, white);
            if ((type == WKNIGHT || type == WBISHOP) && m.from / 8 == home / 8 && m.to / 8 != home / 8) {
                boolean rights = white ? after.h1Castle() : after.h8Castle();
                if (rights && (m.from == home + 5 || m.from == home + 6)
                        && after.getPiece(m.from) == EMPTY) {
                    int other = home + (m.from == home + 5 ? 6 : 5);
                    facts.add(new MoveInsight(CLEAR_CASTLE, after.getPiece(other), -1, m.from,
                            after.getPiece(other) == EMPTY ? -1 : other));
                }
                facts.add(new MoveInsight(DEVELOP, piece, m.from, m.to));
            }
        }
        if (facts.isEmpty()) facts.add(new MoveInsight(MOVE, piece, m.from, m.to));
        return Collections.unmodifiableList(facts.subList(0, Math.min(3, facts.size())));
    }

    private static void addOpenedLine(List<MoveInsight> facts, Position before, Position after,
                                      Move m, boolean white) {
        for (int type : new int[]{WBISHOP, WROOK, WQUEEN}) {
            for (int from = 0; from < 64; from++) {
                int slider = after.getPiece(from);
                if (slider != (white ? type : makeBlack(type))) continue;
                int dx = Position.getX(m.from) - Position.getX(from);
                int dy = Position.getY(m.from) - Position.getY(from);
                if (dx != 0 && dy != 0 && Math.abs(dx) != Math.abs(dy)) continue;
                if (!controls(after, from, m.from)) continue;
                int x = Position.getX(m.from), y = Position.getY(m.from), target = -1;
                for (int i = 0; i < 2; i++) {
                    x += Integer.signum(dx);
                    y += Integer.signum(dy);
                    if (x < 0 || x > 7 || y < 0 || y > 7) break;
                    int sq = Position.getSquare(x, y);
                    if (after.getPiece(sq) != EMPTY || !controls(after, from, sq)
                            || controls(before, from, sq)) break;
                    target = sq;
                }
                if (target >= 0) {
                    facts.add(new MoveInsight(OPEN_LINE, slider, from, target));
                    return;
                }
            }
        }
    }
}
