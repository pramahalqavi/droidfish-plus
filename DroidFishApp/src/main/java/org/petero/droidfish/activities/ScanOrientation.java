package org.petero.droidfish.activities;

/** Estimates the player's perspective from image rows, starting at the top. */
final class ScanOrientation {
    final String[][] board;
    final boolean flipped;

    private ScanOrientation(String[][] board, boolean flipped) {
        this.board = board;
        this.flipped = flipped;
    }

    static boolean shouldRotate180(String[][] board, float[][] confidence) {
        int whitePawns = 0, blackPawns = 0;
        double score = 0, pawnScore = 0, totalWeight = 0;
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                String piece = board[row][col];
                float conf = confidence[row][col];
                if (conf < 0.5f || piece.isEmpty())
                    continue;
                boolean pawn = piece.equalsIgnoreCase("p");
                boolean white = Character.isUpperCase(piece.charAt(0));
                double weight = conf * (pawn ? 2.0 : piece.equalsIgnoreCase("k") ? 1.0 : 0.5);
                // Keep row distances scaled by seven until the threshold comparison.
                double contribution = weight * (white ? 2 * row - 7 : 7 - 2 * row);
                totalWeight += weight;
                score += contribution;
                if (pawn) {
                    pawnScore += contribution;
                    if (white)
                        whitePawns++;
                    else
                        blackPawns++;
                }
            }
        }
        // Preserve image order when pawns are scarce or disagree with the overall score.
        return whitePawns > 0 && blackPawns > 0 && whitePawns + blackPawns >= 4
                && pawnScore < 0 && score < -0.25 * 7 * totalWeight;
    }

    static ScanOrientation normalize(String[][] board, float[][] confidence) {
        if (!shouldRotate180(board, confidence))
            return new ScanOrientation(board, false);
        String[][] rotated = new String[8][8];
        for (int row = 0; row < 8; row++)
            for (int col = 0; col < 8; col++)
                rotated[7 - row][7 - col] = board[row][col];
        // Display the canonical position from the same side as the original image.
        return new ScanOrientation(rotated, true);
    }
}
