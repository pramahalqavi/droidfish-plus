package org.petero.droidfish.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import org.petero.droidfish.R;
import org.petero.droidfish.gamelogic.ArEngineSession;
import org.petero.droidfish.gamelogic.ArPosition;
import org.petero.droidfish.gamelogic.ChessParseError;
import org.petero.droidfish.gamelogic.Move;
import org.petero.droidfish.gamelogic.MoveGen;
import org.petero.droidfish.gamelogic.Position;
import org.petero.droidfish.gamelogic.TextIO;

import java.util.Collections;
import java.util.List;

public final class ArScanActivity extends AppCompatActivity implements ArCamera.Listener {
    private final ArScanSession state = new ArScanSession();
    private PreviewView preview;
    private ArMoveOverlay overlay;
    private TextView status;
    private TextView orientation;
    private TextView warning;
    private CompoundButton turn, rotate, wc, bc;
    private ArCamera camera;
    private ArEngineSession engine;
    private Position analyzedPosition;
    private ArBoardGeometry geometry;
    private boolean resumed, requested;
    private final Runnable timeout = this::lost;
    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) start();
                else permissionDenied();
            });

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.ar_scan);
        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {
            LinearLayout root = findViewById(R.id.ar_root);
            root.setOrientation(LinearLayout.HORIZONTAL);
            findViewById(R.id.ar_camera).setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1));
            int width = Math.min(getResources().getDisplayMetrics().widthPixels / 2,
                    Math.round(350 * getResources().getDisplayMetrics().density));
            findViewById(R.id.ar_controls).setLayoutParams(new LinearLayout.LayoutParams(width, -1));
        }
        preview = findViewById(R.id.ar_preview);
        preview.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        overlay = findViewById(R.id.ar_overlay);
        status = findViewById(R.id.ar_status);
        orientation = findViewById(R.id.ar_orientation);
        warning = findViewById(R.id.ar_warning);
        turn = findViewById(R.id.ar_turn);
        rotate = findViewById(R.id.ar_flip);
        wc = findViewById(R.id.ar_wc);
        bc = findViewById(R.id.ar_bc);
        findViewById(R.id.ar_back).setOnClickListener(v -> finish());
        for (CompoundButton control : new CompoundButton[]{turn, rotate, wc, bc})
            control.setOnCheckedChangeListener((v, checked) -> {
                if (state.stable()) analyze();
            });
        preview.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) {
                stopCamera();
                start();
            }
        });
        requested = saved != null && saved.getBoolean("requested");
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("requested", requested);
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        preview.post(this::start);
    }

    private void start() {
        if (!resumed || camera != null || preview.getWidth() == 0 || preview.getHeight() == 0)
            return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            if (!requested) {
                requested = true;
                permission.launch(Manifest.permission.CAMERA);
            } else permissionDenied();
            return;
        }
        message(R.string.ar_align, null);
        camera = new ArCamera(this, preview, this);
        camera.start();
    }

    private void permissionDenied() {
        if (androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA))
            message(R.string.ar_permission, v -> permission.launch(Manifest.permission.CAMERA));
        else
            message(R.string.ar_settings, v -> startActivity(new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
    }

    private void message(int text, View.OnClickListener retry) {
        status.setText(text);
        status.setOnClickListener(retry);
        status.setClickable(retry != null);
    }

    @Override public void unavailable() {
        stopCamera();
        message(R.string.ar_camera_error, v -> start());
    }

    private void stopCamera() {
        if (camera == null) return;
        camera.close();
        camera = null;
        lost();
    }

    @Override protected void onPause() {
        resumed = false;
        stopCamera();
        if (engine != null) {
            engine.close();
            engine = null;
        }
        super.onPause();
    }

    private void lost() {
        status.removeCallbacks(timeout);
        state.reset();
        overlay.track(null, false);
        orientation.setVisibility(View.GONE);
        clear();
        message(R.string.ar_align, null);
    }

    private void clear() {
        overlay.show(Collections.emptyList());
        warning.setText(R.string.ar_orientation_hint);
        if (engine != null) engine.cancel();
    }

    @Override public void frame(ScannerInference.Result result, ArBoardGeometry board, long elapsedMs) {
        if (board == null) {
            lost();
            return;
        }
        status.removeCallbacks(timeout);
        status.postDelayed(timeout, ArScanSession.timeoutMs(elapsedMs));
        geometry = board;
        overlay.track(board, result.flipped ^ rotate.isChecked());
        state.frame(result.fen.split(" ", 2)[0], result.flipped, SystemClock.elapsedRealtime(), elapsedMs);
        if (!state.stable()) {
            orientation.setVisibility(View.GONE);
            clear();
            message(R.string.ar_wait, null);
        } else {
            analyze();
        }
    }

    private void analyze() {
        boolean flip = rotate.isChecked();
        boolean blackAtBottom = state.flipped(flip);
        overlay.track(geometry, blackAtBottom);
        orientation.setText(blackAtBottom ? R.string.ar_black_bottom : R.string.ar_white_bottom);
        orientation.setVisibility(View.VISIBLE);
        Position pos;
        try {
            pos = ArPosition.parse(state.placement(flip), turn.isChecked(), wc.isChecked(), bc.isChecked());
        } catch (ChessParseError e) {
            state.invalidate();
            clear();
            message(R.string.ar_invalid, null);
            return;
        }
        int id = state.start(TextIO.toFEN(pos));
        if (id >= 0) clear();
        boolean unsupported = (wc.isChecked() && !pos.a1Castle() && !pos.h1Castle())
                || (bc.isChecked() && !pos.a8Castle() && !pos.h8Castle());
        warning.setText(unsupported ? R.string.ar_no_rights : R.string.ar_orientation_hint);
        if (id < 0) return;
        analyzedPosition = pos;
        List<Move> legal = MoveGen.instance.legalMoves(pos);
        if (legal.isEmpty()) {
            message(MoveGen.inCheck(pos) ? R.string.ar_mate : R.string.ar_stalemate, null);
        } else {
            message(R.string.ar_thinking, null);
            if (legal.size() == 1)
                display(legal, Collections.singletonList("…"));
            if (engine == null)
                engine = new ArEngineSession(this::results);
            engine.search(id, pos, legal);
        }
    }

    private void results(int id, List<Move> moves, List<String> evaluations, boolean done) {
        runOnUiThread(() -> {
            if (!resumed || !state.current(id)) return;
            if (moves.isEmpty()) {
                overlay.show(Collections.emptyList());
                message(R.string.ar_engine_error, v -> {
                    engine.close();
                    engine = null;
                    state.invalidate();
                    analyze();
                });
            } else display(moves, evaluations);
        });
    }

    private void display(List<Move> moves, List<String> evaluations) {
        overlay.show(moves);
        SpannableStringBuilder text = new SpannableStringBuilder();
        for (int i = 0; i < moves.size(); ++i) {
            if (i > 0) text.append("      ");
            int start = text.length();
            text.append(i == 0 ? "① " : "② ")
                    .append(ArEngineSession.notation(analyzedPosition, moves.get(i)))
                    .append("  ").append(evaluations.get(i));
            text.setSpan(new ForegroundColorSpan(i == 0 ? ArMoveOverlay.FIRST : ArMoveOverlay.SECOND),
                    start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        status.setText(text);
    }
}
