package org.petero.droidfish.activities;

import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.os.SystemClock;
import android.util.Log;
import android.util.Size;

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
        void frame(ScannerInference.Result result, ArBoardGeometry board, long elapsedMs);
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

    ArCamera(AppCompatActivity owner, PreviewView view, Listener listener) {
        this.owner = owner;
        this.view = view;
        this.listener = listener;
    }

    void start() {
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
                preview = new Preview.Builder().setTargetRotation(rotation).build();
                preview.setSurfaceProvider(view.getSurfaceProvider());
                analysis = new ImageAnalysis.Builder().setTargetRotation(rotation)
                        .setTargetResolution(new Size(1280, 960))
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

    static Bitmap uprightCrop(Bitmap raw, Rect crop, int rotationDegrees) {
        Matrix rotate = new Matrix();
        rotate.setRotate(rotationDegrees);
        return Bitmap.createBitmap(raw, crop.left, crop.top, crop.width(), crop.height(), rotate, false);
    }

    private void analyze(ImageProxy image) {
        try {
            long now = SystemClock.elapsedRealtime();
            if (closed || now < nextFrame) return;
            nextFrame = now + 250;
            if (model == null) model = new ScannerInference(owner.getApplicationContext());
            Rect crop = image.getCropRect();
            Bitmap raw = image.toBitmap();
            Bitmap upright = uprightCrop(raw, crop, image.getImageInfo().getRotationDegrees());
            if (raw != upright) raw.recycle();
            int width = upright.getWidth(), height = upright.getHeight();
            ScannerInference.Result result;
            try {
                result = model.scanBoard(upright, true);
            } finally {
                upright.recycle();
            }
            owner.runOnUiThread(() -> {
                if (closed) return;
                ArBoardGeometry b = result.bounds;
                if (b == null || result.fen.startsWith("8/8/8/8/8/8/8/8 ")) {
                    listener.frame(result, null, 0);
                    return;
                }
                listener.frame(result, b.inPreview(width, height, view.getWidth(), view.getHeight()),
                        SystemClock.elapsedRealtime() - now);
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
