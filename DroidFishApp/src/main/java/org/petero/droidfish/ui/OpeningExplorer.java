package org.petero.droidfish.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.petero.droidfish.R;

import java.text.NumberFormat;

public final class OpeningExplorer {
    public interface Play { void move(String uci); }

    private final Activity activity;
    private final Play play;
    private final MastersClient client = new MastersClient();
    private final LinearLayout content;
    private final ScrollView scroll;
    private final AlertDialog dialog;
    private final String position;
    private final CharSequence caption;
    private final NumberFormat counts = NumberFormat.getIntegerInstance();

    public OpeningExplorer(Activity activity, String fen, CharSequence caption, Play play) {
        this.activity = activity;
        this.play = play;
        this.caption = caption;
        position = MastersClient.positionUrl(fen);
        scroll = new ScrollView(activity);
        content = column();
        content.setPadding(dp(16), dp(8), dp(16), dp(8));
        scroll.addView(content);
        dialog = new MaterialAlertDialogBuilder(activity).setTitle(R.string.explore_title)
                .setView(scroll)
                .setPositiveButton(android.R.string.ok, null).create();
        dialog.setOnDismissListener(d -> client.cancel());
    }

    public void show() {
        if (dialog.isShowing()) return;
        dialog.show();
        load(position);
    }

    public void dismiss() { dialog.dismiss(); }

    private int dp(int n) { return Math.round(n * activity.getResources().getDisplayMetrics().density); }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private TextView text(CharSequence value, int size, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(ContextCompat.getColor(activity,
                bold ? R.color.md_theme_onSurface : R.color.md_theme_onSurfaceVariant));
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(0, dp(4), 0, dp(4));
        return view;
    }

    private void note(int label) { content.addView(text(activity.getString(label), 13, false)); }

    private void button(int label, Runnable action) {
        MaterialButton button = new MaterialButton(activity);
        button.setText(label);
        button.setOnClickListener(v -> action.run());
        content.addView(button);
    }

    private void resetContent() {
        content.removeAllViews();
        scroll.scrollTo(0, 0);
        content.addView(text(caption, 14, false));
    }

    private void load(String url) {
        resetContent();
        note(R.string.explore_loading);
        client.fetch(url, (body, error) -> {
            if (activity.isFinishing() || activity.isDestroyed() || !dialog.isShowing()) return;
            resetContent();
            if (error != 0) {
                note(error);
                if (error == R.string.explore_auth) authenticate(url);
                else button(R.string.explore_retry, () -> load(url));
            } else if (url.equals(position)) {
                try {
                    render(new JSONObject(body));
                } catch (JSONException | IllegalArgumentException e) {
                    resetContent();
                    note(R.string.explore_failed);
                    button(R.string.explore_retry, () -> load(url));
                }
            } else {
                TextView pgn = text(body, 15, false);
                pgn.setTextIsSelectable(true);
                content.addView(pgn);
            }
            if (!url.equals(position)) button(R.string.explore_title, () -> load(position));
        });
    }

    private void authenticate(String url) {
        button(R.string.explore_create, () -> {
            Intent browser = new Intent(Intent.ACTION_VIEW, Uri.parse("https://lichess.org/account/oauth/token/create"));
            try {
                activity.startActivity(browser);
            } catch (android.content.ActivityNotFoundException e) {
                note(R.string.explore_failed);
            }
        });
        EditText input = new EditText(activity);
        input.setHint(R.string.explore_token);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setSaveEnabled(false);
        content.addView(input);
        button(R.string.explore_connect, () -> {
            String token = input.getText().toString().trim();
            if (!token.matches("[a-zA-Z0-9_-]+")) {
                input.setError(activity.getString(R.string.explore_token));
                return;
            }
            client.authenticate(token);
            input.setText("");
            load(url);
        });
    }

    private static MasterResults scores(JSONObject data) throws JSONException {
        return new MasterResults(data.getLong("white"), data.getLong("draws"), data.getLong("black"));
    }

    void render(JSONObject data) throws JSONException {
        MasterResults total = scores(data);
        content.addView(text(activity.getString(R.string.explore_source) + "  \u00b7  " +
                activity.getString(R.string.explore_summary, total.total), 16, true));
        if (total.total == 0) {
            note(R.string.explore_none);
            return;
        }
        note(R.string.explore_legend);
        content.addView(distribution(total));
        JSONArray moves = data.getJSONArray("moves");
        if (moves.length() > 0) {
            note(R.string.explore_hint);
            LinearLayout headings = new LinearLayout(activity);
            headings.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            headings.addView(text(activity.getString(R.string.explore_move), 13, false), dp(54), -2);
            headings.addView(text(activity.getString(R.string.explore_games), 13, false), dp(72), -2);
            TextView outcomes = text(activity.getString(R.string.explore_outcomes), 13, false);
            outcomes.setGravity(Gravity.CENTER);
            headings.addView(outcomes, new LinearLayout.LayoutParams(0, -2, 1));
            content.addView(headings);
        }
        for (int i = 0; i < moves.length(); i++) {
            JSONObject move = moves.getJSONObject(i);
            MasterResults results = scores(move);
            if (results.total == 0) continue;
            String uci = move.getString("uci");
            LinearLayout row = new LinearLayout(activity);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(text(move.getString("san"), 15, true), dp(54), -2);
            row.addView(text(counts.format(results.total), 13, false), dp(72), -2);
            row.addView(distribution(results), new LinearLayout.LayoutParams(0, -2, 1));
            action(row, () -> {
                dismiss();
                play.move(uci);
            });
        }
        JSONArray games = data.optJSONArray("topGames");
        if (games == null || games.length() == 0) return;
        content.addView(text(activity.getString(R.string.explore_examples), 17, true));
        note(R.string.explore_example_hint);
        for (int i = 0; i < games.length(); i++) {
            JSONObject game = games.getJSONObject(i);
            String id = game.optString("id");
            if (!id.matches("[a-zA-Z0-9]{8}")) continue;
            String winner = game.optString("winner");
            String score = "white".equals(winner) ? "1-0" : "black".equals(winner) ? "0-1" : "½-½";
            String label = game.getJSONObject("white").getString("name") + "  –  " +
                    game.getJSONObject("black").getString("name") + "\n" + game.optString("month", game.optString("year")) + "    " + score;
            action(text(label, 14, true), () -> load(MastersClient.gameUrl(id)));
        }
    }

    private void action(View row, Runnable click) {
        row.setMinimumHeight(dp(52));
        row.setPadding(0, dp(6), 0, dp(6));
        android.util.TypedValue background = new android.util.TypedValue();
        activity.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, background, true);
        row.setBackgroundResource(background.resourceId);
        row.setOnClickListener(v -> click.run());
        row.setFocusable(true);
        content.addView(row);
    }

    private View distribution(MasterResults scores) {
        LinearLayout group = column();
        group.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        View bar = new View(activity) {
            final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas) {
                float white = getWidth() * (float)scores.white / scores.total;
                float black = getWidth() * (float)(scores.white + scores.draws) / scores.total;
                paint.setColor(0xfff1f3f5);
                canvas.drawRect(0, 0, white, getHeight(), paint);
                paint.setColor(0xff909cab);
                canvas.drawRect(white, 0, black, getHeight(), paint);
                paint.setColor(0xff18242e);
                canvas.drawRect(black, 0, getWidth(), getHeight(), paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(1));
                paint.setColor(0x88808b98);
                canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
                paint.setStyle(Paint.Style.FILL);
            }
        };
        group.addView(bar, -1, dp(12));
        String w = scores.percent(scores.white), d = scores.percent(scores.draws), b = scores.percent(scores.black);
        TextView numbers = text(w + "  /  " + d + "  /  " + b, 12, false);
        numbers.setContentDescription(activity.getString(R.string.explore_results, w, d, b));
        numbers.setGravity(Gravity.CENTER);
        group.addView(numbers);
        return group;
    }
}
