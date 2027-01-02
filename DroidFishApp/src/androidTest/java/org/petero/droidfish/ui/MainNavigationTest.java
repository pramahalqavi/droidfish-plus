package org.petero.droidfish.ui;

import android.app.Instrumentation;
import android.content.Intent;
import android.content.Context;
import org.petero.droidfish.DroidFish;
import android.content.res.Configuration;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import org.petero.droidfish.PGNOptions;
import org.petero.droidfish.gamelogic.GameTree;
import androidx.test.platform.app.InstrumentationRegistry;
import com.google.android.material.navigation.NavigationBarView;
import org.junit.Test;
import org.petero.droidfish.DroidFishApp;
import org.petero.droidfish.R;
import static org.junit.Assert.*;

public class MainNavigationTest {
    @Test public void utilityTabsReturnToTheSameBoard() {
        Instrumentation runner = InstrumentationRegistry.getInstrumentation();
        Intent intent = new Intent(runner.getTargetContext(), DroidFish.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        DroidFish activity = (DroidFish) runner.startActivitySync(intent);
        try {
            runner.runOnMainSync(() -> {
                NavigationBarView tabs = activity.findViewById(R.id.main_tabs);
                int original = tabs.getSelectedItemId();
                View board = activity.findViewById(R.id.chessboard);
                View opening = activity.findViewById(R.id.opening_title);
                if (opening.getVisibility() == View.VISIBLE) {
                    assertTrue(opening.isClickable());
                    assertEquals(View.GONE, activity.findViewById(R.id.title_text).getVisibility());
                }
                View toggle = activity.findViewById(R.id.history_toggle);
                TextView current = activity.findViewById(R.id.modeItem);
                String before = current.getText().toString();
                toggle.performClick();
                assertEquals(View.VISIBLE, activity.findViewById(R.id.scrollView).getVisibility());
                toggle.performClick();
                assertEquals(View.VISIBLE, activity.findViewById(R.id.move_strip).getVisibility());
                assertEquals(before, current.getText().toString());
                for (int tab : new int[]{R.id.tab_scan, R.id.tab_file, R.id.tab_settings}) {
                    tabs.setSelectedItemId(tab);
                    tabs.setSelectedItemId(tab);
                    assertEquals(tab, tabs.getSelectedItemId());
                    if (tab == R.id.tab_file || tab == R.id.tab_scan) {
                        java.util.ArrayList<View> matches = new java.util.ArrayList<>();
                        activity.findViewById(R.id.home_content).findViewsWithText(matches,
                                activity.getString(R.string.home_ar), View.FIND_VIEWS_WITH_TEXT);
                        assertEquals(tab == R.id.tab_file ? 0 : 1, matches.size());
                    }
                    assertEquals(View.VISIBLE, activity.findViewById(R.id.home_scroll).getVisibility());
                    assertEquals(View.INVISIBLE, activity.findViewById(R.id.main).getVisibility());
                }
                activity.getOnBackPressedDispatcher().onBackPressed();
                assertEquals(original, tabs.getSelectedItemId());
                assertSame(board, activity.findViewById(R.id.chessboard));
                assertEquals(View.VISIBLE, activity.findViewById(R.id.main).getVisibility());
                if (original == R.id.tab_analysis) {
                    tabs.setSelectedItemId(R.id.tab_play);
                    assertEquals(View.VISIBLE, activity.findViewById(R.id.home_scroll).getVisibility());
                    tabs.setSelectedItemId(R.id.tab_analysis);
                    assertEquals(View.GONE, activity.findViewById(R.id.home_scroll).getVisibility());
                }
            });
        } finally {
            runner.runOnMainSync(activity::finish);
        }
    }

    @Test public void historyUsesTheSelectedBranchAndActualMoveNumber() throws Exception {
        PGNOptions options = new PGNOptions();
        options.imp.variations = true;
        GameTree tree = new GameTree(null);
        assertTrue(tree.readPGN("1. d4 d5 (1... Nf6) 2. c4 *", options));
        tree.goForward(0);
        tree.goForward(1);
        GameTree black = new GameTree(null);
        assertTrue(black.readPGN("[SetUp \"1\"]\n[FEN \"rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR b KQkq - 0 23\"]\n\n23... e5 *", options));
        black.goForward(0);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            Context context = new ContextThemeWrapper(DroidFishApp.getContext(), R.style.AppTheme);
            RecyclerView strip = new RecyclerView(context);
            MoveHistory history = new MoveHistory(strip, tree::goNode, v -> true);
            assertEquals("1\u2026 Nf6", history.update(tree, true));
            strip.measure(View.MeasureSpec.makeMeasureSpec(1200, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(160, View.MeasureSpec.EXACTLY));
            strip.layout(0, 0, 1200, 160);
            MoveHistory.Cell first = (MoveHistory.Cell)strip.findViewHolderForAdapterPosition(0);
            MoveHistory.Cell second = (MoveHistory.Cell)strip.findViewHolderForAdapterPosition(1);
            assertTrue(second.move.isSelected());
            assertEquals("1.", first.number.getText().toString());
            first.move.performClick();
            assertEquals("1. d4", history.update(tree, true));
            assertEquals("23\u2026 e5", history.update(black, true));
        });
    }

    @Test public void explorerRequestsTheExactPosition() {
        String fen = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1";
        android.net.Uri url = android.net.Uri.parse(MastersClient.positionUrl(fen));
        assertEquals("https", url.getScheme());
        assertEquals("explorer.lichess.org", url.getHost());
        assertEquals("/masters", url.getPath());
        assertEquals(fen, url.getQueryParameter("fen"));
        assertEquals("15", url.getQueryParameter("topGames"));
    }

    @Test public void boardAndNavigationFit() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            for (int width : new int[]{320, 360, 412, 768}) {
                int height = width == 768 ? 1024 : width * 2;
                check(width, height, false);
                check(height, width, false);
                check(height, width, true);
            }
        });
    }

    private void check(int width, int height, boolean left) {
        Context app = DroidFishApp.getContext();
        Configuration config = new Configuration(app.getResources().getConfiguration());
        config.orientation = width > height ? Configuration.ORIENTATION_LANDSCAPE :
                Configuration.ORIENTATION_PORTRAIT;
        if (width == 320 || left) {
            config.fontScale = 1.3f;
            config.setLayoutDirection(new java.util.Locale("ar"));
            config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_NO;
        }
        config.screenWidthDp = width;
        config.screenHeightDp = height;
        config.smallestScreenWidthDp = Math.min(width, height);
        Context context = new ContextThemeWrapper(app.createConfigurationContext(config), R.style.AppTheme);
        View root = LayoutInflater.from(context).inflate(left ? R.layout.main_left_handed : R.layout.main, null);
        float density = context.getResources().getDisplayMetrics().density;
        NavigationBarView nav = root.findViewById(R.id.main_tabs);
        for (MainDestination tab : MainDestination.values()) {
            nav.setSelectedItemId(tab.id);
            assertEquals(tab.id, nav.getSelectedItemId());
        }
        root.findViewById(R.id.evaluationBar).setVisibility(View.VISIBLE);
        root.findViewById(R.id.status).setVisibility(View.GONE);
        root.measure(View.MeasureSpec.makeMeasureSpec(Math.round(width * density), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(Math.round(height * density), View.MeasureSpec.EXACTLY));
        root.layout(0, 0, root.getMeasuredWidth(), root.getMeasuredHeight());
        View board = root.findViewById(R.id.chessboard);
        assertTrue(board.getHeight() > 0 && board.getWidth() > 0);
        assertTrue(root.findViewById(R.id.move_strip).getHeight() > 0);
        assertTrue(root.findViewById(R.id.buttons).getHeight() >= Math.round(48 * density));
        assertTrue(nav.getBottom() <= root.getHeight());
    }
}
