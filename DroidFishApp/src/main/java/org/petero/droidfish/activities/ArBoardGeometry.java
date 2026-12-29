package org.petero.droidfish.activities;

/** Axis-aligned board in upright, cropped analysis pixels. */
final class ArBoardGeometry {
    final float left, top, width, height;

    static ArBoardGeometry guide(int w, int h) {
        float side = Math.min(w, h) * .9f;
        return new ArBoardGeometry((w - side) / 2, (h - side) / 2, side, side);
    }

    // Analysis and Preview share a CameraX ViewPort, cropped and rotated upright.
    ArBoardGeometry inPreview(int w, int h, int previewW, int previewH) {
        float sx = (float) previewW / w, sy = (float) previewH / h;
        return new ArBoardGeometry(left * sx, top * sy, width * sx, height * sy);
    }

    ArBoardGeometry(float left, float top, float width, float height) {
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
    }

    static ArBoardGeometry fromModel(float x, float y, float w, float h, int size,
                                     int padX, int padY, int scaledW, int scaledH,
                                     int imageW, int imageH) {
        float sx = (float) imageW / scaledW;
        float sy = (float) imageH / scaledH;
        return new ArBoardGeometry((x * size - padX) * sx, (y * size - padY) * sy,
                w * size * sx, h * size * sy);
    }

    boolean fits(int w, int h) {
        return left >= 0 && top >= 0 && left + width <= w && top + height <= h
                && height > 0 && width / height >= .85f && width / height <= 1.15f;
    }

    float x(int square, boolean flipped) {
        int file = square % 8;
        return left + (flipped ? 7.5f - file : file + .5f) * width / 8;
    }

    float y(int square, boolean flipped) {
        int rank = square / 8;
        return top + (flipped ? rank + .5f : 7.5f - rank) * height / 8;
    }
}
