package org.petero.droidfish.gamelogic;

public final class ArPosition {
    private ArPosition() {}

    public static Position parse(String placement, boolean white, boolean whiteCastle,
                                 boolean blackCastle) throws ChessParseError {
        String rights = (whiteCastle ? "KQ" : "") + (blackCastle ? "kq" : "");
        // readFEN calls removeBogusCastleFlags independently for each home rook.
        return TextIO.readFEN(placement + (white ? " w " : " b ")
                + (rights.isEmpty() ? "-" : rights) + " - 0 1");
    }
}
