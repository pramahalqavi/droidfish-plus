package org.petero.droidfish.activities;

import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.SystemClock;
import android.util.Log;
import android.util.Size;
import android.util.Range;
import org.petero.droidfish.BatteryProfile;

import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.core.UseCaseGroup;
import androidx.camera.core.ViewPort;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One binding per preview layout. Only the inference thread touches the model. */
final class ArCamera implements AutoCloseable {
    interface Listener {
        void tracked(ArBoardGeometry board);
        boolean frame(ScannerInference.Result result, ArBoardGeometry board, long elapsedMs);
        void unavailable();
    }

    private final AppCompatActivity owner;
    private final PreviewView view;
    private final Listener listener;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private ProcessCameraProvider provider;
    private Preview preview;
    private ImageAnalysis analysis;
    private ScannerInference model;
    private volatile boolean closed;
    private long nextFrame;
    private final ArFrameTracker tracker;
    private final BatteryProfile profile;
    private int emptyFrames;
    private ScannerInference.Result previous;
    private volatile boolean tracking;

    ArCamera(AppCompatActivity owner, PreviewView view, Listener listener, BatteryProfile profile) {
        this.profile = profile;
        tracker = new ArFrameTracker(profile.refreshMs);
        this.owner = owner;
        this.view = view;
        this.listener = listener;
    }

    void start() {
        worker.execute(() -> {
            if (!closed) model = new ScannerInference(owner.getApplicationContext(), true);
        });
        com.google.common.util.concurrent.ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(owner);
        future.addListener(() -> {
            if (closed) return;
            try {
                provider = future.get();
                ViewPort viewport = view.getViewPort();
                if (viewport == null) {
                    listener.unavailable();
                    return;
                }
                int rotation = view.getDisplay().getRotation();
                Preview.Builder builder = new Preview.Builder().setTargetRotation(rotation);
                if (profile != BatteryProfile.PERFORMANCE)
                    builder.setTargetFrameRate(new Range<>(15, profile == BatteryProfile.SAVER ? 20 : 24));
                preview = builder.build();
                preview.setSurfaceProvider(view.getSurfaceProvider());
                analysis = new ImageAnalysis.Builder().setTargetRotation(rotation)
                        .setTargetResolution(new Size(960, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();
                analysis.setAnalyzer(worker, this::analyze);
                UseCaseGroup group = new UseCaseGroup.Builder().setViewPort(viewport)
                        .addUseCase(preview).addUseCase(analysis).build();
                provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, group);
            } catch (Exception e) {
                Log.e("ArCamera", "Camera binding failed", e);
                listener.unavailable();
            }
        }, ContextCompat.getMainExecutor(owner));
    }

    private void analyze(ImageProxy image) {
        try {
            long now = SystemClock.elapsedRealtime();
            if (closed || now < nextFrame) return;
            nextFrame = now + profile.trackingMs;
            Rect crop = image.getCropRect();
            int rotation = image.getImageInfo().getRotationDegrees();
            ImageProxy.PlaneProxy y = image.getPlanes()[0];
            ArFrameTracker.Plane plane = new ArFrameTracker.Plane(y.getBuffer().duplicate(),
                    y.getRowStride(), y.getPixelStride(), crop.left, crop.top,
                    crop.width(), crop.height(), rotation);
            int width = plane.width, height = plane.height;
            ArBoardGeometry match = tracking ? tracker.track(plane, now) : null;
            if (match != null) {
                owner.runOnUiThread(() -> {
                    if (!closed) listener.tracked(match.inPreview(width, height,
                            view.getWidth(), view.getHeight()));
                });
                return;
            }
            tracking = false;
            // Motion requests a fresh scan. It does not prove the position changed.
            nextFrame = now + 250;
            Bitmap raw = image.toBitmap();
            long converted = SystemClock.elapsedRealtime();
            ScannerInference.Result result;
            try {
                result = model.scanBoard(raw, true, crop, rotation);
            } finally {
                raw.recycle();
            }
            long finished = SystemClock.elapsedRealtime();
            boolean empty = result.bounds == null || result.fen.startsWith("8/8/8/8/8/8/8/8 ");
            emptyFrames = empty ? emptyFrames + 1 : 0;
            if (emptyFrames >= 3 && profile != BatteryProfile.PERFORMANCE)
                nextFrame = finished + (profile == BatteryProfile.SAVER ? 900 : 500);
            if (Log.isLoggable("ArCamera", Log.DEBUG))
                Log.d("ArCamera", "convert/scan ms=" + (converted - now) + "/" + (finished - converted));
            // Never let a cached frame count as a second recognition.
            boolean repeated = previous != null && previous.flipped == result.flipped
                    && previous.fen.equals(result.fen)
                    && result.bounds != null && result.bounds.fits(width, height);
            previous = result;
            if (repeated) tracker.remember(plane, result.bounds, finished);
            owner.runOnUiThread(() -> {
                if (closed) return;
                ArBoardGeometry b = result.bounds;
                if (empty) {
                    listener.frame(result, null, 0);
                    return;
                }
                boolean valid = listener.frame(result, b.inPreview(width, height, view.getWidth(), view.getHeight()),
                        SystemClock.elapsedRealtime() - now);
                tracking = repeated && valid;
            });
        } catch (RuntimeException e) {
            Log.e("ArCamera", "Frame failed", e);
            owner.runOnUiThread(() -> {
                if (!closed) listener.unavailable();
            });
        } finally {
            image.close();
        }
    }

    @Override public void close() {
        closed = true;
        if (analysis != null) {
            analysis.clearAnalyzer();
            provider.unbind(preview, analysis);
        }
        worker.execute(() -> {
            if (model != null) model.close();
        });
        worker.shutdown();
    }
}
