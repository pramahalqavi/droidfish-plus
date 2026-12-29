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

    static long timeoutMs(long elapsedMs) {
        return Math.max(GAP_MS, Math.min(20000, elapsedMs * 2 + 500));
    }

    void frame(String pieces, boolean reversed, long now, long elapsedMs) {
        if (now - lastFrame > timeoutMs(elapsedMs) || !pieces.equals(placement) || reversed != flipped) {
            reset();
            placement = pieces;
            flipped = reversed;
        }
        lastFrame = now;
        // Slow devices can take several seconds per inference. Don't starve the engine.
        count += elapsedMs >= 1000 ? 2 : 1;
    }

    boolean stable() { return count >= 2; }

    void reset() {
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
