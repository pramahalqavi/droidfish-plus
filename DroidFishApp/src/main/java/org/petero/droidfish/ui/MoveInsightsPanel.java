package org.petero.droidfish.ui;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.view.ViewGroup;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import org.petero.droidfish.ChessBoardPlay;
import org.petero.droidfish.R;
import org.petero.droidfish.gamelogic.DroidChessController;
import org.petero.droidfish.gamelogic.GameTree;
import org.petero.droidfish.gamelogic.MoveInsight;
import org.petero.droidfish.gamelogic.MoveInsightAnalyzer;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class MoveInsightsPanel {
    private final SharedPreferences settings;
    private final ChessBoardPlay board;
    private final ScrollView panel;
    private final View shortcut;
    private final BottomSheetDialog sheet;
    private final LinearLayout reasons;
    private final View engine, footer, prev, next, undo, redo, mode;
    private final TextView title, toggle;
    private boolean expanded, highlights;
    private int selected;
    private GameTree.Node node;
    private List<MoveInsight> facts = Collections.emptyList();
    private boolean computed;

    public MoveInsightsPanel(Activity activity, SharedPreferences settings, ChessBoardPlay board,
                             int selection, Runnable refresh) {
        this.settings = settings;
        this.board = board;
        selected = selection;
        shortcut = activity.findViewById(R.id.coach_shortcut);
        Configuration config = activity.getResources().getConfiguration();
        boolean compact = config.screenHeightDp < (config.orientation == Configuration.ORIENTATION_PORTRAIT ? 640 : 350);
        if (compact) {
            sheet = new BottomSheetDialog(activity);
            LinearLayout layout = new LinearLayout(activity);
            layout.setOrientation(LinearLayout.VERTICAL);
            panel = (ScrollView)activity.getLayoutInflater().inflate(R.layout.move_insights, layout, false);
            footer = activity.getLayoutInflater().inflate(R.layout.coach_footer, layout, false);
            int height = Math.round(activity.getResources().getDisplayMetrics().density *
                    Math.min(204, config.screenHeightDp * .34f));
            layout.addView(panel, ViewGroup.LayoutParams.MATCH_PARENT, height);
            layout.addView(footer, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sheet.setContentView(layout);
            sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
            sheet.getWindow().setDimAmount(0f);
            sheet.setOnCancelListener(d -> {
                if (expanded && !activity.isFinishing()) {
                    expanded = false;
                    settings.edit().putBoolean("coachExpanded", false).apply();
                    refresh.run();
                }
            });
        } else {
            sheet = null;
            panel = activity.findViewById(R.id.coach);
            footer = activity.findViewById(R.id.coach_footer);
        }
        engine = activity.findViewById(R.id.scrollViewBot);
        title = panel.findViewById(R.id.coach_title);
        reasons = panel.findViewById(R.id.coach_reasons);
        undo = activity.findViewById(R.id.undoItem);
        redo = activity.findViewById(R.id.redoItem);
        mode = activity.findViewById(R.id.modeItem);
        toggle = footer.findViewById(R.id.coach_toggle);
        prev = footer.findViewById(R.id.coach_prev);
        next = footer.findViewById(R.id.coach_next);
        expanded = settings.getBoolean("coachExpanded", false);
        highlights = settings.getBoolean("coachHighlights", true);
        title.setOnClickListener(v -> {
            expanded = !expanded;
            settings.edit().putBoolean("coachExpanded", expanded).apply();
            refresh.run();
        });
        shortcut.setOnClickListener(v -> title.performClick());
        toggle.setOnClickListener(v -> showHighlights(!highlights));
        prev.setOnClickListener(v -> undo.performClick());
        next.setOnClickListener(v -> redo.performClick());
        prev.setOnLongClickListener(v -> undo.performLongClick());
        next.setOnLongClickListener(v -> redo.performLongClick());
        title.setOnLongClickListener(v -> mode.performClick());
    }

    public void release() {
        if (sheet != null) {
            sheet.setOnCancelListener(null);
            sheet.dismiss();
        }
    }

    public int selection() { return selected; }

    public void bind(DroidChessController ctrl, boolean visible, CharSequence san, boolean canRedo) {
        if (ctrl == null || ctrl.getGame() == null || ctrl.getGame().tree == null) visible = false;
        panel.setVisibility(visible ? View.VISIBLE : View.GONE);
        boolean open = visible && expanded;
        shortcut.setVisibility(sheet != null && visible ? View.VISIBLE : View.GONE);
        boolean inline = open && sheet == null;
        if (sheet != null && !open && sheet.isShowing()) {
            // A temporary mode change must not overwrite the expansion preference.
            sheet.dismiss();
        }
        engine.setVisibility(inline ? View.GONE : View.VISIBLE);
        board.setCoachExpanded(open, visible);
        footer.setVisibility(open ? View.VISIBLE : View.GONE);
        undo.setVisibility(inline ? View.GONE : View.VISIBLE);
        redo.setVisibility(undo.getVisibility());
        mode.setVisibility(undo.getVisibility());
        if (!visible) {
            if (node != null && ctrl != null && ctrl.getGame() != null &&
                    ctrl.getGame().tree != null && ctrl.getGame().tree.currentNode != node) {
                node = null;
                computed = false;
                selected = 0;
                facts = Collections.emptyList();
            }
            board.setInsight(null);
            return;
        }
        GameTree.Node current = ctrl.getGame().tree.currentNode;
        boolean changed = node != current;
        if (changed) {
            if (node != null) selected = 0;
            node = current;
            computed = false;
            facts = Collections.emptyList();
            panel.scrollTo(0, 0);
        }
        boolean hasMove = current != null && current.move != null && current.move.from != current.move.to;
        String caption = hasMove ? title.getResources().getString(R.string.coach_title, san)
                : title.getResources().getString(R.string.coach_title_empty);
        title.setText(caption + (open ? "   \u25b4" : "   \u25be"));
        title.setContentDescription(title.getResources().getString(
                open ? R.string.coach_collapse : R.string.coach_expand, caption));
        reasons.setVisibility(open ? View.VISIBLE : View.GONE);
        if (!open) {
            board.setInsight(null);
            return;
        }
        prev.setEnabled(hasMove);
        next.setEnabled(canRedo);
        if (!computed) {
            facts = MoveInsightAnalyzer.analyze(ctrl.insightInput());
            computed = true;
            selected = Math.max(0, Math.min(selected, facts.size() - 1));
            buildRows();
        }
        updateSelection();
        if (sheet != null && !sheet.isShowing()) sheet.show();
    }

    private void buildRows() {
        reasons.removeAllViews();
        int dp = Math.round(8 * panel.getResources().getDisplayMetrics().density);
        for (int i = 0; i < Math.max(1, facts.size()); i++) {
            TextView row = new TextView(panel.getContext());
            row.setPaddingRelative(dp, dp / 2, dp, dp / 2);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinHeight(6 * dp);
            row.setTextSize(15);
            row.setBackgroundResource(R.drawable.coach_row);
            if (facts.isEmpty()) {
                row.setText(R.string.coach_start);
            } else {
                int index = i;
                String description = MoveInsightFormatter.describe(row.getContext(), facts.get(i));
                android.text.SpannableString line = new android.text.SpannableString(
                        String.format(Locale.getDefault(), "%02d    %s", i + 1, description));
                line.setSpan(new android.text.style.LeadingMarginSpan.Standard(0,
                        Math.round(row.getPaint().measureText(line.toString(), 0, 6))),
                        0, line.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                row.setText(line);
                row.setOnClickListener(v -> {
                    selected = index;
                    showHighlights(true);
                });
                row.setFocusable(true);
            }
            reasons.addView(row, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
    }

    private void showHighlights(boolean show) {
        if (highlights != show) settings.edit().putBoolean("coachHighlights", show).apply();
        highlights = show;
        updateSelection();
    }

    private void updateSelection() {
        for (int i = 0; i < reasons.getChildCount(); i++) {
            TextView row = (TextView) reasons.getChildAt(i);
            boolean active = !facts.isEmpty() && selected == i;
            row.setSelected(active);
            row.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
            row.setTextColor(ContextCompat.getColor(row.getContext(), active
                    ? R.color.md_theme_onSecondaryContainer : R.color.md_theme_onSurface));
        }
        toggle.setEnabled(!facts.isEmpty());
        toggle.setText(highlights ? R.string.coach_hide : R.string.coach_show);
        board.setInsight(highlights && !facts.isEmpty() ? facts.get(selected) : null);
    }
}
