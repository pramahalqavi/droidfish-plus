package org.petero.droidfish.ui;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.LruCache;

import org.petero.droidfish.R;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** One outstanding request at a time, with a small process-local cache. */
final class MastersClient {
    interface Callback { void receive(String body, int error); }
    private static final ExecutorService worker = Executors.newSingleThreadExecutor();
    private static final LruCache<String,String> cache = new LruCache<>(32);
    private static final String BASE = "https://explorer.lichess.org/masters";
    private static long retryAfter;
    private static volatile String token = "";
    private final Handler main = new Handler(Looper.getMainLooper());
    private Future<?> task;
    private int generation;

    static String positionUrl(String fen) {
        return Uri.parse(BASE).buildUpon().appendQueryParameter("fen", fen)
                .appendQueryParameter("moves", "256").appendQueryParameter("topGames", "15")
                .build().toString();
    }

    static String gameUrl(String id) {
        if (!id.matches("[a-zA-Z0-9]{8}")) throw new IllegalArgumentException();
        return BASE + "/pgn/" + id;
    }

    void authenticate(String value) { token = value; }

    void cancel() {
        generation++;
        if (task != null) task.cancel(true);
    }

    void fetch(String url, Callback callback) {
        cancel();
        int request = generation;
        task = worker.submit(() -> {
            String data = cache.get(url);
            int error = 0;
            if (data == null) {
                if (SystemClock.elapsedRealtime() < retryAfter) {
                    error = R.string.explore_limit;
                } else {
                    HttpURLConnection connection = null;
                    try {
                        connection = (HttpURLConnection)new URL(url).openConnection();
                        connection.setInstanceFollowRedirects(false);
                        connection.setConnectTimeout(8000);
                        connection.setReadTimeout(12000);
                        connection.setRequestProperty("User-Agent", "DroidFishPlus/1.90 (Android)");
                        String auth = token;
                        if (!auth.isEmpty()) connection.setRequestProperty("Authorization", "Bearer " + auth);
                        int status = connection.getResponseCode();
                        if (status == 200) {
                            try (BufferedReader input = new BufferedReader(new InputStreamReader(
                                    connection.getInputStream(), StandardCharsets.UTF_8))) {
                                char[] buffer = new char[4096];
                                StringBuilder body = new StringBuilder();
                                int n;
                                while ((n = input.read(buffer)) != -1) {
                                    if (body.length() + n > 1024 * 1024) throw new IOException();
                                    body.append(buffer, 0, n);
                                }
                                data = body.toString();
                                if (data.trim().startsWith(url.contains("/pgn/") ? "[" : "{"))
                                    cache.put(url, data);
                                else error = R.string.explore_failed;
                            }
                        } else if (status == 429) {
                            retryAfter = SystemClock.elapsedRealtime() + 60000;
                            error = R.string.explore_limit;
                        } else if (status == 401 || status == 403) {
                            error = R.string.explore_auth;
                        } else {
                            error = status == 400 ? R.string.explore_invalid : R.string.explore_failed;
                        }
                    } catch (IOException | SecurityException e) {
                        error = R.string.explore_failed;
                    } finally {
                        if (connection != null) connection.disconnect();
                    }
                }
            }
            String result = data;
            int message = error;
            main.post(() -> {
                if (generation == request) callback.receive(result, message);
            });
        });
    }
}
