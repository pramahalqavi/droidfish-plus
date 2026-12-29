package org.petero.droidfish.activities;

import java.nio.ByteBuffer;

/** Compare camera luminance with the last verified board, without allocating RGB frames. */
final class ArFrameTracker {
    private static final int SIDE = 64;
    private final int refreshMs;

    ArFrameTracker(int refreshMs) { this.refreshMs = refreshMs; }
    private final int[] reference = new int[SIDE * SIDE];
    private final int[] changed = new int[64];
    private ArBoardGeometry board;
    private long timestamp;

    /** A cropped camera Y plane addressed in upright preview coordinates. */
    static final class Plane {
        final ByteBuffer data;
        final int width, height;
        private final int origin, dx, dy;

        Plane(ByteBuffer data, int stride, int pixel, int left, int top, int w, int h, int rotation) {
            this.data = data;
            int base = data.position() + top * stride + left * pixel;
            width = rotation % 180 == 0 ? w : h;
            height = rotation % 180 == 0 ? h : w;
            switch (rotation) {
                case 90:
                    origin = base + (h - 1) * stride;
                    dx = -stride;
                    dy = pixel;
                    break;
                case 180:
                    origin = base + (h - 1) * stride + (w - 1) * pixel;
                    dx = -pixel;
                    dy = -stride;
                    break;
                case 270:
                    origin = base + (w - 1) * pixel;
                    dx = stride;
                    dy = -pixel;
                    break;
                default:
                    origin = base;
                    dx = pixel;
                    dy = stride;
            }
        }

        int at(int x, int y) {
            return data.get(origin + x * dx + y * dy) & 255;
        }
    }

    void remember(Plane plane, ArBoardGeometry bounds, long now) {
        board = bounds;
        timestamp = now;
        for (int y = 0; y < SIDE; y++)
            for (int x = 0; x < SIDE; x++)
                reference[y * SIDE + x] = plane.at(col(x), row(y));
    }

    private int col(int x) { return (int)(board.left + (x + .5f) * board.width / SIDE); }
    private int row(int y) { return (int)(board.top + (y + .5f) * board.height / SIDE); }

    boolean expired(long now) { return now - timestamp >= refreshMs; }

    ArBoardGeometry track(Plane plane, long now) {
        if (board == null || expired(now) || !board.fits(plane.width, plane.height))
            return null;
        // Find small camera translations on a sparse grid. Never accumulate drift.
        int step = Math.max(1, Math.round(board.width / 128));
        int best = Integer.MAX_VALUE, dx = 0, dy = 0;
        for (int j = -2; j <= 2; j++) {
            for (int i = -2; i <= 2; i++) {
                int sx = i * step, sy = j * step;
                if (board.left + sx < 0 || board.top + sy < 0
                        || board.left + sx + board.width > plane.width
                        || board.top + sy + board.height > plane.height) continue;
                int error = Math.abs(i) + Math.abs(j);
                for (int y = 1; y < SIDE; y += 3)
                    for (int x = 1; x < SIDE; x += 3)
                        error += Math.abs(reference[y * SIDE + x] - plane.at(col(x) + sx, row(y) + sy));
                if (error < best) {
                    best = error;
                    dx = sx;
                    dy = sy;
                }
            }
        }
        // A single pawn can change very little of the total image. Check every square.
        java.util.Arrays.fill(changed, 0);
        int total = 0;
        for (int y = 0; y < SIDE; y++) {
            for (int x = 0; x < SIDE; x++) {
                int delta = Math.abs(reference[y * SIDE + x] - plane.at(col(x) + dx, row(y) + dy));
                total += delta;
                if (delta > 28 && ++changed[(y / 8) * 8 + x / 8] >= 5)
                    return null;
            }
        }
        if (total > SIDE * SIDE * 8) return null;
        return new ArBoardGeometry(board.left + dx, board.top + dy, board.width, board.height);
    }
}
