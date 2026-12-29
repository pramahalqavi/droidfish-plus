package org.petero.droidfish.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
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
import org.petero.droidfish.BatteryProfile;
import org.petero.droidfish.gamelogic.ArEngineSession;
import org.petero.droidfish.gamelogic.ArPosition;
import org.petero.droidfish.gamelogic.ChessParseError;
import org.petero.droidfish.gamelogic.Move;
import org.petero.droidfish.gamelogic.MoveGen;
import org.petero.droidfish.gamelogic.Position;
import org.petero.droidfish.gamelogic.TextIO;

import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;

public final class ArScanActivity extends AppCompatActivity implements ArCamera.Listener {
    private final ArScanSession state = new ArScanSession();
    private PreviewView preview;
    private ArMoveOverlay overlay;
    private TextView status;
    private View resultsPanel;
    private TextView[] rankedMoves;
    private boolean unsupportedCastle;
    private TextView orientation;
    private TextView warning;
    private CompoundButton turn, rotate, wc, bc;
    private ArCamera camera;
    private BatteryProfile profile;
    private boolean idle;
    private final Runnable pauseIdle = () -> {
        idle = true;
        stopCamera();
        message(R.string.ar_idle, v -> {
            idle = false;
            start();
        });
    };

    private void resetIdleTimer() {
        status.removeCallbacks(pauseIdle);
        if (profile.idleMs > 0)
            status.postDelayed(pauseIdle, profile.idleMs);
    }
    private ArEngineSession engine;
    private Position analyzedPosition;
    private final LinkedHashMap<String, Analysis> recent = new LinkedHashMap<>();

    private static final class Analysis {
        final List<Move> moves;
        final List<String> scores;

        Analysis(List<Move> moves, List<String> scores) {
            this.moves = moves;
            this.scores = scores;
        }
    }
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
        profile = BatteryProfile.from(android.preference.PreferenceManager
                .getDefaultSharedPreferences(this).getString(BatteryProfile.KEY, null));
        setContentView(R.layout.ar_scan);
        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {
            LinearLayout root = findViewById(R.id.ar_root);
            root.setOrientation(LinearLayout.HORIZONTAL);
            View header = findViewById(R.id.ar_header);
            root.removeView(header);
            LinearLayout panel = findViewById(R.id.ar_panel);
            panel.addView(header, 0);
            findViewById(R.id.ar_camera).setLayoutParams(new LinearLayout.LayoutParams(0, -1, 1));
            int width = Math.min(getResources().getDisplayMetrics().widthPixels / 2,
                    Math.round(350 * getResources().getDisplayMetrics().density));
            findViewById(R.id.ar_controls).setLayoutParams(new LinearLayout.LayoutParams(width, -1));
        }
        preview = findViewById(R.id.ar_preview);
        preview.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        overlay = findViewById(R.id.ar_overlay);
        status = findViewById(R.id.ar_status);
        resultsPanel = findViewById(R.id.ar_results);
        rankedMoves = new TextView[]{findViewById(R.id.ar_first), findViewById(R.id.ar_second)};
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
                else updateHint();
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
        if (idle || !resumed || camera != null || preview.getWidth() == 0 || preview.getHeight() == 0)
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
        camera = new ArCamera(this, preview, this, profile);
        resetIdleTimer();
        camera.start();
        if (engine == null) {
            engine = new ArEngineSession(this::results, profile);
            engine.warmUp();
        }
    }

    private void permissionDenied() {
        if (androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA))
            message(R.string.ar_permission, v -> permission.launch(Manifest.permission.CAMERA));
        else
            message(R.string.ar_settings, v -> startActivity(new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
    }

    private void message(int text, View.OnClickListener retry) {
        resultsPanel.setVisibility(View.GONE);
        status.setVisibility(View.VISIBLE);
        status.setTextColor(retry == null ? 0xffe6f1f4 : ArMoveOverlay.SECOND);
        status.setText(text);
        status.setOnClickListener(retry);
        status.setClickable(retry != null);
        updateHint();
    }

    private void updateHint() {
        warning.setTextColor(unsupportedCastle ? ArMoveOverlay.SECOND : 0xffb9ced6);
        if (unsupportedCastle) warning.setText(R.string.ar_no_rights);
        else if (resultsPanel.getVisibility() == View.VISIBLE) warning.setText(R.string.ar_eval_hint);
        else warning.setText(rotate.isChecked() ? R.string.ar_restore_hint : R.string.ar_orientation_hint);
    }

    @Override public void unavailable() {
        stopCamera();
        message(R.string.ar_camera_error, v -> start());
    }

    private void stopCamera() {
        status.removeCallbacks(pauseIdle);
        if (camera == null) return;
        camera.close();
        camera = null;
        lost();
        if (engine != null) {
            engine.close();
            engine = null;
        }
    }

    @Override protected void onPause() {
        resumed = false;
        stopCamera();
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
        unsupportedCastle = false;
        if (engine != null) engine.cancel();
    }

    @Override public void tracked(ArBoardGeometry board) {
        if (!state.stable()) return;
        resetIdleTimer();
        state.tracked(SystemClock.elapsedRealtime());
        geometry = board;
        overlay.track(board, state.flipped(rotate.isChecked()));
        status.removeCallbacks(timeout);
        status.postDelayed(timeout, ArScanSession.GAP_MS);
    }

    @Override public boolean frame(ScannerInference.Result result, ArBoardGeometry board, long elapsedMs) {
        if (board == null) {
            if (state.lostBoard()) lost();
            return false;
        }
        if (!state.frame(result.fen.split(" ", 2)[0], result.flipped,
                SystemClock.elapsedRealtime(), elapsedMs))
            return false;
        status.removeCallbacks(timeout);
        status.postDelayed(timeout, ArScanSession.timeoutMs(elapsedMs));
        geometry = board;
        overlay.track(board, result.flipped ^ rotate.isChecked());
        if (!state.stable()) {
            orientation.setVisibility(View.GONE);
            clear();
            message(R.string.ar_wait, null);
        } else {
            analyze();
        }
        if (state.hasPosition()) resetIdleTimer();
        return state.hasPosition();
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
        String fen = TextIO.toFEN(pos);
        int id = state.start(fen);
        if (id >= 0) clear();
        unsupportedCastle = (wc.isChecked() && !pos.a1Castle() && !pos.h1Castle())
                || (bc.isChecked() && !pos.a8Castle() && !pos.h8Castle());
        updateHint();
        if (id < 0) return;
        analyzedPosition = pos;
        Analysis cached = recent.get(fen);
        if (cached != null) {
            display(cached.moves, cached.scores);
            return;
        }
        List<Move> legal = MoveGen.instance.legalMoves(pos);
        if (legal.isEmpty()) {
            message(MoveGen.inCheck(pos) ? R.string.ar_mate : R.string.ar_stalemate, null);
        } else {
            message(R.string.ar_thinking, null);
            if (legal.size() == 1)
                display(legal, Collections.singletonList("…"));
            if (engine == null)
                engine = new ArEngineSession(this::results, profile);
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
            } else {
                if (done && moves.size() == 2) {
                    if (recent.size() >= 8) recent.remove(recent.keySet().iterator().next());
                    recent.put(TextIO.toFEN(analyzedPosition), new Analysis(moves, evaluations));
                }
                display(moves, evaluations);
            }
        });
    }

    private void display(List<Move> moves, List<String> evaluations) {
        overlay.show(moves);
        status.setVisibility(View.GONE);
        resultsPanel.setVisibility(View.VISIBLE);
        rankedMoves[1].setVisibility(moves.size() == 2 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < moves.size(); ++i) {
            String san = ArEngineSession.notation(analyzedPosition, moves.get(i));
            String score = evaluations.get(i);
            rankedMoves[i].setText((i == 0 ? "① " : "② ") + san + "  " + score);
            rankedMoves[i].setContentDescription(getString(R.string.ar_move_description, i + 1, san, score));
        }
        updateHint();
    }
}
