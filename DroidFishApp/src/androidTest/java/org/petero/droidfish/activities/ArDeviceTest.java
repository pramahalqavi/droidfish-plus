package org.petero.droidfish.activities;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CompoundButton;
import androidx.test.platform.app.InstrumentationRegistry;
import org.petero.droidfish.R;
import org.petero.droidfish.PieceSet;
import org.junit.Test;
import org.petero.droidfish.DroidFishApp;
import org.petero.droidfish.gamelogic.ArEngineSession;
import org.petero.droidfish.gamelogic.Move;
import org.petero.droidfish.gamelogic.MoveGen;
import org.petero.droidfish.gamelogic.Position;
import org.petero.droidfish.gamelogic.TextIO;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import static org.junit.Assert.*;

public class ArDeviceTest {
    @Test public void annotatedTextImport() throws Exception {
        org.petero.droidfish.PGNOptions options = new org.petero.droidfish.PGNOptions();
        options.imp.comments = true;
        options.imp.variations = true;
        String pgn = "[Event \"Text import\"]\n\n1. d4 {note} d5 (1... Nf6) 2. c4 *";
        assertTrue(org.petero.droidfish.gamelogic.GameTree.isPlayablePgn(pgn, options));
        org.petero.droidfish.gamelogic.GameTree tree = new org.petero.droidfish.gamelogic.GameTree(null);
        assertTrue(tree.readPGN(pgn, options));
        tree.goForward(0);
        assertEquals(2, tree.variations().size());
    }

    @Test public void cropPrecedesCameraRotation() {
        Bitmap raw = Bitmap.createBitmap(8, 6, Bitmap.Config.ARGB_8888);
        Rect crop = new Rect(2, 1, 6, 4);
        // Use uniform patches so bilinear filtering cannot dilute a single test pixel.
        Canvas markers = new Canvas(raw);
        Paint color = new Paint();
        color.setColor(0xffff0000);
        markers.drawRect(1, 0, 4, 3, color);
        color.setColor(0xff00ff00);
        markers.drawRect(4, 2, 7, 5, color);
        Bitmap input = Bitmap.createBitmap(640, 640, Bitmap.Config.ARGB_8888);
        ScannerInference.drawInput(input, raw, crop, 90, 3, 4);
        assertEquals(0xffff0000, input.getPixel(480, 80));
        assertEquals(0xff00ff00, input.getPixel(160, 560));
        ScannerInference.drawInput(input, raw, crop, 270, 3, 4);
        assertEquals(0xffff0000, input.getPixel(160, 560));
        assertEquals(0xff00ff00, input.getPixel(480, 80));
    }

    @Test public void controlsAndRankedOverlay() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            ContextThemeWrapper context = new ContextThemeWrapper(DroidFishApp.getContext(), R.style.AppTheme);
            View root = LayoutInflater.from(context).inflate(R.layout.ar_scan, null);
            CompoundButton turn = root.findViewById(R.id.ar_turn);
            android.widget.ToggleButton flip = root.findViewById(R.id.ar_flip);
            assertEquals(0xff092822, turn.getCurrentTextColor());
            assertEquals(0xffffffff, flip.getCurrentTextColor());
            flip.toggle();
            assertEquals(0xff092822, flip.getCurrentTextColor());
            CompoundButton white = root.findViewById(R.id.ar_wc);
            CompoundButton black = root.findViewById(R.id.ar_bc);
            assertTrue(turn.isChecked());
            assertFalse(white.isChecked());
            assertFalse(black.isChecked());
            CompoundButton blackTurn = root.findViewById(R.id.ar_turn_black);
            blackTurn.performClick();
            assertTrue(blackTurn.isChecked());
            assertEquals(0xff092822, blackTurn.getCurrentTextColor());
            black.toggle();
            assertFalse(turn.isChecked());
            assertTrue(black.isChecked());
            assertFalse(white.isChecked());
            ArMoveOverlay overlay = root.findViewById(R.id.ar_overlay);
            int w = context.getResources().getDisplayMetrics().widthPixels;
            int h = context.getResources().getDisplayMetrics().heightPixels;
            root.findViewById(R.id.ar_status).setVisibility(View.GONE);
            root.findViewById(R.id.ar_results).setVisibility(View.VISIBLE);
            android.widget.TextView first = root.findViewById(R.id.ar_first);
            android.widget.TextView second = root.findViewById(R.id.ar_second);
            first.setText("① Nf3  +0.42");
            second.setText("② O-O-O  +0.31");
            android.widget.TextView orientation = root.findViewById(R.id.ar_orientation);
            orientation.setText(R.string.ar_black_bottom);
            orientation.setVisibility(View.VISIBLE);
            root.measure(View.MeasureSpec.makeMeasureSpec(Math.min(w,h), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(Math.max(w,h), View.MeasureSpec.EXACTLY));
            root.layout(0, 0, Math.min(w,h), Math.max(w,h));
            assertTrue(overlay.getHeight() > 0);
            assertEquals(1, first.getLineCount());
            assertEquals(1, second.getLineCount());
            if ("yes".equals(InstrumentationRegistry.getArguments().getString("renderAr"))) {
                Bitmap preview = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
                root.draw(new Canvas(preview));
                try (java.io.FileOutputStream out = new java.io.FileOutputStream(
                        new java.io.File(context.getCacheDir(), "ar-layout.png"))) {
                    preview.compress(Bitmap.CompressFormat.PNG, 100, out);
                } catch (java.io.IOException e) { throw new AssertionError(e); }
            }
            overlay.layout(0, 0, 800, 800);
            overlay.track(new ArBoardGeometry(0, 0, 800, 800), false);
            overlay.show(java.util.Arrays.asList(new Move(12, 28, 0), new Move(11, 27, 0)));
            Bitmap image = Bitmap.createBitmap(800, 800, Bitmap.Config.ARGB_8888);
            overlay.draw(new Canvas(image));
            assertEquals(ArMoveOverlay.FIRST, image.getPixel(450, 550));
            assertEquals(ArMoveOverlay.SECOND, image.getPixel(350, 640));
        });
    }

    @Test public void renderedBoardInBothPerspectives() throws Exception {
        benchmark(false);
        benchmark(true);
    }

    private void benchmark(boolean preferGpu) throws Exception {
        Position start = TextIO.readFEN(TextIO.startPosFEN);
        long startMs = android.os.SystemClock.elapsedRealtime();
        try (ScannerInference scanner = new ScannerInference(DroidFishApp.getContext(), preferGpu)) {
            long setupMs = android.os.SystemClock.elapsedRealtime() - startMs;
            Bitmap image = Bitmap.createBitmap(800, 960, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(image);
            Paint paint = new Paint();
            for (boolean flipped : new boolean[]{false, true}) {
                canvas.drawColor(0xff303133);
                for (int sq = 0; sq < 64; sq++) {
                    int x = sq % 8, y = sq / 8;
                    int left = 80 + x * 80, top = 160 + y * 80;
                    paint.setColor(((x + y) & 1) == 0 ? 0xfff0d9b5 : 0xffb58863);
                    canvas.drawRect(left, top, left + 80, top + 80, paint);
                    int piece = start.getPiece(flipped ? 7 - x + 8 * y : x + 8 * (7 - y));
                    if (piece != 0)
                        canvas.drawBitmap(PieceSet.instance().getPieceBitmap(piece, 80), left, top, null);
                }
                long before = android.os.SystemClock.elapsedRealtime();
                ScannerInference.Result result = scanner.scanBoard(image, true);
                android.util.Log.i("ArBenchmark", scanner.backend() + " preferGpu=" + preferGpu
                        + " setupMs=" + setupMs + " flipped=" + flipped + " scanMs="
                        + (android.os.SystemClock.elapsedRealtime() - before));
                assertNotNull(result.fen, result.bounds);
                assertTrue(result.bounds.fits(800, 960));
                assertEquals(80, result.bounds.left, 20);
                assertEquals(160, result.bounds.top, 20);
                assertEquals(result.fen, flipped, result.flipped);
                assertEquals(TextIO.startPosFEN.split(" ")[0], result.fen.split(" ")[0]);
            }
        }
    }

    @Test public void stockfishReturnsTwoLegalMovesAndStops() throws Exception {
        LinkedBlockingQueue<List<Move>> finalResults = new LinkedBlockingQueue<>();
        try (ArEngineSession engine = new ArEngineSession((id, moves, scores, done) -> {
            assertEquals(moves.size(), scores.size());
            if (done) finalResults.offer(moves);
        })) {
            engine.warmUp();
            Position pos = TextIO.readFEN(TextIO.startPosFEN);
            for (int id = 1; id <= 2; id++) {
                List<Move> legal = MoveGen.instance.legalMoves(pos);
                engine.search(id, pos, legal);
                List<Move> pair = finalResults.poll(13, TimeUnit.SECONDS);
                assertNotNull(pair);
                assertEquals(2, pair.size());
                assertFalse(pair.get(0).equals(pair.get(1)));
                assertTrue(legal.containsAll(pair));
                pos.setWhiteMove(false);
            }
        }
    }

    @Test public void blankFramesDoNotInventABoard() {
        try (ScannerInference scanner = new ScannerInference(DroidFishApp.getContext())) {
            Bitmap blank = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888);
            assertNull(scanner.scanBoard(blank).bounds);
            ScannerInference.Result live = scanner.scanBoard(blank, true);
            assertTrue(live.fen.startsWith("8/8/8/8/8/8/8/8 "));
            ArBoardGeometry preview = live.bounds.inPreview(640, 480, 1280, 960);
            assertEquals(208, preview.left, .01);
            assertEquals(48, preview.top, .01);
            assertEquals(864, preview.width, .01);
        }
    }
}
