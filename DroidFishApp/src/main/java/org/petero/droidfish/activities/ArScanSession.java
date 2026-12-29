package org.petero.droidfish.activities;

/** Main-thread state. Camera motion changes geometry, not the analysis key. */
final class ArScanSession {
    static final int GAP_MS = 2500;
    private String placement;
    private boolean flipped;
    private int count;
    private long lastFrame;
    private String searchFen;
    private int generation;
    private String pending;
    private boolean pendingFlipped;
    private boolean missed;

    static long timeoutMs(long elapsedMs) {
        return Math.max(GAP_MS, Math.min(20000, elapsedMs * 2 + 500));
    }

    /** False keeps the last valid result and its existing expiry timer intact. */
    boolean frame(String pieces, boolean reversed, long now, long elapsedMs) {
        missed = false;
        if (now - lastFrame > timeoutMs(elapsedMs))
            reset();
        if (!pieces.equals(placement) || reversed != flipped) {
            if (hasPosition() && elapsedMs < 1000) {
                if (!pieces.equals(pending) || reversed != pendingFlipped) {
                    pending = pieces;
                    pendingFlipped = reversed;
                    return false;
                }
                // The pending detection and this frame agree. Switch directly.
                reset();
                count = 1;
            } else {
                reset();
            }
            placement = pieces;
            flipped = reversed;
        }
        pending = null;
        lastFrame = now;
        // Slow devices can take several seconds per inference. Don't starve the engine.
        count += elapsedMs >= 1000 ? 2 : 1;
        return true;
    }

    boolean lostBoard() {
        pending = null;
        if (!hasPosition() || missed) return true;
        missed = true;
        return false;
    }

    boolean stable() { return count >= 2; }

    boolean hasPosition() { return searchFen != null; }

    void tracked(long now) { lastFrame = now; }

    void reset() {
        pending = null;
        missed = false;
        count = 0;
        placement = null;
        invalidate();
    }

    boolean flipped(boolean rotate) { return flipped ^ rotate; }

    String placement(boolean rotate) {
        // Each empty run is one digit. Reversing ranks and files reverses the entire field.
        return rotate ? new StringBuilder(placement).reverse().toString() : placement;
    }

    void invalidate() {
        generation++;
        searchFen = null;
    }

    int start(String fen) {
        if (fen.equals(searchFen))
            return -1;
        searchFen = fen;
        return ++generation;
    }

    boolean current(int id) { return id == generation && searchFen != null; }
}
