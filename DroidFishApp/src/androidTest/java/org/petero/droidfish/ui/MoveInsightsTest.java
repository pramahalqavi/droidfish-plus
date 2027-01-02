package org.petero.droidfish.ui;

import android.app.Instrumentation;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import android.preference.PreferenceManager;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.petero.droidfish.ChessBoardPlay;
import org.petero.droidfish.DroidFish;
import org.petero.droidfish.GameMode;
import org.petero.droidfish.R;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

public class MoveInsightsTest {
    /** Use -e disposableGame yes on a disposable emulator. This imports a sample game. */
    @Test public void coachFollowsSelectedMove() {
        assumeTrue("yes".equals(InstrumentationRegistry.getArguments().getString("disposableGame")));
        Instrumentation runner = InstrumentationRegistry.getInstrumentation();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(runner.getTargetContext());
        prefs.edit().putString("gameMode", Integer.toString(GameMode.ANALYSIS))
                .putBoolean("coachExpanded", false).putBoolean("coachHighlights", true)
                .putBoolean("blindMode", false).apply();
        Intent sample = new Intent(runner.getTargetContext(), DroidFish.class)
                .setAction(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "1. e4 e5 2. Nf3 Nc6 3. Bb5 a6 *")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        DroidFish activity = (DroidFish)runner.startActivitySync(sample);
        try {
            runner.runOnMainSync(() -> {
                View title = activity.findViewById(R.id.coach_title);
                ChessBoardPlay board = activity.findViewById(R.id.chessboard);
                View engine = activity.findViewById(R.id.scrollViewBot);
                LinearLayout rows = activity.findViewById(R.id.coach_reasons);
                activity.findViewById(R.id.home_first).performClick();
                assertEquals(View.VISIBLE, engine.getVisibility());
                View pause = activity.findViewById(R.id.home_pause);
                if (activity.getString(R.string.home_pause).contentEquals(pause.getContentDescription()))
                    pause.performClick();
                title.performClick();
                assertFalse(activity.findViewById(R.id.coach_prev).isEnabled());
                assertEquals(View.GONE, engine.getVisibility());
                for (int i = 0; i < 3; i++) activity.findViewById(R.id.coach_next).performClick();
                assertEquals(3, rows.getChildCount());
                assertEquals(activity.getString(R.string.home_resume), pause.getContentDescription().toString());
                assertTrue(((TextView)rows.getChildAt(0)).getText().toString().contains("e5"));
                assertTrue(((TextView)rows.getChildAt(2)).getText().toString().contains("g1"));
                long key = board.pos.zobristHash();
                rows.getChildAt(1).performClick();
                assertTrue(rows.getChildAt(1).isSelected());
                TextView toggle = activity.findViewById(R.id.coach_toggle);
                toggle.performClick();
                assertEquals(activity.getString(R.string.coach_show), toggle.getText().toString());
                board.setFlipped(!board.flipped);
                toggle.performClick();
                assertEquals(key, board.pos.zobristHash());
                activity.findViewById(R.id.coach_next).performClick();
                assertTrue(rows.getChildAt(0).isSelected());
                assertTrue(((TextView)rows.getChildAt(0)).getText().toString().contains("e5"));
                activity.findViewById(R.id.coach_prev).performClick();
                assertEquals(key, board.pos.zobristHash());
                activity.findViewById(R.id.history_toggle).performClick();
                assertEquals(View.GONE, activity.findViewById(R.id.coach).getVisibility());
                activity.findViewById(R.id.history_toggle).performClick();
                assertEquals(View.VISIBLE, activity.findViewById(R.id.coach).getVisibility());
                activity.findViewById(R.id.home_last).performClick();
                assertFalse(activity.findViewById(R.id.coach_next).isEnabled());
                for (int i = 0; i < 3; i++) activity.findViewById(R.id.coach_prev).performClick();
                title.performClick();
                assertEquals(View.VISIBLE, engine.getVisibility());
                assertEquals(View.VISIBLE, activity.findViewById(R.id.modeItem).getVisibility());
                assertEquals(key, board.pos.zobristHash());
            });
        } finally {
            runner.runOnMainSync(activity::finish);
        }
    }
}
