package org.petero.droidfish.gamelogic;

import org.petero.droidfish.EngineOptions;
import org.petero.droidfish.BatteryProfile;
import org.petero.droidfish.engine.DroidComputerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Serializes UCI commands separately from camera inference and the engine monitor. */
public final class ArEngineSession implements SearchListener, AutoCloseable {
    public interface Listener {
        void results(int id, List<Move> moves, List<String> evaluations, boolean finished);
    }

    private final ScheduledThreadPoolExecutor worker = new ScheduledThreadPoolExecutor(1);
    private final Listener listener;
    private final BatteryProfile profile;
    private DroidComputerPlayer player;
    private volatile int active = -1;
    private List<Move> legal;
    private List<Move> best;
    private List<String> evaluations;
    private boolean started;
    private boolean closed;

    public ArEngineSession(Listener listener) {
        this(listener, BatteryProfile.BALANCED);
    }

    public ArEngineSession(Listener listener, BatteryProfile profile) {
        this.profile = profile;
        this.listener = listener;
        worker.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
    }

    private synchronized void post(Runnable task) {
        if (!closed)
            worker.execute(task);
    }

    private void ensurePlayer() {
        if (player != null) return;
        player = new DroidComputerPlayer(this);
        EngineOptions options = new EngineOptions();
        options.hashMB = 16;
        options.rootProbe = false;
        player.setEngineOptions(options);
    }

    public void warmUp() {
        post(() -> {
            try {
                ensurePlayer();
                player.queueStartEngine(-1, "stockfish");
            } catch (RuntimeException e) {
                if (player != null) player.shutdownEngine();
                player = null;
            }
        });
    }

    public void search(int id, Position position, List<Move> moves) {
        post(() -> {
            active = id;
            legal = moves;
            best = new ArrayList<>();
            evaluations = new ArrayList<>();
            started = false;
            try {
                ensurePlayer();
                DroidComputerPlayer.SearchRequest request = DroidComputerPlayer.SearchRequest.analyzeRequest(
                        id, new Position(position), new ArrayList<>(), new Position(position),
                        false, "stockfish", 2);
                request.profile = profile;
                request.liveScan = true;
                player.queueAnalyzeRequest(request);
                deadline(id, 10);
            } catch (RuntimeException e) {
                finish(id);
            }
        });
    }

    private synchronized void deadline(int id, int seconds) {
        if (!closed)
            worker.schedule(() -> finish(id), seconds, TimeUnit.SECONDS);
    }

    public void cancel() {
        post(() -> {
            active = -1;
            if (player != null)
                player.stopSearch();
        });
    }

    private void finish(int id) {
        if (id < 0 || active != id)
            return;
        active = -1;
        if (player != null)
            player.stopSearch();
        listener.results(id, best, evaluations, true);
    }

    /** Stockfish reports the score for the player to move. Always display White's view. */
    static String evaluation(PvInfo line, boolean whiteMove) {
        int score = whiteMove ? line.score : -line.score;
        if (line.isMate)
            return (score < 0 ? "-M" : "+M") + Math.abs(score);
        return score == 0 ? "0.00" : String.format(Locale.US, "%+.2f", score / 100.0);
    }

    public static String notation(Position position, Move move) {
        String san = TextIO.moveToString(position, move, false, false);
        if (move.promoteTo != Piece.EMPTY)
            san = san.replaceFirst("([QRBN])([+#]?)$", "=$1$2");
        return san;
    }

    static List<Move> candidates(List<PvInfo> lines) {
        List<Move> result = new ArrayList<>(2);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            PvInfo line = lines.get(i);
            if (line == null || line.pv == null || line.pv.isEmpty()
                    || line.depth != lines.get(0).depth)
                break;
            Move move = line.pv.get(0);
            if (!result.contains(move))
                result.add(new Move(move));
        }
        return result;
    }

    @Override public void notifyPV(int id, Position pos, ArrayList<PvInfo> lines, Move ponder) {
        if (id != active)
            return;
        List<Move> snapshot = candidates(lines);
        List<String> scores = new ArrayList<>(snapshot.size());
        for (int i = 0; i < snapshot.size(); i++)
            scores.add(evaluation(lines.get(i), pos.whiteMove));
        post(() -> {
            if (id != active || snapshot.isEmpty() || !legal.containsAll(snapshot))
                return;
            if (!started) {
                started = true;
                deadline(id, profile.arSeconds);
            }
            if (snapshot.size() >= best.size() && (!best.equals(snapshot) || !evaluations.equals(scores))) {
                best = snapshot;
                evaluations = scores;
                if (best.size() == 2 || legal.size() == 1)
                    listener.results(id, best, evaluations, false);
            }
        });
    }

    @Override public void reportEngineError(String error) {
        int id = active;
        post(() -> finish(id));
    }

    @Override public synchronized void close() {
        if (closed)
            return;
        closed = true;
        worker.execute(() -> {
            active = -1;
            if (player != null)
                player.shutdownEngine();
        });
        worker.shutdown();
    }

    @Override public void notifyDepth(int id, int depth) {}
    @Override public void notifyCurrMove(int id, Position pos, Move move, int nr) {}
    @Override public void notifyStats(int id, long nodes, int nps, long hits, int hash, int ms, int depth) {}
    @Override public void notifyBookInfo(int id, String book, ArrayList<Move> moves, String eco, int dist) {}
    @Override public void notifySearchResult(int id, String cmd, Move ponder) {}
    @Override public void notifyEngineName(String name) {}
    @Override public void notifyEngineInitialized() {}
}
