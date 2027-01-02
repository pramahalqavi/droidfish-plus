/*
    DroidFish - An Android chess program.
    Copyright (C) 2011-2014  Peter Österlund, peterosterlund2@gmail.com
    Copyright (C) 2012 Leo Mayer

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <http://www.gnu.org/licenses/>.
*/

package org.petero.droidfish;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.petero.droidfish.activities.CPUWarning;
import org.petero.droidfish.activities.EditBoard;
import org.petero.droidfish.activities.EditOptions;
import org.petero.droidfish.activities.EditPGNLoad;
import org.petero.droidfish.activities.EditPGNSave;
import org.petero.droidfish.activities.LoadFEN;
import org.petero.droidfish.activities.LoadScid;
import org.petero.droidfish.activities.util.PGNFile;
import org.petero.droidfish.activities.util.PGNFile.GameInfo;
import org.petero.droidfish.activities.Preferences;
import org.petero.droidfish.book.BookOptions;
import org.petero.droidfish.engine.DroidComputerPlayer.EloData;
import org.petero.droidfish.engine.EngineUtil;
import org.petero.droidfish.engine.UCIOptions;
import org.petero.droidfish.gamelogic.DroidChessController;
import org.petero.droidfish.gamelogic.ChessParseError;
import org.petero.droidfish.gamelogic.Game;
import org.petero.droidfish.gamelogic.Move;
import org.petero.droidfish.gamelogic.Position;
import org.petero.droidfish.gamelogic.TextIO;
import org.petero.droidfish.gamelogic.GameTree;
import org.petero.droidfish.gamelogic.GameTree.Node;
import org.petero.droidfish.gamelogic.MoveClassification;
import org.petero.droidfish.gamelogic.MoveClassifier;
import org.petero.droidfish.gamelogic.MoveGen;
import org.petero.droidfish.gamelogic.TimeControlData;
import org.petero.droidfish.tb.Probe;
import org.petero.droidfish.tb.ProbeResult;
import org.petero.droidfish.view.MoveListView;
import org.petero.droidfish.view.ChessBoard.SquareDecoration;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import tourguide.tourguide.Overlay;
import tourguide.tourguide.Pointer;
import tourguide.tourguide.Sequence;
import tourguide.tourguide.ToolTip;
import tourguide.tourguide.TourGuide;

import com.caverock.androidsvg.SVG;
import com.caverock.androidsvg.SVGParseException;
import com.kalab.chess.enginesupport.ChessEngine;
import com.kalab.chess.enginesupport.ChessEngineResolver;

import androidx.activity.OnBackPressedCallback;
import com.google.android.material.navigation.NavigationBarView;
import org.petero.droidfish.ui.HomePanel;
import org.petero.droidfish.ui.MoveHistory;
import org.petero.droidfish.ui.MoveInsightsPanel;
import org.petero.droidfish.ui.OpeningExplorer;
import org.petero.droidfish.ui.MainDestination;
import org.petero.droidfish.ui.NavigationState;
import org.petero.droidfish.ui.RecentFiles;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.app.Dialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.SharedPreferences.Editor;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManager.NameNotFoundException;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.Resources.NotFoundException;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.StrictMode;
import android.os.Vibrator;
import android.preference.PreferenceManager;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.drawerlayout.widget.DrawerLayout;
import android.text.Editable;
import android.text.Html;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.style.ImageSpan;
import android.util.Pair;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.LayoutParams;
import android.view.View.OnClickListener;
import android.view.View.OnTouchListener;
import android.view.WindowManager;
import android.webkit.WebView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView.ScaleType;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.SeekBar.OnSeekBarChangeListener;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

@SuppressLint("ClickableViewAccessibility")
public class DroidFish extends AppCompatActivity
                       implements GUIInterface,
                                  ActivityCompat.OnRequestPermissionsResultCallback {
    private ChessBoardPlay cb;
    DroidChessController ctrl = null;
    private boolean mShowThinking;
    private boolean mShowStats;
    private boolean fullPVLines;
    private int numPV;
    private boolean mWhiteBasedScores;
    private boolean mShowBookHints;
    private int mEcoHints;
    private int maxNumArrows;
    private boolean mShowMoveClassifications = true;
    GameMode gameMode;
    private boolean mPonderMode;
    private int timeControl;
    private int movesPerSession;
    private int timeIncrement;
    private String playerName;
    private boolean boardFlipped;
    private boolean autoSwapSides;
    private boolean playerNameFlip;
    private boolean discardVariations;

    private TextView status;
    private org.petero.droidfish.view.EvaluationBarView evaluationBar;
    private boolean hasEval = false;
    private int evalWhiteScore = 0;
    private boolean evalIsMate = false;
    private int evalMateMoves = 0;
    private ScrollView moveListScroll;
    private MoveListView moveList;
    private MoveHistory history;
    private MoveInsightsPanel coach;
    private int restoredReason;
    private boolean fullNotation;
    private View thinkingScroll;
    private TextView thinking;
    private View buttons;
    private ImageButton custom1Button, custom2Button;
    private View custom1Pill, custom2Pill, undoPill, redoPill;
    private ImageButton undoButton, redoButton;
    private ButtonActions custom1ButtonActions, custom2ButtonActions;
    private TextView whiteTitleText, blackTitleText, engineTitleText;
    private OpeningExplorer explorer;
    private View secondTitleLine;
    private TextView whiteFigText, blackFigText, summaryTitleText;
    private Dialog moveListMenuDlg;

    private DrawerLayout drawerLayout;
    private ListView leftDrawer;
    private ListView rightDrawer;

    private SharedPreferences settings;
    private ObjectCache cache;

    boolean dragMoveEnabled;
    float scrollSensitivity;
    boolean invertScrollDirection;
    boolean scrollGames;
    private boolean autoScrollMoveList;

    private boolean leftHanded;
    private String moveAnnounceType;
    private boolean moveSoundEnabled;
    private MediaPlayer moveSound;
    private boolean vibrateEnabled;
    private boolean animateMoves;
    private boolean autoScrollTitle;
    private boolean showVariationLine;

    private int autoMoveDelay; // Delay in auto forward/backward mode
    enum AutoMode {
        OFF, FORWARD, BACKWARD
    }
    private AutoMode autoMode = AutoMode.OFF;

    private int ECO_HINTS_OFF = 0;
    private int ECO_HINTS_AUTO = 1;
    private int ECO_HINTS_ALWAYS = 2;

    /** State of requested permissions. */
    private enum PermissionState {
        UNKNOWN,
        REQUESTED,
        GRANTED,
        DENIED
    }
    /** State of WRITE_EXTERNAL_STORAGE permission. */
    private PermissionState storagePermission = PermissionState.UNKNOWN;

    private static String bookDir = "DroidFish/book";
    private static String pgnDir = "DroidFish/pgn";
    private static String fenDir = "DroidFish/epd";
    private static String engineDir = "DroidFish/uci";
    private static String engineLogDir = "DroidFish/uci/logs";
    private static String gtbDefaultDir = "DroidFish/gtb";
    private static String rtbDefaultDir = "DroidFish/rtb";
    private BookOptions bookOptions = new BookOptions();
    private PGNOptions pgnOptions = new PGNOptions();
    private EngineOptions engineOptions = new EngineOptions();

    private long lastVisibleMillis; // Time when GUI became invisible. 0 if currently visible.
    private long lastComputationMillis; // Time when engine last showed that it was computing.

    private PgnScreenText gameTextListener;

    private Typeface figNotation;
    private Typeface defaultThinkingListTypeFace;

    private boolean guideShowOnStart;
    private TourGuide tourGuide;

    private Speech speech;


    /** Defines all configurable button actions. */
    ActionFactory actionFactory = new ActionFactory() {
        private HashMap<String, UIAction> actions;

        private void addAction(UIAction a) {
            actions.put(a.getId(), a);
        }

        {
            actions = new HashMap<>();
            addAction(new UIAction() {
                public String getId() { return "flipboard"; }
                public int getName() { return R.string.flip_board; }
                public int getIcon() { return R.raw.flip; }
                public boolean enabled() { return true; }
                public void run() {
                    boardFlipped = !cb.flipped;
                    setBooleanPref("boardFlipped", boardFlipped);
                    cb.setFlipped(boardFlipped);
                    updatePlayerRows();
                    if (evaluationBar != null) evaluationBar.setFlipped(boardFlipped);
                }
            });
            addAction(new UIAction() {
                public String getId() { return "showThinking"; }
                public int getName() { return R.string.toggle_show_thinking; }
                public int getIcon() { return R.raw.thinking; }
                public boolean enabled() { return true; }
                public boolean isToggle() { return true; }
                public boolean isChecked() { return mShowThinking; }
                public void run() {
                    mShowThinking = toggleBooleanPref("showThinking");
                    updateThinkingInfo();
                }
            });
            addAction(new UIAction() {
                public String getId() { return "bookHints"; }
                public int getName() { return R.string.toggle_book_hints; }
                public int getIcon() { return R.raw.book; }
                public boolean enabled() { return true; }
                public boolean isToggle() { return true; }
                public boolean isChecked() { return mShowBookHints; }
                public void run() {
                    mShowBookHints = toggleBooleanPref("bookHints");
                    updateThinkingInfo();
                }
            });
            addAction(new UIAction() {
                public String getId() { return "tbHints"; }
                public int getName() { return R.string.toggle_tb_hints; }
                public int getIcon() { return R.raw.tb; }
                public boolean enabled() { return true; }
                public boolean isToggle() { return true; }
                public boolean isChecked() { return engineOptions != null && engineOptions.hints; }
                public void run() {
                    engineOptions.hints = toggleBooleanPref("tbHints");
                    setEgtbHints(cb.getSelectedSquare());
                }
            });
            addAction(new UIAction() {
                public String getId() { return "viewVariations"; }
                public int getName() { return R.string.toggle_pgn_variations; }
                public int getIcon() { return R.raw.variation; }
                public boolean enabled() { return true; }
                public boolean isToggle() { return true; }
                public boolean isChecked() { return pgnOptions != null && pgnOptions.view.variations; }
                public void run() {
                    pgnOptions.view.variations = toggleBooleanPref("viewVariations");
                    gameTextListener.clear();
                    ctrl.prefsChanged(false);
                }
            });
            addAction(new UIAction() {
                public String getId() { return "viewComments"; }
                public int getName() { return R.string.toggle_pgn_comments; }
                public int getIcon() { return R.raw.comment; }
                public boolean enabled() { return true; }
                public boolean isToggle() { return true; }
                public boolean isChecked() { return pgnOptions != null && pgnOptions.view.comments; }
                public void run() {
                    pgnOptions.view.comments = toggleBooleanPref("viewComments");
                    gameTextListener.clear();
                    ctrl.prefsChanged(false);
                }
            });
            addAction(new UIAction() {
                public String getId() { return "viewHeaders"; }
                public int getName() { return R.string.toggle_pgn_headers; }
                public int getIcon() { return R.raw.header; }
                public boolean enabled() { return true; }
                public boolean isToggle() { return true; }
                public boolean isChecked() { return pgnOptions != null && pgnOptions.view.headers; }
                public void run() {
                    pgnOptions.view.headers = toggleBooleanPref("viewHeaders");
                    gameTextListener.clear();
                    ctrl.prefsChanged(false);
                }
            });
            addAction(new UIAction() {
                public String getId() { return "toggleAnalysis"; }
                public int getName() { return R.string.toggle_analysis; }
                public int getIcon() { return R.raw.analyze; }
                public boolean enabled() { return true; }
                private int oldGameModeType = GameMode.EDIT_GAME;
                public void run() {
                    int gameModeType;
                    if (ctrl.analysisMode()) {
                        gameModeType = oldGameModeType;
                    } else {
                        oldGameModeType = ctrl.getGameMode().getModeNr();
                        gameModeType = GameMode.ANALYSIS;
                    }
                    newGameMode(gameModeType);
                    setBoardFlip(false);
                }
            });
            addAction(new UIAction() {
                public String getId() { return "forceMove"; }
                public int getName() { return R.string.option_force_computer_move; }
                public int getIcon() { return R.raw.stop; }
                public boolean enabled() { return true; }
                public void run() {
                    ctrl.stopSearch();
                }
            });
            addAction(new UIAction() {
                public String getId() { return "largeButtons"; }
                public int getName() { return R.string.toggle_large_buttons; }
                public int getIcon() { return R.raw.magnify; }
                public boolean enabled() { return true; }
                public boolean isToggle() { return true; }
                public boolean isChecked() { return settings.getBoolean("largeButtons", false); }
                public void run() {
                    toggleBooleanPref("largeButtons");
                    updateButtons();
                }
            });
            addAction(new UIAction() {
                public String getId() { return "blindMode"; }
                public int getName() { return R.string.blind_mode; }
                public int getIcon() { return R.raw.blind; }
                public boolean enabled() { return true; }
                public boolean isToggle() { return true; }
                public boolean isChecked() { return cb != null && cb.blindMode; }
                public void run() {
                    boolean blindMode = !cb.blindMode;
                    setBooleanPref("blindMode", blindMode);
                    cb.setBlindMode(blindMode);
                    refreshCoach();
                }
            });
            addAction(new UIAction() {
                public String getId() { return "loadLastFile"; }
                public int getName() { return R.string.load_last_file; }
                public int getIcon() { return R.raw.open_last_file; }
                public boolean enabled() { return currFileType() != FT_NONE && storageAvailable(); }
                public void run() {
                    loadLastFile();
                }
            });
            addAction(new UIAction() {
                public String getId() { return "loadGame"; }
                public int getName() { return R.string.load_game; }
                public int getIcon() { return R.raw.open_file; }
                public boolean enabled() { return storageAvailable(); }
                public void run() {
                    selectFile(R.string.select_pgn_file, R.string.pgn_load, "currentPGNFile", pgnDir,
                               SELECT_PGN_FILE_DIALOG, RESULT_OI_PGN_LOAD);
                }
            });
            addAction(new UIAction() {
                public String getId() { return "selectEngine"; }
                public int getName() { return R.string.select_engine; }
                public int getIcon() { return R.raw.engine; }
                public boolean enabled() { return true; }
                public void run() {
                    reShowDialog(SELECT_ENGINE_DIALOG_NOMANAGE);
                }
            });
            addAction(new UIAction() {
                public String getId() { return "engineOptions"; }
                public int getName() { return R.string.engine_options; }
                public int getIcon() { return R.raw.custom; }
                public boolean enabled() { return canSetEngineOptions(); }
                public void run() {
                    setEngineOptions();
                }
            });
            addAction(new UIAction() {
                public String getId() { return "toggleArrows"; }
                public int getName() { return R.string.toggle_arrows; }
                public int getIcon() { return R.raw.custom; }
                public boolean enabled() { return true; }
                public boolean isToggle() { return true; }
                public boolean isChecked() { return maxNumArrows > 0; }
                public void run() {
                    String numArrows = settings.getString("thinkingArrows", "4");
                    Editor editor = settings.edit();
                    if (!"0".equals(numArrows)) {
                        editor.putString("thinkingArrows", "0");
                        editor.putString("oldThinkingArrows", numArrows);
                    } else {
                        String oldNumArrows = settings.getString("oldThinkingArrows", "0");
                        if ("0".equals(oldNumArrows))
                            oldNumArrows = "4";
                        editor.putString("thinkingArrows", oldNumArrows);
                    }
                    editor.apply();
                    maxNumArrows = getIntSetting("thinkingArrows", 4);
                    updateThinkingInfo();
                }
            });
            addAction(new UIAction() {
                public String getId() { return "toggleMoveClassifications"; }
                public int getName() { return R.string.toggle_move_classifications; }
                public int getIcon() { return R.raw.custom; }
                public boolean enabled() { return true; }
                public boolean isToggle() { return true; }
                public boolean isChecked() { return mShowMoveClassifications; }
                public void run() {
                    mShowMoveClassifications = !mShowMoveClassifications;
                    setBooleanPref("showMoveClassifications", mShowMoveClassifications);
                    updateMoveClassificationState();
                }
            });
            addAction(new UIAction() {
                public String getId() { return "prevGame"; }
                public int getName() { return R.string.load_prev_game; }
                public int getIcon() { return R.raw.custom; }
                public boolean enabled() {
                    return (currFileType() != FT_NONE) && !gameMode.clocksActive();
                }
                public void run() {
                    final int currFT = currFileType();
                    final String currPathName = currPathName();
                    Intent i;
                    if (currFT == FT_PGN) {
                        i = new Intent(DroidFish.this, EditPGNLoad.class);
                        i.setAction("org.petero.droidfish.loadFilePrevGame");
                        i.putExtra("org.petero.droidfish.pathname", currPathName);
                        startActivityForResult(i, RESULT_LOAD_PGN);
                    } else if (currFT == FT_SCID) {
                        i = new Intent(DroidFish.this, LoadScid.class);
                        i.setAction("org.petero.droidfish.loadScidPrevGame");
                        i.putExtra("org.petero.droidfish.pathname", currPathName);
                        startActivityForResult(i, RESULT_LOAD_PGN);
                    } else if (currFT == FT_FEN) {
                        i = new Intent(DroidFish.this, LoadFEN.class);
                        i.setAction("org.petero.droidfish.loadPrevFen");
                        i.putExtra("org.petero.droidfish.pathname", currPathName);
                        startActivityForResult(i, RESULT_LOAD_FEN);
                    }
                }
            });
            addAction(new UIAction() {
                public String getId() { return "nextGame"; }
                public int getName() { return R.string.load_next_game; }
                public int getIcon() { return R.raw.custom; }
                public boolean enabled() {
                    return (currFileType() != FT_NONE) && !gameMode.clocksActive();
                }
                public void run() {
                    final int currFT = currFileType();
                    final String currPathName = currPathName();
                    Intent i;
                    if (currFT == FT_PGN) {
                        i = new Intent(DroidFish.this, EditPGNLoad.class);
                        i.setAction("org.petero.droidfish.loadFileNextGame");
                        i.putExtra("org.petero.droidfish.pathname", currPathName);
                        startActivityForResult(i, RESULT_LOAD_PGN);
                    } else if (currFT == FT_SCID) {
                        i = new Intent(DroidFish.this, LoadScid.class);
                        i.setAction("org.petero.droidfish.loadScidNextGame");
                        i.putExtra("org.petero.droidfish.pathname", currPathName);
                        startActivityForResult(i, RESULT_LOAD_PGN);
                    } else if (currFT == FT_FEN) {
                        i = new Intent(DroidFish.this, LoadFEN.class);
                        i.setAction("org.petero.droidfish.loadNextFen");
                        i.putExtra("org.petero.droidfish.pathname", currPathName);
                        startActivityForResult(i, RESULT_LOAD_FEN);
                    }
                }
            });
        }

        @Override
        public UIAction getAction(String actionId) {
            return actions.get(actionId);
        }
    };

    /** Called when the activity is first created. */
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        StrictMode.VmPolicy.Builder builder = new StrictMode.VmPolicy.Builder();
        StrictMode.setVmPolicy(builder.build());

        createDirectories();

        PreferenceManager.setDefaultValues(this, R.xml.preferences, false);
        settings = PreferenceManager.getDefaultSharedPreferences(this);
        cache = new ObjectCache();
        recents = new RecentFiles(settings.getString("recentFiles", ""));
        if (!settings.contains("recentFiles")) {
            int type = currFileType();
            if ((type == FT_PGN || type == FT_FEN) && new File(currPathName()).isFile())
                recents.add(currPathName(), type == FT_FEN);
            settings.edit().putString("recentFiles", recents.save()).apply();
        }
        if (savedInstanceState != null) {
            restoredReason = savedInstanceState.getInt("coachReason");
            fullNotation = savedInstanceState.getBoolean("fullNotation");
            navigation.restore(savedInstanceState.getString("homePage"));
            pendingFile = savedInstanceState.getString("pendingFile");
            opponent = savedInstanceState.getInt("opponent", GameMode.PLAYER_WHITE);
            analysisPaused = savedInstanceState.getBoolean("analysisPaused");
        }
        getOnBackPressedDispatcher().addCallback(this, homeBack);

        setWakeLock(false);

        custom1ButtonActions = new ButtonActions("custom1", CUSTOM1_BUTTON_DIALOG,
                                                 R.string.select_action);
        custom2ButtonActions = new ButtonActions("custom2", CUSTOM2_BUTTON_DIALOG,
                                                 R.string.select_action);

        figNotation = Typeface.createFromAsset(getAssets(), "fonts/DroidFishChessNotationDark.otf");
        setPieceNames(PGNOptions.PT_LOCAL);
        DroidFishApp.applyTheme(this);
        initUI();

        gameTextListener = new PgnScreenText(this, pgnOptions);
        moveList.setOnLinkClickListener(gameTextListener);
        if (ctrl != null)
            ctrl.shutdownEngine();
        ctrl = new DroidChessController(this, gameTextListener, pgnOptions);
        egtbForceReload = true;
        if (speech == null)
            speech = new Speech();
        readPrefs(false);
        TimeControlData tcData = new TimeControlData();
        tcData.setTimeControl(timeControl, movesPerSession, timeIncrement);
        ctrl.newGame(gameMode, tcData);
        setAutoMode(AutoMode.OFF);
        {
            byte[] data = null;
            int version = 1;
            if (savedInstanceState != null) {
                byte[] token = savedInstanceState.getByteArray("gameStateT");
                if (token != null)
                    data = cache.retrieveBytes(token);
                version = savedInstanceState.getInt("gameStateVersion", version);
            } else {
                String dataStr = settings.getString("gameState", null);
                version = settings.getInt("gameStateVersion", version);
                if (dataStr != null)
                    data = strToByteArr(dataStr);
            }
            if (data != null)
                ctrl.fromByteArray(data, version);
        }
        ctrl.setGuiPaused(true);
        ctrl.setGuiPaused(false);
        ctrl.startGame();
        if (savedInstanceState == null) {
            handleIncomingIntent();
        }

        if (navigation.onBoard()) startTourGuide();
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(DroidFishApp.setLanguage(newBase, false));
    }

    private void startTourGuide(){
        if (!guideShowOnStart)
            return;

        tourGuide = TourGuide.init(this);
        ArrayList<TourGuide> guides = new ArrayList<>();

        TourGuide tg = TourGuide.init(this);
        tg.setToolTip(new ToolTip()
                      .setTitle(getString(R.string.tour_leftMenu_title))
                      .setDescription(getString(R.string.tour_leftMenu_desc))
                      .setGravity(Gravity.BOTTOM | Gravity.RIGHT));
        tg.playLater(findViewById(R.id.home_menu));
        guides.add(tg);

        tg = TourGuide.init(this);
        tg.setToolTip(new ToolTip()
                      .setTitle(getString(R.string.tour_rightMenu_title))
                      .setDescription(getString(R.string.tour_rightMenu_desc))
                      .setGravity(Gravity.BOTTOM | Gravity.LEFT));
        tg.playLater(findViewById(R.id.home_more));
        guides.add(tg);

        tg = TourGuide.init(this);
        int gravity = !landScapeView() ? Gravity.BOTTOM : leftHandedView() ? Gravity.LEFT : Gravity.RIGHT;
        tg.setToolTip(new ToolTip()
                      .setTitle(getString(R.string.tour_chessBoard_title))
                      .setDescription(getString(R.string.tour_chessBoard_desc))
                      .setGravity(gravity));
        tg.playLater(cb);
        guides.add(tg);

        tg = TourGuide.init(this);
        gravity = !landScapeView() ? Gravity.TOP : Gravity.BOTTOM;
        tg.setToolTip(new ToolTip()
                      .setTitle(getString(R.string.tour_buttons_title))
                      .setDescription(getString(R.string.tour_buttons_desc))
                      .setGravity(gravity));
        tg.playLater(buttons);
        guides.add(tg);

        tg = TourGuide.init(this);
        gravity = !landScapeView() ? Gravity.TOP : leftHandedView() ? Gravity.RIGHT : Gravity.LEFT;
        tg.setToolTip(new ToolTip()
                      .setTitle(getString(R.string.tour_moveList_title))
                      .setDescription(getString(R.string.tour_moveList_desc))
                      .setGravity(gravity));
        tg.playLater(findViewById(R.id.history_toggle));
        guides.add(tg);

        tg = TourGuide.init(this);
        tg.setToolTip(new ToolTip()
                      .setTitle(getString(R.string.tour_analysis_title))
                      .setDescription(getString(R.string.tour_analysis_desc))
                      .setGravity(Gravity.TOP));
        tg.playLater(thinkingScroll);
        guides.add(tg);

        tg.setOverlay(new Overlay()
                      .setOnClickListener(v -> {
                          guideShowOnStart = false;
                          Editor editor = settings.edit();
                          editor.putBoolean("guideShowOnStart", false);
                          editor.apply();
                          if (tourGuide != null) {
                              tourGuide.next();
                              tourGuide = null;
                          }
                      }));

        Sequence sequence = new Sequence.SequenceBuilder()
                .add(guides.toArray(new TourGuide[0]))
                .setDefaultOverlay(new Overlay()
                                   .setOnClickListener(v -> {
                                       if (tourGuide != null)
                                           tourGuide.next();
                                   }))
                .setDefaultPointer(new Pointer())
                .setContinueMethod(Sequence.ContinueMethod.OverlayListener)
                .build();
        tourGuide.playInSequence(sequence);
    }

    // Unicode code points for chess pieces
    private static final String figurinePieceNames = PieceFontInfo.NOTATION_PAWN   + " " +
                                                     PieceFontInfo.NOTATION_KNIGHT + " " +
                                                     PieceFontInfo.NOTATION_BISHOP + " " +
                                                     PieceFontInfo.NOTATION_ROOK   + " " +
                                                     PieceFontInfo.NOTATION_QUEEN  + " " +
                                                     PieceFontInfo.NOTATION_KING;

    private void setPieceNames(int pieceType) {
        if (pieceType == PGNOptions.PT_FIGURINE) {
            TextIO.setPieceNames(figurinePieceNames);
        } else {
            TextIO.setPieceNames(getString(R.string.piece_names));
        }
    }

    /** Create directory structure on SD card and internal storage. */
    private void createDirectories() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            storagePermission = PermissionState.GRANTED;
        } else if (storagePermission == PermissionState.UNKNOWN) {
            String extStorage = Manifest.permission.WRITE_EXTERNAL_STORAGE;
            if (ContextCompat.checkSelfPermission(this, extStorage) == 
                    PackageManager.PERMISSION_GRANTED) {
                storagePermission = PermissionState.GRANTED;
            } else {
                storagePermission = PermissionState.REQUESTED;
                ActivityCompat.requestPermissions(this, new String[]{extStorage}, 0);
            }
        }

        String sep = File.separator;
        File extDir = Environment.getExternalStorageDirectory();
        if (extDir != null) {
            try {
                new File(extDir + sep + bookDir).mkdirs();
                new File(extDir + sep + pgnDir).mkdirs();
                new File(extDir + sep + fenDir).mkdirs();
                new File(extDir + sep + engineDir).mkdirs();
                new File(extDir + sep + engineDir + sep + EngineUtil.openExchangeDir).mkdirs();
                new File(extDir + sep + engineLogDir).mkdirs();
                new File(extDir + sep + gtbDefaultDir).mkdirs();
                new File(extDir + sep + rtbDefaultDir).mkdirs();
            } catch (Exception ignore) {}
        }
        File appExt = getExternalFilesDir(null);
        if (appExt != null) {
            try {
                new File(appExt + sep + bookDir).mkdirs();
                new File(appExt + sep + pgnDir).mkdirs();
                new File(appExt + sep + fenDir).mkdirs();
                new File(appExt + sep + engineDir).mkdirs();
            } catch (Exception ignore) {}
        }
        File localDir = getFilesDir();
        if (localDir != null) {
            try {
                new File(localDir, "pgn").mkdirs();
                new File(localDir, "fen").mkdirs();
                new File(localDir, "book").mkdirs();
            } catch (Exception ignore) {}
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        if (storagePermission == PermissionState.REQUESTED) {
            if ((results.length > 0) && (results[0] == PackageManager.PERMISSION_GRANTED))
                storagePermission = PermissionState.GRANTED;
            else
                storagePermission = PermissionState.DENIED;
        }
        createDirectories();
    }

    /** Return true if storage operations are available. */
    private boolean storageAvailable() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return true;
        }
        return storagePermission == PermissionState.GRANTED;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent();
    }

    private void handleIncomingIntent() {
        Pair<String,String> pair = getPgnOrFenIntent();
        String intentPgnOrFen = pair.first;
        String intentFilename = pair.second;
        if (intentPgnOrFen != null) {
            try {
                int modeNr = ctrl.getGameMode().getModeNr();
                if ((modeNr != GameMode.ANALYSIS) && (modeNr != GameMode.EDIT_GAME))
                    newGameMode(GameMode.EDIT_GAME);
                ctrl.setFENOrPGN(intentPgnOrFen, true);
                setBoardFlip(true);
            } catch (ChessParseError e) {
                // If FEN corresponds to illegal chess position, go into edit board mode.
                try {
                    TextIO.readFEN(intentPgnOrFen);
                } catch (ChessParseError e2) {
                    if (e2.pos != null)
                        startEditBoard(TextIO.toFEN(e2.pos));
                    else
                        DroidFishApp.toast(getParseErrString(e), Toast.LENGTH_SHORT);
                }
            }
        } else if (intentFilename != null) {
            if (intentFilename.toLowerCase(Locale.US).endsWith(".fen") ||
                intentFilename.toLowerCase(Locale.US).endsWith(".epd"))
                loadFENFromFile(intentFilename);
            else
                loadPGNFromFile(intentFilename);
        }
    }

    /**
     * Return PGN/FEN data or filename from the Intent. Both can not be non-null.
     * @return Pair of PGN/FEN data and filename.
     */
    private Pair<String,String> getPgnOrFenIntent() {
        String pgnOrFen = null;
        String filename = null;
        try {
            Intent intent = getIntent();
            if (intent == null)
                return new Pair<>(null, null);
            Uri data = intent.getData();
            if (data == null) {
                Bundle b = intent.getExtras();
                if (b != null) {
                    Object strm = b.get(Intent.EXTRA_STREAM);
                    if (strm instanceof Uri) {
                        data = (Uri)strm;
                        if ("file".equals(data.getScheme())) {
                            filename = data.getEncodedPath();
                            if (filename != null)
                                filename = Uri.decode(filename);
                        }
                    }
                }
            }
            if (data == null) {
                String action = intent.getAction();
                String type = intent.getType();
                boolean isChessType = "application/x-chess-pgn".equals(type) ||
                                      "application/x-chess-fen".equals(type);
                boolean isTextType = type != null && (type.startsWith("text/") || "*/*".equals(type));
                boolean isSendOrView = Intent.ACTION_SEND.equals(action) || Intent.ACTION_VIEW.equals(action);
                boolean isProcessText = Intent.ACTION_PROCESS_TEXT.equals(action);

                if (isSendOrView || isProcessText || isChessType || isTextType) {
                    CharSequence cs = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
                    if (cs == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        cs = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
                    }
                    if (cs == null && intent.getClipData() != null && intent.getClipData().getItemCount() > 0) {
                        cs = intent.getClipData().getItemAt(0).getText();
                    }
                    if (cs != null) {
                        pgnOrFen = cs.toString();
                    }
                }
            } else {
                String scheme = data.getScheme();
                if ("file".equals(scheme)) {
                    filename = data.getEncodedPath();
                    if (filename != null)
                        filename = Uri.decode(filename);
                }
                if ((filename == null) &&
                    ("content".equals(scheme) || "file".equals(scheme))) {
                    ContentResolver resolver = getContentResolver();
                    String fn = FileUtil.getFullFilePath(pgnDir, ".sharedfile.pgn");
                    try (InputStream in = resolver.openInputStream(data)) {
                        if (in == null)
                            throw new IOException("No input stream");
                        FileUtil.writeFile(in, fn);
                    }
                    PGNFile pgnFile = new PGNFile(fn);
                    long fileLen = FileUtil.getFileLength(fn);
                    boolean moreThanOneGame = false;
                    try {
                        ArrayList<GameInfo> gi = pgnFile.getGameInfo(2);
                        moreThanOneGame = gi.size() > 1;
                    } catch (IOException ignore) {
                    }
                    if (fileLen > 1024 * 1024 || moreThanOneGame) {
                        filename = fn;
                    } else {
                        try (FileInputStream in = new FileInputStream(fn)) {
                            pgnOrFen = FileUtil.readFromStream(in);
                        }
                    }
                }
            }
            if (pgnOrFen != null) {
                if (pgnOrFen.trim().isEmpty()) {
                    pgnOrFen = null;
                } else {
                    try {
                        ArrayList<GameInfo> gi = PGNFile.getGameInfo(pgnOrFen, 2);
                        if (gi.size() > 1) {
                            String fn = FileUtil.getFullFilePath(pgnDir, ".sharedfile.pgn");
                            FileUtil.writeFile(new ByteArrayInputStream(pgnOrFen.getBytes(StandardCharsets.UTF_8)), fn);
                            filename = fn;
                            pgnOrFen = null;
                        }
                    } catch (IOException ignore) {
                    }
                }
            }
        } catch (IOException e) {
            DroidFishApp.toast(R.string.failed_to_read_pgn_data, Toast.LENGTH_SHORT);
        } catch (SecurityException|IllegalArgumentException e) {
            DroidFishApp.toast(e.getMessage(), Toast.LENGTH_LONG);
        }
        return new Pair<>(pgnOrFen,filename);
    }

    private byte[] strToByteArr(String str) {
        if (str == null)
            return null;
        int nBytes = str.length() / 2;
        byte[] ret = new byte[nBytes];
        for (int i = 0; i < nBytes; i++) {
            int c1 = str.charAt(i * 2) - 'A';
            int c2 = str.charAt(i * 2 + 1) - 'A';
            ret[i] = (byte)(c1 * 16 + c2);
        }
        return ret;
    }

    private String byteArrToString(byte[] data) {
        if (data == null)
            return null;
        StringBuilder ret = new StringBuilder(32768);
        for (int b : data) {
            if (b < 0) b += 256;
            char c1 = (char)('A' + (b / 16));
            char c2 = (char)('A' + (b & 15));
            ret.append(c1);
            ret.append(c2);
        }
        return ret.toString();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        reInitUI();
    }

    /** Re-initialize UI when layout should change because of rotation or handedness change. */
    private void reInitUI() {
        if (coach != null) {
            restoredReason = coach.selection();
            coach.release();
        }
        coach = null;
        ChessBoardPlay oldCB = cb;
        String statusStr = status.getText().toString();
        initUI();
        readPrefs(true);
        cb.setPosition(oldCB.pos);
        cb.setFlipped(oldCB.flipped);
        cb.setDrawSquareLabels(oldCB.drawSquareLabels);
        cb.oneTouchMoves = oldCB.oneTouchMoves;
        cb.toggleSelection = oldCB.toggleSelection;
        cb.highlightLastMove = oldCB.highlightLastMove;
        cb.setBlindMode(oldCB.blindMode);
        cb.setFlipOppositePieces(oldCB.flipOppositePieces);
        setSelection(oldCB.selectedSquare);
        cb.userSelectedSquare = oldCB.userSelectedSquare;
        setStatusString(statusStr);
        moveList.setOnLinkClickListener(gameTextListener);
        moveListUpdated();
        updateThinkingInfo();
        updateModeViews();
        if (evaluationBar != null) {
            evaluationBar.setEvaluation(evalWhiteScore, evalIsMate, evalMateMoves, hasEval, cb != null && cb.flipped);
        }
        ctrl.updateRemainingTime();
        ctrl.updateMaterialDiffList();
        if (tourGuide != null) {
            tourGuide.cleanUp();
            tourGuide = null;
        }
    }

    /** Return true if the current orientation is landscape. */
    private boolean landScapeView() {
        return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }
    
    /** Return true if left-handed layout should be used. */
    private boolean leftHandedView() {
        return settings.getBoolean("leftHanded", false) && landScapeView();
    }

    /** Re-read preferences settings. */
    private void handlePrefsChange() {
        DroidFishApp.applyTheme(this);
        if (leftHanded != leftHandedView())
            reInitUI();
        else
            readPrefs(true);
        maybeAutoModeOff(gameMode);
        ctrl.setGameMode(gameMode);
    }

    private final NavigationState navigation = new NavigationState();
    private NavigationBarView tabs;
    private RecentFiles recents;
    private String pendingFile;
    private boolean analysisPaused;
    private boolean analysisComplete;
    private final Runnable checkAnalysis = () -> {
        if (navigation.onBoard() && !analysisPaused && gameMode.analysisMode() &&
                this.hasEval && !ctrl.computerBusy()) {
            analysisComplete = true;
            clearPendingClassification();
            updateBoardAction();
        }
    };
    private int opponent = GameMode.PLAYER_WHITE;
    private final OnBackPressedCallback homeBack = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() {
            if (drawerLayout.isDrawerOpen(Gravity.LEFT) || drawerLayout.isDrawerOpen(Gravity.RIGHT))
                drawerLayout.closeDrawers();
            else
                showBoard();
        }
    };

    private void bindNavigation() {
        tabs = findViewById(R.id.main_tabs);
        tabs.setOnItemSelectedListener(item -> {
            MainDestination target = MainDestination.fromId(item.getItemId());
            int mode = gameMode.getModeNr();
            if (target == MainDestination.ANALYSIS && NavigationState.board(mode) == MainDestination.PLAY) {
                new MaterialAlertDialogBuilder(this).setTitle(R.string.home_confirm)
                        .setMessage(R.string.home_warning)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.home_analysis, (dialog, which) -> {
                            navigation.back();
                            newGameMode(GameMode.ANALYSIS);
                            setBoardFlip(false);
                        }).show();
                return false;
            }
            navigation.open(target, mode);
            setAutoMode(AutoMode.OFF);
            renderHome();
            return true;
        });
        tabs.setOnItemReselectedListener(item -> { });
        findViewById(R.id.home_menu).setOnClickListener(v -> drawerLayout.openDrawer(Gravity.LEFT));
        findViewById(R.id.home_more).setOnClickListener(v -> drawerLayout.openDrawer(Gravity.RIGHT));
        findViewById(R.id.home_first).setOnClickListener(v -> jumpToMove(0));
        findViewById(R.id.home_last).setOnClickListener(v -> jumpToMove(Integer.MAX_VALUE));
        findViewById(R.id.home_pause).setOnClickListener(v -> {
            if (!gameMode.analysisMode()) {
                handleDrawerSelection(DrawerItemId.NEW_GAME);
                return;
            }
            if (analysisComplete) {
                ctrl.setAnalysisSuspended(true);
                analysisComplete = false;
            } else {
                analysisPaused = !analysisPaused;
            }
            renderHome();
        });
    }

    private void jumpToMove(int move) {
        setAutoMode(AutoMode.OFF);
        ctrl.gotoMove(move);
    }

    private void showBoard() {
        navigation.back();
        renderHome();
    }

    private void renderHome() {
        if (tabs == null || gameMode == null || ctrl == null) return;
        int mode = gameMode.getModeNr();
        MainDestination tab = navigation.visible(mode);
        boolean board = navigation.onBoard();
        homeBack.setEnabled(!board);
        if (!board) {
            handlerTimer.removeCallbacks(checkAnalysis);
            analysisComplete = false;
        }
        ctrl.setAnalysisSuspended(analysisPaused || !board);
        refreshCoach();
        if (analysisPaused || !board) clearPendingClassification();
        android.view.MenuItem item = tabs.getMenu().findItem(tab.id);
        item.setChecked(true);
        findViewById(R.id.main).setVisibility(board ? View.VISIBLE : View.INVISIBLE);
        ScrollView scroll = findViewById(R.id.home_scroll);
        scroll.setVisibility(board ? View.GONE : View.VISIBLE);
        if (board) {
            updateBoardAction();
            return;
        }
        if (scroll.getTag() != tab) scroll.scrollTo(0, 0);
        scroll.setTag(tab);
        HomePanel panel = new HomePanel(findViewById(R.id.home_content), item.getTitle());
        switch (tab) {
        case PLAY: playSetup(panel); break;
        case FILE: fileActions(panel); break;
        case SCAN:
            arShortcut(panel);
            panel.section(R.string.home_import);
            panel.row(R.drawable.ic_scan, R.string.home_photo, () -> scanPhoto(true));
            panel.row(R.drawable.ic_folder, R.string.home_gallery, () -> scanPhoto(false));
            panel.row(R.drawable.ic_edit_board, R.string.edit_board, () -> handleDrawerSelection(DrawerItemId.EDIT_BOARD));
            break;
        case SETTINGS: settingsHome(panel); break;
        default: break;
        }
    }

    private void updateBoardAction() {
        TextView title = findViewById(R.id.board_title);
        ImageButton action = findViewById(R.id.home_pause);
        boolean edit = gameMode.getModeNr() == GameMode.EDIT_GAME;
        action.setVisibility(edit ? View.GONE : View.VISIBLE);
        if (!gameMode.analysisMode()) {
            title.setText(edit ? R.string.edit_game : R.string.home_play);
            action.setImageResource(R.drawable.ic_new_game);
            action.setContentDescription(getString(R.string.home_setup));
            return;
        }
        title.setText(analysisPaused ? R.string.home_paused :
                analysisComplete ? R.string.home_complete : R.string.home_analysis);
        action.setImageResource(analysisPaused || analysisComplete ?
                android.R.drawable.ic_media_play : android.R.drawable.ic_media_pause);
        action.setContentDescription(getString(analysisPaused ? R.string.home_resume :
                analysisComplete ? R.string.home_run : R.string.home_pause));
        updateOpeningTitle();
    }

    private void arShortcut(HomePanel panel) {
        panel.row(R.drawable.ic_scan, getString(R.string.home_ar),
                () -> handleDrawerSelection(DrawerItemId.AR_SCAN), true);
    }

    private void scanPhoto(boolean camera) {
        Intent intent = new Intent(this, org.petero.droidfish.activities.ScanActivity.class);
        intent.putExtra("camera", camera);
        startActivityForResult(intent, RESULT_EDITBOARD);
    }

    private void playSetup(HomePanel panel) {
        panel.section(R.string.home_opponent);
        int[] labels = { R.string.home_white, R.string.home_black, R.string.home_local };
        int[] modes = { GameMode.PLAYER_WHITE, GameMode.PLAYER_BLACK, GameMode.TWO_PLAYERS };
        for (int i = 0; i < modes.length; i++) {
            int choice = modes[i];
            panel.row(i == 2 ? R.drawable.ic_handshake : R.drawable.ic_engine, getString(labels[i]),
                    () -> { opponent = choice; renderHome(); }, choice == opponent);
        }
        panel.section(R.string.home_settings);
        if (opponent != GameMode.TWO_PLAYERS)
            panel.row(R.drawable.ic_strength, R.string.set_engine_strength,
                    () -> handleDrawerSelection(DrawerItemId.SET_STRENGTH));
        choiceRow(panel, R.drawable.ic_timer, R.string.prefs_timeControl_title, "timeControl",
                R.array.time_control_texts, R.array.time_control_values, Integer.toString(timeControl));
        choiceRow(panel, R.drawable.ic_timer, R.string.prefs_timeIncrement_title, "timeIncrement",
                R.array.time_increment_texts, R.array.time_increment_values, Integer.toString(timeIncrement));
        choiceRow(panel, R.drawable.ic_timer, R.string.prefs_movesPerSession_title, "movesPerSession",
                R.array.moves_per_session_texts, R.array.moves_per_session_values, Integer.toString(movesPerSession));
        panel.row(R.drawable.ic_play, getString(R.string.home_start), () ->
                new MaterialAlertDialogBuilder(this).setTitle(R.string.start_new_game)
                        .setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(R.string.home_start, (dialog, which) -> startNewGame(
                                opponent == GameMode.TWO_PLAYERS ? 3 : opponent == GameMode.PLAYER_WHITE ? 0 : 1))
                        .show(), true);
    }

    private void choiceRow(HomePanel panel, int icon, int title, String key, int labels, int values, String fallback) {
        String[] names = getResources().getStringArray(labels);
        String[] keys = getResources().getStringArray(values);
        int current = java.util.Arrays.asList(keys).indexOf(settings.getString(key, fallback));
        String value = current < 0 ? fallback : names[current];
        panel.row(icon, getString(title) + "  \u00b7  " + value, () ->
                new MaterialAlertDialogBuilder(this).setTitle(title)
                        .setSingleChoiceItems(names, current, (dialog, index) -> {
                            settings.edit().putString(key, keys[index]).apply();
                            dialog.dismiss();
                            handlePrefsChange();
                            renderHome();
                        }).show(), false);
    }

    private void settingsHome(HomePanel panel) {
        panel.section(R.string.engine);
        panel.row(R.drawable.ic_engine, R.string.select_chess_engine,
                () -> handleDrawerSelection(DrawerItemId.MANAGE_ENGINES));
        if (storageAvailable())
            panel.row(R.drawable.ic_book, R.string.home_book, () -> handleDrawerSelection(DrawerItemId.SELECT_BOOK));
        choiceRow(panel, R.drawable.ic_tune, R.string.battery_profile, BatteryProfile.KEY,
                R.array.battery_profiles, R.array.battery_keys, BatteryProfile.BALANCED.key);
        panel.section(R.string.home_board);
        panel.row(R.drawable.ic_palette, getString(R.string.select_color_theme) + "  \u00b7  " +
                getString(ColorTheme.currentName(settings)), () -> handleDrawerSelection(DrawerItemId.SET_COLOR_THEME), false);
        boolean labels = settings.getBoolean("drawSquareLabels", false);
        panel.row(R.drawable.ic_fen, getString(R.string.home_coordinates) + "  \u00b7  " +
                getString(labels ? R.string.home_on : R.string.home_off), () -> {
            setBooleanPref("drawSquareLabels", !labels);
            cb.setDrawSquareLabels(!labels);
            renderHome();
        }, false);
        panel.row(R.drawable.ic_swap_vert, getString(R.string.home_orientation,
                getString(cb.flipped ? R.string.home_top : R.string.home_bottom)), () -> {
            boardFlipped = !cb.flipped;
            setBooleanPref("boardFlipped", boardFlipped);
            cb.setFlipped(boardFlipped);
            updatePlayerRows();
            if (evaluationBar != null) evaluationBar.setFlipped(boardFlipped);
            renderHome();
        }, false);
        panel.row(R.drawable.ic_scan, R.string.home_scan, () -> tabs.setSelectedItemId(R.id.tab_scan));
        panel.row(R.drawable.ic_settings, R.string.home_advanced, () -> handleDrawerSelection(DrawerItemId.SETTINGS));
    }

    private void finishImport(boolean fen) {
        if (pendingFile != null) {
            recents.add(pendingFile, fen);
            settings.edit().putString("recentFiles", recents.save()).apply();
        }
        showBoard();
    }

    private void recentRows(HomePanel panel) {
        panel.section(R.string.home_recents);
        if (recents.list().isEmpty()) {
            panel.note(R.string.home_empty);
            return;
        }
        for (String entry : recents.list()) {
            String path = entry.substring(1);
            boolean fen = entry.startsWith("F");
            String label = new File(path).getName();
            if (!RecentFiles.available(entry)) label += "\n" + getString(R.string.home_missing);
            panel.row(fen ? R.drawable.ic_fen : R.drawable.ic_folder, label, () -> {
                if (!RecentFiles.available(entry)) {
                    if (storageAvailable()) runFileAction(fen ? LOAD_POS : LOAD_GAME);
                    else DroidFishApp.toast(getString(R.string.home_missing), Toast.LENGTH_SHORT);
                } else if (fen) loadFENFromFile(path);
                else loadPGNFromFile(path);
            }, false);
        }
        panel.row(R.drawable.ic_clear, R.string.home_clear, () -> {
            recents.clear();
            settings.edit().putString("recentFiles", "").apply();
            renderHome();
        });
    }

    private void initUI() {
        tabs = null;
        leftHanded = leftHandedView();
        setContentView(leftHanded ? R.layout.main_left_handed : R.layout.main);
        overrideViewAttribs();

        // title lines need to be regenerated every time due to layout changes (rotations)
        View firstTitleLine = findViewById(R.id.first_title_line);
        secondTitleLine = findViewById(R.id.second_title_line);
        whiteTitleText = findViewById(R.id.white_clock);
        whiteTitleText.setSelected(true);
        blackTitleText = findViewById(R.id.black_clock);
        blackTitleText.setSelected(true);
        engineTitleText = findViewById(R.id.title_text);
        whiteFigText = findViewById(R.id.white_pieces);
        whiteFigText.setTypeface(figNotation);
        whiteFigText.setSelected(true);
        whiteFigText.setTextColor(whiteTitleText.getTextColors());
        blackFigText = findViewById(R.id.black_pieces);
        blackFigText.setTypeface(figNotation);
        blackFigText.setSelected(true);
        blackFigText.setTextColor(blackTitleText.getTextColors());
        summaryTitleText = findViewById(R.id.title_text_summary);

        status = findViewById(R.id.status);
        evaluationBar = findViewById(R.id.evaluationBar);
        updateModeViews();
        if (evaluationBar != null) {
            evaluationBar.setEvaluation(evalWhiteScore, evalIsMate, evalMateMoves, hasEval, cb != null && cb.flipped);
        }
        moveListScroll = findViewById(R.id.scrollView);
        moveList = findViewById(R.id.moveList);
        thinkingScroll = findViewById(R.id.scrollViewBot);
        thinking = findViewById(R.id.thinking);
        defaultThinkingListTypeFace = thinking.getTypeface();
        status.setFocusable(false);
        if (evaluationBar != null) {
            evaluationBar.setFocusable(false);
        }
        moveListScroll.setFocusable(false);
        moveList.setFocusable(false);
        thinking.setFocusable(false);

        initDrawers();

        class ClickListener implements OnClickListener, OnTouchListener {
            private float touchX = -1;
            @Override
            public void onClick(View v) {
                boolean left = touchX <= v.getWidth() / 2.0;
                drawerLayout.openDrawer(left ? Gravity.LEFT : Gravity.RIGHT);
                touchX = -1;
            }

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                touchX = event.getX();
                return false;
            }
        }
        ClickListener listener = new ClickListener();
        findViewById(R.id.opening_title).setOnClickListener(v -> openExplorer());
        firstTitleLine.setOnClickListener(listener);
        firstTitleLine.setOnTouchListener(listener);
        secondTitleLine.setOnClickListener(listener);
        secondTitleLine.setOnTouchListener(listener);

        cb = findViewById(R.id.chessboard);
        cb.setFocusable(true);
        cb.requestFocus();
        cb.setClickable(true);
        cb.setPgnOptions(pgnOptions);

        ChessBoardPlayListener cbpListener = new ChessBoardPlayListener(this, cb);
        cb.setOnTouchListener(cbpListener);

        View.OnLongClickListener notationMenu = v -> {
            reShowDialog(MOVELIST_MENU_DIALOG);
            return true;
        };
        moveList.setOnLongClickListener(notationMenu);
        coach = new MoveInsightsPanel(this, settings, cb, restoredReason, this::refreshCoach);
        history = new MoveHistory(findViewById(R.id.move_strip), this::goNode, notationMenu);
        findViewById(R.id.history_toggle).setOnClickListener(v -> {
            fullNotation = !fullNotation;
            updateNotationLayout();
            moveListUpdated();
            if (!fullNotation) history.revealCurrent();
        });
        updateNotationLayout();
        thinking.setOnLongClickListener(v -> {
            if (mShowThinking || gameMode.analysisMode())
                if (!pvMoves.isEmpty())
                    reShowDialog(THINKING_MENU_DIALOG);
            return true;
        });

        buttons = findViewById(R.id.buttons);
        View custom1Item = findViewById(R.id.custom1Item);
        custom1Pill = findViewById(R.id.custom1Pill);
        custom1Button = findViewById(R.id.custom1Button);
        custom1ButtonActions.setItemView(custom1Item, custom1Button, this);

        View custom2Item = findViewById(R.id.custom2Item);
        custom2Pill = findViewById(R.id.custom2Pill);
        custom2Button = findViewById(R.id.custom2Button);
        custom2ButtonActions.setItemView(custom2Item, custom2Button, this);

        View modeItem = findViewById(R.id.modeItem);
        View.OnClickListener modeClick = v -> {
            showDialog(GAME_MODE_DIALOG);
        };
        View.OnLongClickListener modeLongClick = v -> {
            drawerLayout.openDrawer(Gravity.LEFT);
            return true;
        };
        if (modeItem != null) {
            modeItem.setOnClickListener(modeClick);
            modeItem.setOnLongClickListener(modeLongClick);
        }
        View undoItem = findViewById(R.id.undoItem);
        undoPill = findViewById(R.id.undoPill);
        undoButton = findViewById(R.id.undoButton);
        View.OnClickListener undoClick = v -> {
            setAutoMode(AutoMode.OFF);
            ctrl.undoMove();
        };
        View.OnLongClickListener undoLongClick = v -> {
            reShowDialog(GO_BACK_MENU_DIALOG);
            return true;
        };
        if (undoItem != null) {
            undoItem.setOnClickListener(undoClick);
            undoItem.setOnLongClickListener(undoLongClick);
        }
        if (undoButton != null) {
            undoButton.setOnClickListener(undoClick);
            undoButton.setOnLongClickListener(undoLongClick);
        }

        View redoItem = findViewById(R.id.redoItem);
        redoPill = findViewById(R.id.redoPill);
        redoButton = findViewById(R.id.redoButton);
        View.OnClickListener redoClick = v -> {
            setAutoMode(AutoMode.OFF);
            ctrl.redoMove();
        };
        View.OnLongClickListener redoLongClick = v -> {
            reShowDialog(GO_FORWARD_MENU_DIALOG);
            return true;
        };
        if (redoItem != null) {
            redoItem.setOnClickListener(redoClick);
            redoItem.setOnLongClickListener(redoLongClick);
        }
        if (redoButton != null) {
            redoButton.setOnClickListener(redoClick);
            redoButton.setOnLongClickListener(redoLongClick);
        }
        bindNavigation();
    }

    private static final int serializeVersion = 4;

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (coach != null) outState.putInt("coachReason", coach.selection());
        outState.putBoolean("fullNotation", fullNotation);
        outState.putString("homePage", navigation.save());
        outState.putString("pendingFile", pendingFile);
        outState.putInt("opponent", opponent);
        outState.putBoolean("analysisPaused", analysisPaused);
        if (ctrl != null) {
            byte[] data = ctrl.toByteArray();
            byte[] token = data == null ? null : cache.storeBytes(data);
            outState.putByteArray("gameStateT", token);
            outState.putInt("gameStateVersion", serializeVersion);
        }
    }

    @Override
    protected void onResume() {
        lastVisibleMillis = 0;
        if (ctrl != null) {
            renderHome();
            ctrl.setGuiPaused(false);
        }
        notificationActive = true;
        updateNotification();
        Util.applySystemBarAppearance(this);
        super.onResume();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            Util.applySystemBarAppearance(this);
        }
    }

    @Override
    protected void onPause() {
        clearPendingClassification();
        handlerTimer.removeCallbacks(checkAnalysis);
        if (ctrl != null) {
            setAutoMode(AutoMode.OFF);
            ctrl.setGuiPaused(true);
            byte[] data = ctrl.toByteArray();
            Editor editor = settings.edit();
            String dataStr = byteArrToString(data);
            editor.putString("gameState", dataStr);
            editor.putInt("gameStateVersion", serializeVersion);
            editor.apply();
        }
        lastVisibleMillis = System.currentTimeMillis();
        updateNotification();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (coach != null) coach.release();
        if (explorer != null) explorer.dismiss();
        clearPendingClassification();
        setAutoMode(AutoMode.OFF);
        if (ctrl != null)
            ctrl.shutdownEngine();
        setNotification(false);
        if (speech != null)
            speech.shutdown();
        super.onDestroy();
    }

    private int getIntSetting(String settingName, int defaultValue) {
        String tmp = settings.getString(settingName, String.format(Locale.US, "%d", defaultValue));
        return Integer.parseInt(tmp);
    }

    private void readPrefs(boolean restartIfLangChange) {
        ctrl.setBatteryProfile(BatteryProfile.from(settings.getString(BatteryProfile.KEY, null)));
        int modeNr = getIntSetting("gameMode", 1);
        gameMode = new GameMode(modeNr);
        updateModeViews();
        String oldPlayerName = playerName;
        playerName = settings.getString("playerName", "Player");
        boardFlipped = settings.getBoolean("boardFlipped", false);
        autoSwapSides = settings.getBoolean("autoSwapSides", false);
        playerNameFlip = settings.getBoolean("playerNameFlip", true);
        setBoardFlip(!playerName.equals(oldPlayerName));
        boolean drawSquareLabels = settings.getBoolean("drawSquareLabels", false);
        cb.setDrawSquareLabels(drawSquareLabels);
        cb.oneTouchMoves = settings.getBoolean("oneTouchMoves", false);
        cb.toggleSelection = getIntSetting("squareSelectType", 0) == 1;
        cb.highlightLastMove = settings.getBoolean("highlightLastMove", true);
        cb.setBlindMode(settings.getBoolean("blindMode", false));
        refreshCoach();
        cb.setFlipOppositePieces(settings.getBoolean("flipOppositePieces", false));
        mShowMoveClassifications = settings.getBoolean("showMoveClassifications", true);
        cb.setShowMoveClassifications(mShowMoveClassifications);

        mShowThinking = settings.getBoolean("showThinking", false);
        mShowStats = settings.getBoolean("showStats", true);
        fullPVLines = settings.getBoolean("fullPVLines", false);
        numPV = settings.getInt("numPV", 1);
        ctrl.setMultiPVMode(numPV);
        mWhiteBasedScores = settings.getBoolean("whiteBasedScores", false);
        maxNumArrows = getIntSetting("thinkingArrows", 4);
        mShowBookHints = settings.getBoolean("bookHints", false);
        mEcoHints = getIntSetting("ecoHints", ECO_HINTS_AUTO);

        String engine = settings.getString("engine", "stockfish");
        setEngine(engine);

        mPonderMode = settings.getBoolean("ponderMode", false);
        if (!mPonderMode)
            ctrl.stopPonder();

        timeControl = getIntSetting("timeControl", 120000);
        movesPerSession = getIntSetting("movesPerSession", 60);
        timeIncrement = getIntSetting("timeIncrement", 0);

        autoMoveDelay = getIntSetting("autoDelay", 5000);

        dragMoveEnabled = settings.getBoolean("dragMoveEnabled", true);
        scrollSensitivity = Float.parseFloat(settings.getString("scrollSensitivity", "2"));
        invertScrollDirection = settings.getBoolean("invertScrollDirection", false);
        scrollGames = settings.getBoolean("scrollGames", false);
        autoScrollMoveList = settings.getBoolean("autoScrollMoveList", true);
        discardVariations = settings.getBoolean("discardVariations", false);
        Util.setFullScreenMode(this, settings);
        boolean useWakeLock = settings.getBoolean("wakeLock", false);
        setWakeLock(useWakeLock);

        DroidFishApp.setLanguage(this, restartIfLangChange);
        int fontSize = getIntSetting("fontSize", 12);
        int statusFontSize = fontSize;
        Configuration config = getResources().getConfiguration();
        if (config.orientation == Configuration.ORIENTATION_PORTRAIT)
            statusFontSize = Math.min(statusFontSize, 16);
        status.setTextSize(statusFontSize);
        moveAnnounceType = settings.getString("moveAnnounceType", "off");
        moveSoundEnabled = settings.getBoolean("moveSoundEnabled", false);
        if (moveAnnounceType.equals("sound")) {
            moveAnnounceType = "off";
            moveSoundEnabled = true;
            Editor editor = settings.edit();
            editor.putString("moveAnnounceType", moveAnnounceType);
            editor.putBoolean("moveSoundEnabled", moveSoundEnabled);
            editor.apply();
        }
        initSpeech();
        vibrateEnabled = settings.getBoolean("vibrateEnabled", false);
        animateMoves = settings.getBoolean("animateMoves", true);
        autoScrollTitle = settings.getBoolean("autoScrollTitle", true);
        setTitleScrolling();

        custom1ButtonActions.readPrefs(settings, actionFactory);
        custom2ButtonActions.readPrefs(settings, actionFactory);
        updateButtons();

        guideShowOnStart = settings.getBoolean("guideShowOnStart", true);

        bookOptions.filename = settings.getString("bookFile", "");
        bookOptions.maxLength = getIntSetting("bookMaxLength", 1000000);
        bookOptions.preferMainLines = settings.getBoolean("bookPreferMainLines", false);
        bookOptions.tournamentMode = settings.getBoolean("bookTournamentMode", false);
        bookOptions.random = (settings.getInt("bookRandom", 500) - 500) * (3.0 / 500);
        setBookOptions();

        File extDir = Environment.getExternalStorageDirectory();
        String sep = File.separator;
        engineOptions.hashMB = getIntSetting("hashMB", 16);
        engineOptions.unSafeHash = new File(extDir + sep + engineDir + sep + ".unsafehash").exists();
        engineOptions.hints = settings.getBoolean("tbHints", false);
        engineOptions.hintsEdit = settings.getBoolean("tbHintsEdit", false);
        engineOptions.rootProbe = settings.getBoolean("tbRootProbe", true);
        engineOptions.engineProbe = settings.getBoolean("tbEngineProbe", true);

        String gtbPath = settings.getString("gtbPath", "").trim();
        if (gtbPath.length() == 0)
            gtbPath = extDir.getAbsolutePath() + sep + gtbDefaultDir;
        engineOptions.gtbPath = gtbPath;
        engineOptions.gtbPathNet = settings.getString("gtbPathNet", "").trim();
        String rtbPath = settings.getString("rtbPath", "").trim();
        if (rtbPath.length() == 0)
            rtbPath = extDir.getAbsolutePath() + sep + rtbDefaultDir;
        engineOptions.rtbPath = rtbPath;
        engineOptions.rtbPathNet = settings.getString("rtbPathNet", "").trim();
        engineOptions.workDir = Environment.getExternalStorageDirectory() + sep + engineLogDir;

        setEngineOptions(false);
        setEgtbHints(cb.getSelectedSquare());

        updateThinkingInfo();

        pgnOptions.view.variations  = settings.getBoolean("viewVariations",     true);
        pgnOptions.view.comments    = settings.getBoolean("viewComments",       true);
        pgnOptions.view.nag         = settings.getBoolean("viewNAG",            true);
        pgnOptions.view.headers     = settings.getBoolean("viewHeaders",        false);
        final int oldViewPieceType = pgnOptions.view.pieceType;
        pgnOptions.view.pieceType   = getIntSetting("viewPieceType", PGNOptions.PT_LOCAL);
        showVariationLine           = settings.getBoolean("showVariationLine",  false);
        pgnOptions.imp.variations   = settings.getBoolean("importVariations",   true);
        pgnOptions.imp.comments     = settings.getBoolean("importComments",     true);
        pgnOptions.imp.nag          = settings.getBoolean("importNAG",          true);
        pgnOptions.exp.variations   = settings.getBoolean("exportVariations",   true);
        pgnOptions.exp.comments     = settings.getBoolean("exportComments",     true);
        pgnOptions.exp.nag          = settings.getBoolean("exportNAG",          true);
        pgnOptions.exp.playerAction = settings.getBoolean("exportPlayerAction", false);
        pgnOptions.exp.clockInfo    = settings.getBoolean("exportTime",         false);

        ColorTheme.instance().readColors(settings);
        PieceSet.instance().readPrefs(settings);
        cb.setColors();
        overrideViewAttribs();

        gameTextListener.clear();
        setPieceNames(pgnOptions.view.pieceType);
        ctrl.prefsChanged(oldViewPieceType != pgnOptions.view.pieceType);
        // update the typeset in case of a change anyway, cause it could occur
        // as well in rotation
        setFigurineNotation(pgnOptions.view.pieceType == PGNOptions.PT_FIGURINE, fontSize);

        boolean showMaterialDiff = settings.getBoolean("materialDiff", false);
        secondTitleLine.setVisibility(showMaterialDiff ? View.VISIBLE : View.GONE);
    }

    private void overrideViewAttribs() {
        Util.overrideViewAttribs(findViewById(R.id.main));
    }

    /**
     * Change the Pieces into figurine or regular (i.e. letters) display
     */
    private void setFigurineNotation(boolean displayAsFigures, int fontSize) {
        history.setNotation(pgnOptions.view.pieceType != PGNOptions.PT_ENGLISH,
                displayAsFigures ? figNotation : null, fontSize);
        ((TextView)findViewById(R.id.modeItem)).setTypeface(displayAsFigures ? figNotation : null);
        if (displayAsFigures) {
            // increase the font cause it has different kerning and looks small
            float increaseFontSize = fontSize * 1.1f;
            moveList.setTypeface(figNotation, increaseFontSize);
            thinking.setTypeface(figNotation);
            thinking.setTextSize(increaseFontSize);
        } else {
            moveList.setTypeface(null, fontSize);
            thinking.setTypeface(defaultThinkingListTypeFace);
            thinking.setTextSize(fontSize);
        }
    }

    /** Enable/disable title bar scrolling. */
    private void setTitleScrolling() {
        TextUtils.TruncateAt where = autoScrollTitle ? TextUtils.TruncateAt.MARQUEE
                                                     : TextUtils.TruncateAt.END;
        whiteTitleText.setEllipsize(where);
        blackTitleText.setEllipsize(where);
        whiteFigText.setEllipsize(where);
        blackFigText.setEllipsize(where);
    }

    private void updateButtons() {
        boolean largeButtons = settings.getBoolean("largeButtons", false);
        Resources r = getResources();
        int bWidth  = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, largeButtons ? 28 : 24, r.getDisplayMetrics()));
        int bHeight = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, largeButtons ? 28 : 24, r.getDisplayMetrics()));

        setButtonData(custom1Button, bWidth, bHeight, custom1ButtonActions.getIcon());
        setButtonData(custom2Button, bWidth, bHeight, custom2ButtonActions.getIcon());
        setButtonData(undoButton, bWidth, bHeight, R.raw.left);
        setButtonData(redoButton, bWidth, bHeight, R.raw.right);

        custom1Button.setContentDescription(custom1ButtonActions.getLabel(this, R.string.nav_action_flip));
        custom2Button.setContentDescription(custom2ButtonActions.getLabel(this, R.string.nav_action_action));

        updateNavItemsState();
    }

    private void updateNavItemsState() {
        int iconColor = com.google.android.material.color.MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFF49454F);
        updateSingleNavItem(custom2Pill, custom2Button, iconColor);
        updateSingleNavItem(custom1Pill, custom1Button, iconColor);
        updateSingleNavItem(undoPill, undoButton, iconColor);
        updateSingleNavItem(redoPill, redoButton, iconColor);
    }

    private void updateSingleNavItem(View pill, ImageButton button, int iconColor) {
        if (pill != null) {
            pill.setBackgroundResource(R.drawable.nav_indicator_pill);
        }
        if (button != null) {
            button.setColorFilter(iconColor, android.graphics.PorterDuff.Mode.SRC_IN);
        }
    }

    @SuppressWarnings("deprecation")
    private void setButtonData(ImageButton button, int bWidth, int bHeight, int svgResId) {
        if (button == null)
            return;
        SVG svg = null;
        try {
            svg = SVG.getFromResource(getResources(), svgResId);
        } catch (SVGParseException ignore) {
        }
        button.setImageDrawable(svg != null ? new SVGPictureDrawable(svg) : null);
        button.setBackground(null);

        LayoutParams lp = button.getLayoutParams();
        if (lp != null) {
            lp.height = bHeight;
            lp.width = bWidth;
            if (lp instanceof FrameLayout.LayoutParams) {
                ((FrameLayout.LayoutParams) lp).gravity = Gravity.CENTER;
            }
            button.setLayoutParams(lp);
        }
        button.setPadding(0, 0, 0, 0);
        button.setScaleType(ScaleType.FIT_CENTER);
    }

    @SuppressLint("Wakelock")
    private synchronized void setWakeLock(boolean enableLock) {
        if (enableLock)
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void setEngine(String engine) {
        if (!storageAvailable()) {
            if (!"stockfish".equals(engine) && !"cuckoochess".equals(engine))
                engine = "stockfish";
        }
        ctrl.setEngine(engine);
        setEngineTitle(engine, ctrl.eloData().getEloToUse());
    }

    private void setEngineTitle(String engine, int elo) {
        String eName = "";
        if (EngineUtil.isOpenExchangeEngine(engine)) {
            String engineFileName = new File(engine).getName();
            ChessEngineResolver resolver = new ChessEngineResolver(this);
            List<ChessEngine> engines = resolver.resolveEngines();
            for (ChessEngine ce : engines) {
                if (EngineUtil.openExchangeFileName(ce).equals(engineFileName)) {
                    eName = ce.getName();
                    break;
                }
            }
        } else if (engine.contains("/")) {
            int idx = engine.lastIndexOf('/');
            eName = engine.substring(idx + 1);
        } else {
            eName = getString("cuckoochess".equals(engine) ?
                              R.string.cuckoochess_engine :
                              R.string.stockfish_engine);
        }
        if (ctrl != null && !ctrl.analysisMode())
            if (elo != Integer.MAX_VALUE)
                eName = String.format(Locale.US, "%s: %d", eName, elo);
        engineTitleText.setText(eName);
    }

    /** Update center field in second header line. */
    public final void updateTimeControlTitle() {
        int[] tmpInfo = ctrl.getTimeLimit();
        StringBuilder sb = new StringBuilder();
        int tc = tmpInfo[0];
        int mps = tmpInfo[1];
        int inc = tmpInfo[2];
        if (mps > 0) {
            sb.append(mps);
            sb.append("/");
        }
        sb.append(timeToString(tc));
        if ((inc > 0) || (mps <= 0)) {
            sb.append("+");
            sb.append(tmpInfo[2] / 1000);
        }
        summaryTitleText.setText(sb.toString());
    }

    @Override
    public void updateEngineTitle(int elo) {
        String engine = settings.getString("engine", "stockfish");
        setEngineTitle(engine, elo);
    }

    @Override
    public void updateMaterialDifferenceTitle(Util.MaterialDiff diff) {
        whiteFigText.setText(diff.white);
        blackFigText.setText(diff.black);
    }

    private void setBookOptions() {
        BookOptions options = new BookOptions(bookOptions);
        if (options.filename.isEmpty())
            options.filename = "internal:";
        if (!options.filename.endsWith(":")) {
            String sep = File.separator;
            if (!options.filename.startsWith(sep)) {
                File extDir = Environment.getExternalStorageDirectory();
                options.filename = extDir.getAbsolutePath() + sep + bookDir + sep + options.filename;
            }
        }
        ctrl.setBookOptions(options);
    }

    private boolean egtbForceReload = false;

    private void setEngineOptions(boolean restart) {
        computeNetEngineID();
        ctrl.setEngineOptions(new EngineOptions(engineOptions), restart);
        Probe.getInstance().setPath(engineOptions.gtbPath, engineOptions.rtbPath,
                                    egtbForceReload);
        egtbForceReload = false;
    }

    private void computeNetEngineID() {
        String id = "";
        try {
            String engine = settings.getString("engine", "stockfish");
            if (EngineUtil.isNetEngine(engine)) {
                String[] lines = FileUtil.readFile(engine);
                if (lines.length >= 3)
                    id = lines[1] + ":" + lines[2];
            }
        } catch (IOException ignore) {
        }
        engineOptions.networkID = id;
    }

    void setEgtbHints(int sq) {
        if (!engineOptions.hints || (sq < 0)) {
            cb.setSquareDecorations(null);
            return;
        }

        Probe probe = Probe.getInstance();
        ArrayList<Pair<Integer,ProbeResult>> x = probe.movePieceProbe(cb.pos, sq);
        if (x == null) {
            cb.setSquareDecorations(null);
            return;
        }

        ArrayList<SquareDecoration> sd = new ArrayList<>();
        for (Pair<Integer,ProbeResult> p : x)
            sd.add(new SquareDecoration(p.first, p.second));
        cb.setSquareDecorations(sd);
    }

    private class DrawerItem {
        DrawerItemId id;
        private int resId; // Item string resource id
        private int iconId;

        DrawerItem(DrawerItemId id, int resId, int iconId) {
            this.id = id;
            this.resId = resId;
            this.iconId = iconId;
        }

        @Override
        public String toString() {
            return getString(resId);
        }
    }

    private enum DrawerItemId {
        NEW_GAME,
        SET_STRENGTH,
        EDIT_BOARD,
        SCAN,
        AR_SCAN,
        SETTINGS,
        FILE_MENU,
        RESIGN,
        FORCE_MOVE,
        DRAW,
        SELECT_BOOK,
        MANAGE_ENGINES,
        SET_COLOR_THEME,
        ABOUT,
    }

    /** Initialize the drawer part of the user interface. */
    private void initDrawers() {
        drawerLayout = findViewById(R.id.drawer_layout);
        leftDrawer = findViewById(R.id.left_drawer);
        rightDrawer = findViewById(R.id.right_drawer);
        leftDrawer.setChoiceMode(ListView.CHOICE_MODE_NONE);
        rightDrawer.setChoiceMode(ListView.CHOICE_MODE_NONE);

        final DrawerItem[] leftItems = new DrawerItem[] {
            new DrawerItem(DrawerItemId.NEW_GAME, R.string.option_new_game, R.drawable.ic_new_game),
            new DrawerItem(DrawerItemId.SET_STRENGTH, R.string.set_engine_strength, R.drawable.ic_strength),
            new DrawerItem(DrawerItemId.EDIT_BOARD, R.string.option_edit_board, R.drawable.ic_edit_board),
            new DrawerItem(DrawerItemId.SCAN, R.string.option_scan, R.drawable.ic_scan),
            new DrawerItem(DrawerItemId.AR_SCAN, R.string.option_ar_scan, R.drawable.ic_scan),
            new DrawerItem(DrawerItemId.FILE_MENU, R.string.option_file, R.drawable.ic_folder),
            new DrawerItem(DrawerItemId.SELECT_BOOK, R.string.option_select_book, R.drawable.ic_book),
            new DrawerItem(DrawerItemId.MANAGE_ENGINES, R.string.option_manage_engines, R.drawable.ic_engine),
            new DrawerItem(DrawerItemId.SET_COLOR_THEME, R.string.option_color_theme, R.drawable.ic_palette),
            new DrawerItem(DrawerItemId.SETTINGS, R.string.option_settings, R.drawable.ic_settings),
            new DrawerItem(DrawerItemId.ABOUT, R.string.option_about, R.drawable.ic_info),
        };
        final int iconPadding = Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 16, getResources().getDisplayMetrics()));

        ArrayAdapter<DrawerItem> leftAdapter = new ArrayAdapter<DrawerItem>(this,
                R.layout.drawer_list_item, leftItems) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                DrawerItem di = getItem(position);
                if (di != null && di.iconId != 0) {
                    view.setCompoundDrawablesRelativeWithIntrinsicBounds(di.iconId, 0, 0, 0);
                    view.setCompoundDrawablePadding(iconPadding);
                }
                return view;
            }
        };
        leftDrawer.setAdapter(leftAdapter);
        leftDrawer.setOnItemClickListener((parent, view, position, id) -> {
            DrawerItem di = leftItems[position];
            handleDrawerSelection(di.id);
        });

        final DrawerItem[] rightItems = new DrawerItem[] {
            new DrawerItem(DrawerItemId.RESIGN, R.string.option_resign_game, R.drawable.ic_flag),
            new DrawerItem(DrawerItemId.FORCE_MOVE, R.string.option_force_computer_move, R.drawable.ic_play),
            new DrawerItem(DrawerItemId.DRAW, R.string.option_draw, R.drawable.ic_handshake),
        };
        ArrayAdapter<DrawerItem> rightAdapter = new ArrayAdapter<DrawerItem>(this,
                R.layout.drawer_list_item, rightItems) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                DrawerItem di = getItem(position);
                if (di != null && di.iconId != 0) {
                    view.setCompoundDrawablesRelativeWithIntrinsicBounds(di.iconId, 0, 0, 0);
                    view.setCompoundDrawablePadding(iconPadding);
                }
                return view;
            }
        };
        rightDrawer.setAdapter(rightAdapter);
        rightDrawer.setOnItemClickListener((parent, view, position, id) -> {
            DrawerItem di = rightItems[position];
            handleDrawerSelection(di.id);
        });
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        drawerLayout.openDrawer(Gravity.LEFT);
        return false;
    }

    /** React to a selection in the left/right drawers. */
    private void handleDrawerSelection(DrawerItemId id) {
        drawerLayout.closeDrawer(Gravity.LEFT);
        drawerLayout.closeDrawer(Gravity.RIGHT);
        leftDrawer.clearChoices();
        rightDrawer.clearChoices();

        setAutoMode(AutoMode.OFF);

        switch (id) {
        case NEW_GAME:
            showDialog(NEW_GAME_DIALOG);
            break;
        case SET_STRENGTH:
            reShowDialog(SET_STRENGTH_DIALOG);
            break;
        case EDIT_BOARD:
            startEditBoard(ctrl.getFEN());
            break;
        case AR_SCAN:
            startActivity(new Intent(this, org.petero.droidfish.activities.ArScanActivity.class));
            ctrl.setAnalysisSuspended(true);
            break;
        case SCAN: {
            Intent i = new Intent(DroidFish.this, org.petero.droidfish.activities.ScanActivity.class);
            startActivityForResult(i, RESULT_EDITBOARD);
            break;
        }
        case SETTINGS: {
            Intent i = new Intent(DroidFish.this, Preferences.class);
            startActivityForResult(i, RESULT_SETTINGS);
            break;
        }
        case FILE_MENU:
            tabs.setSelectedItemId(R.id.tab_file);
            break;
        case RESIGN:
            if (ctrl.humansTurn())
                ctrl.resignGame();
            break;
        case FORCE_MOVE:
            ctrl.stopSearch();
            break;
        case DRAW:
            if (ctrl.humansTurn()) {
                if (ctrl.claimDrawIfPossible())
                    ctrl.stopPonder();
                else
                    DroidFishApp.toast(R.string.offer_draw, Toast.LENGTH_SHORT);
            }
            break;
        case SELECT_BOOK:
            if (storageAvailable())
                reShowDialog(SELECT_BOOK_DIALOG);
            break;
        case MANAGE_ENGINES:
            if (storageAvailable())
                reShowDialog(MANAGE_ENGINES_DIALOG);
            else
                reShowDialog(SELECT_ENGINE_DIALOG_NOMANAGE);
            break;
        case SET_COLOR_THEME:
            showDialog(SET_COLOR_THEME_DIALOG);
            break;
        case ABOUT:
            showDialog(ABOUT_DIALOG);
            break;
        }
    }

    static private final int RESULT_EDITBOARD   =  0;
    static private final int RESULT_SETTINGS    =  1;
    static private final int RESULT_LOAD_PGN    =  2;
    static private final int RESULT_LOAD_FEN    =  3;
    static private final int RESULT_SAVE_PGN    =  4;
    static private final int RESULT_SELECT_SCID =  5;
    static private final int RESULT_OI_PGN_SAVE =  6;
    static private final int RESULT_OI_PGN_LOAD =  7;
    static private final int RESULT_OI_FEN_LOAD =  8;
    static private final int RESULT_GET_FEN     =  9;
    static private final int RESULT_EDITOPTIONS = 10;

    private void startEditBoard(String fen) {
        Intent i = new Intent(DroidFish.this, EditBoard.class);
        i.setAction(fen);
        startActivityForResult(i, RESULT_EDITBOARD);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        switch (requestCode) {
        case RESULT_SETTINGS:
            handlePrefsChange();
            break;
        case RESULT_EDITBOARD:
            if (resultCode == RESULT_OK) {
                try {
                    String fen = data.getAction();
                    ctrl.setFENOrPGN(fen, true);
                    showBoard();
                    if (data.hasExtra("boardFlipped")) {
                        boardFlipped = data.getBooleanExtra("boardFlipped", false);
                        setBooleanPref("boardFlipped", boardFlipped);
                        cb.setFlipped(boardFlipped);
                    } else {
                        setBoardFlip(false);
                    }
                } catch (ChessParseError ignore) {
                }
            }
            break;
        case RESULT_LOAD_PGN:
            if (resultCode == RESULT_OK) {
                try {
                    String pgnToken = data.getAction();
                    String pgn = cache.retrieveString(pgnToken);
                    int modeNr = ctrl.getGameMode().getModeNr();
                    if ((modeNr != GameMode.ANALYSIS) && (modeNr != GameMode.EDIT_GAME))
                        newGameMode(GameMode.EDIT_GAME);
                    ctrl.setFENOrPGN(pgn, false);
                    finishImport(false);
                    setBoardFlip(true);
                } catch (ChessParseError e) {
                    DroidFishApp.toast(getParseErrString(e), Toast.LENGTH_SHORT);
                }
            }
            pendingFile = null;
            break;
        case RESULT_SAVE_PGN:
            if (resultCode == RESULT_OK) {
                long hash = data.getLongExtra("org.petero.droidfish.treeHash", -1);
                ctrl.setLastSaveHash(hash);
            }
            break;
        case RESULT_SELECT_SCID:
            if (resultCode == RESULT_OK) {
                String pathName = data.getAction();
                if (pathName != null) {
                    Editor editor = settings.edit();
                    editor.putString("currentScidFile", pathName);
                    editor.putInt("currFT", FT_SCID);
                    editor.apply();
                    Intent i = new Intent(DroidFish.this, LoadScid.class);
                    i.setAction("org.petero.droidfish.loadScid");
                    i.putExtra("org.petero.droidfish.pathname", pathName);
                    startActivityForResult(i, RESULT_LOAD_PGN);
                }
            }
            break;
        case RESULT_OI_PGN_LOAD:
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                String pathName = FileUtil.getFilePathFromUri(this, data.getData());
                if (pathName != null)
                    loadPGNFromFile(pathName);
            }
            break;
        case RESULT_OI_PGN_SAVE:
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                String pathName = FileUtil.getFilePathFromUri(this, data.getData());
                if (pathName != null) {
                    if ((pathName.length() > 0) && !pathName.contains("."))
                        pathName += ".pgn";
                    savePGNToFile(pathName);
                }
            }
            break;
        case RESULT_OI_FEN_LOAD:
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                String pathName = FileUtil.getFilePathFromUri(this, data.getData());
                if (pathName != null)
                    loadFENFromFile(pathName);
            }
            break;
        case RESULT_GET_FEN:
            if (resultCode == RESULT_OK && data != null) {
                String fen = data.getStringExtra(Intent.EXTRA_TEXT);
                if (fen == null && data.getData() != null) {
                    String pathName = FileUtil.getFilePathFromUri(this, data.getData());
                    loadFENFromFile(pathName);
                } else {
                    setFenHelper(fen, true);
                }
            }
            break;
        case RESULT_LOAD_FEN:
            if (resultCode == RESULT_OK) {
                String fen = data.getAction();
                setFenHelper(fen, false);
            }
            pendingFile = null;
            break;
        case RESULT_EDITOPTIONS:
            if (resultCode == RESULT_OK) {
                @SuppressWarnings("unchecked")
                Map<String,String> uciOpts =
                    (Map<String,String>)data.getSerializableExtra("org.petero.droidfish.ucioptions");
                ctrl.setEngineUCIOptions(uciOpts);
            }
            break;
        }
    }

    /** Set new game mode. */
    private void newGameMode(int gameModeType) {
        Editor editor = settings.edit();
        String gameModeStr = String.format(Locale.US, "%d", gameModeType);
        editor.putString("gameMode", gameModeStr);
        editor.apply();
        gameMode = new GameMode(gameModeType);
        maybeAutoModeOff(gameMode);
        updateModeViews();
        ctrl.setGameMode(gameMode);
    }

    private void updateModeViews() {
        renderHome();
        boolean isAnalysis = (gameMode != null && gameMode.analysisMode());
        boolean players = gameMode != null && NavigationState.board(gameMode.getModeNr()) == MainDestination.PLAY
                && findViewById(R.id.near_player) != null;
        findViewById(R.id.opening_title).setVisibility(isAnalysis ? View.VISIBLE : View.GONE);
        engineTitleText.setVisibility(isAnalysis ? View.GONE : View.VISIBLE);
        whiteTitleText.setVisibility(isAnalysis || players ? View.GONE : View.VISIBLE);
        blackTitleText.setVisibility(whiteTitleText.getVisibility());
        if (findViewById(R.id.near_player) != null) {
            findViewById(R.id.near_player).setVisibility(players ? View.VISIBLE : View.GONE);
            findViewById(R.id.far_player).setVisibility(players ? View.VISIBLE : View.GONE);
        }
        if (status != null) {
            status.setVisibility(isAnalysis ? View.GONE : View.VISIBLE);
        }
        if (evaluationBar != null) {
            evaluationBar.setVisibility(isAnalysis ? View.VISIBLE : View.GONE);
            if (isAnalysis && cb != null) {
                evaluationBar.setFlipped(cb.flipped);
            }
        }
        updateMoveClassificationState();
    }

    private String getParseErrString(ChessParseError e) {
        if (e.resourceId == -1)
            return e.getMessage();
        else
            return getString(e.resourceId);
    }

    private int nameMatchScore(String name, String match) {
        if (name == null)
            return 0;
        String lName = name.toLowerCase(Locale.US);
        String lMatch = match.toLowerCase(Locale.US);
        if (name.equals(match))
            return 6;
        if (lName.equals(lMatch))
            return 5;
        if (name.startsWith(match))
            return 4;
        if (lName.startsWith(lMatch))
            return 3;
        if (name.contains(match))
            return 2;
        if (lName.contains(lMatch))
            return 1;
        return 0;
    }

    private void setBoardFlip() {
        setBoardFlip(false);
    }

    /** Set a boolean preference setting. */
    private void setBooleanPref(String name, boolean value) {
        Editor editor = settings.edit();
        editor.putBoolean(name, value);
        editor.apply();
    }

    /** Toggle a boolean preference setting. Return new value. */
    private boolean toggleBooleanPref(String name) {
        boolean value = !settings.getBoolean(name, false);
        setBooleanPref(name, value);
        return value;
    }

    private void setBoardFlip(boolean matchPlayerNames) {
        boolean flipped = boardFlipped;
        if (playerNameFlip && matchPlayerNames && (ctrl != null)) {
            final TreeMap<String,String> headers = new TreeMap<>();
            ctrl.getHeaders(headers);
            int whiteMatch = nameMatchScore(headers.get("White"), playerName);
            int blackMatch = nameMatchScore(headers.get("Black"), playerName);
            if (( flipped && (whiteMatch > blackMatch)) ||
                (!flipped && (whiteMatch < blackMatch))) {
                flipped = !flipped;
                boardFlipped = flipped;
                setBooleanPref("boardFlipped", flipped);
            }
        }
        if (autoSwapSides) {
            if (gameMode.analysisMode()) {
                flipped = !cb.pos.whiteMove;
            } else if (gameMode.playerWhite() && gameMode.playerBlack()) {
                flipped = !cb.pos.whiteMove;
            } else if (gameMode.playerWhite()) {
                flipped = false;
            } else if (gameMode.playerBlack()) {
                flipped = true;
            } else { // two computers
                flipped = !cb.pos.whiteMove;
            }
        }
        cb.setFlipped(flipped);
        updatePlayerRows();
        if (evaluationBar != null) {
            evaluationBar.setFlipped(flipped);
        }
    }

    @Override
    public void setSelection(int sq) {
        cb.setSelection(cb.highlightLastMove ? sq : -1);
        cb.userSelectedSquare = false;
        setEgtbHints(sq);
    }

    @Override
    public void setStatus(GameStatus s) {
        String str;
        switch (s.state) {
        case ALIVE:
            str = Integer.valueOf(s.moveNr).toString();
            if (s.white)
                str += ". " + getString(R.string.whites_move);
            else
                str += "... " + getString(R.string.blacks_move);
            if (s.ponder) str += " (" + getString(R.string.ponder) + ")";
            if (s.thinking) str += " (" + getString(R.string.thinking) + ")";
            if (s.analyzing) str += " (" + getString(R.string.analyzing) + ")";
            break;
        case WHITE_MATE:
            str = getString(R.string.white_mate);
            break;
        case BLACK_MATE:
            str = getString(R.string.black_mate);
            break;
        case WHITE_STALEMATE:
        case BLACK_STALEMATE:
            str = getString(R.string.stalemate);
            break;
        case DRAW_REP: {
            str = getString(R.string.draw_rep);
            if (s.drawInfo.length() > 0)
                str = str + " [" + s.drawInfo + "]";
            break;
        }
        case DRAW_50: {
            str = getString(R.string.draw_50);
            if (s.drawInfo.length() > 0)
                str = str + " [" + s.drawInfo + "]";
            break;
        }
        case DRAW_NO_MATE:
            str = getString(R.string.draw_no_mate);
            break;
        case DRAW_AGREE:
            str = getString(R.string.draw_agree);
            break;
        case RESIGN_WHITE:
            str = getString(R.string.resign_white);
            break;
        case RESIGN_BLACK:
            str = getString(R.string.resign_black);
            break;
        default:
            throw new RuntimeException();
        }
        setStatusString(str);
        updateOpeningTitle();
        updateMoveClassificationState();
    }

    private void openExplorer() {
        if (ctrl == null || !gameMode.analysisMode()) return;
        setAutoMode(AutoMode.OFF);
        String fen = ctrl.getFEN();
        TextView title = findViewById(R.id.opening_title);
        if (explorer != null) explorer.dismiss();
        explorer = new OpeningExplorer(this, fen, title.getText(), uci -> {
            Move move = TextIO.UCIstringToMove(uci);
            Position pos = new Position(ctrl.getGame().currPos());
            if (!gameMode.analysisMode() || !fen.equals(ctrl.getFEN()) || move == null ||
                    !MoveGen.instance.legalMoves(pos).contains(move)) {
                DroidFishApp.toast(getString(R.string.explore_changes), Toast.LENGTH_SHORT);
                return;
            }
            ctrl.makeHumanMove(move, true);
        });
        explorer.show();
    }

    private void updateOpeningTitle() {
        if (gameMode == null || !gameMode.analysisMode() || cb == null || cb.pos == null) return;
        TextView opening = findViewById(R.id.opening_title);
        String name = getString(R.string.home_position);
        if ((mEcoHints == ECO_HINTS_ALWAYS || (mEcoHints == ECO_HINTS_AUTO && distToEcoTree <= 10))
                && ecoInfoStr != null && !ecoInfoStr.isEmpty())
            name = Html.fromHtml(ecoInfoStr).toString();
        String turn = getString(cb.pos.whiteMove ? R.string.whites_move : R.string.blacks_move);
        String caption = turn + "  \u00b7  " + name;
        if (!caption.contentEquals(opening.getText())) {
            opening.setText(caption);
            opening.setContentDescription(getString(R.string.explore_action, caption));
        }
    }

    private void updatePlayerRows() {
        TextView near = findViewById(R.id.near_player);
        if (near == null || cb == null || cb.pos == null || gameMode == null || NavigationState.board(gameMode.getModeNr()) != MainDestination.PLAY)
            return;
        TextView far = findViewById(R.id.far_player);
        TextView white = cb.flipped ? far : near;
        TextView black = cb.flipped ? near : far;
        white.setText(whiteTitleText.getText());
        black.setText(blackTitleText.getText());
        white.setTypeface(null, cb.pos.whiteMove ? Typeface.BOLD : Typeface.NORMAL);
        black.setTypeface(null, cb.pos.whiteMove ? Typeface.NORMAL : Typeface.BOLD);
        white.setBackgroundResource(cb.pos.whiteMove ? R.color.md_theme_primaryContainer : android.R.color.transparent);
        black.setBackgroundResource(!cb.pos.whiteMove ? R.color.md_theme_primaryContainer : android.R.color.transparent);
    }

    private void setStatusString(String str) {
        status.setText(str);
    }

    private void refreshCoach() {
        if (coach == null || history == null) return;
        boolean visible = navigation.onBoard() && !fullNotation && gameMode != null &&
                gameMode.analysisMode() && !cb.blindMode;
        TextView label = findViewById(R.id.modeItem);
        coach.bind(ctrl, visible, label.getText(), history.canRedo());
    }

    private void updateNotationLayout() {
        findViewById(R.id.move_strip).setVisibility(fullNotation ? View.GONE : View.VISIBLE);
        moveListScroll.setVisibility(fullNotation ? View.VISIBLE : View.GONE);
        ImageButton toggle = findViewById(R.id.history_toggle);
        toggle.setImageResource(fullNotation ? R.drawable.ic_swap_horiz : R.drawable.ic_history_list);
        toggle.setContentDescription(getString(fullNotation ? R.string.history_compact : R.string.history_full));
        android.widget.RelativeLayout.LayoutParams params =
                (android.widget.RelativeLayout.LayoutParams) thinkingScroll.getLayoutParams();
        params.addRule(android.widget.RelativeLayout.ALIGN_PARENT_BOTTOM,
                fullNotation ? android.widget.RelativeLayout.TRUE : 0);
        thinkingScroll.setLayoutParams(params);
    }

    @Override
    public void moveListUpdated() {
        if (ctrl != null && ctrl.getGame() != null) {
            String current = history.update(ctrl.getGame().tree, autoScrollMoveList && !fullNotation);
            TextView label = findViewById(R.id.modeItem);
            label.setText(current);
            label.setContentDescription(current + ", " + getString(R.string.select_game_mode));
        }
        refreshCoach();
        if (!fullNotation) return;
        moveList.setText(gameTextListener.getText());
        int currPos = gameTextListener.getCurrPos();
        int line = moveList.getLineForOffset(currPos);
        if (line >= 0 && autoScrollMoveList) {
            int y = moveList.getLineStartY(line - 1);
            moveListScroll.scrollTo(0, y);
        }
    }

    @Override
    public boolean whiteBasedScores() {
        return mWhiteBasedScores;
    }

    @Override
    public boolean ponderMode() {
        return mPonderMode;
    }

    @Override
    public String playerName() {
        return playerName;
    }

    @Override
    public boolean discardVariations() {
        return discardVariations;
    }

    /** Report a move made that is a candidate for GUI animation. */
    public void setAnimMove(Position sourcePos, Move move, boolean forward) {
        if (animateMoves && (move != null))
            cb.setAnimMove(sourcePos, move, forward);
    }

    @Override
    public void setPosition(Position pos, String variantInfo, ArrayList<Move> variantMoves) {
        variantStr = variantInfo;
        this.variantMoves = variantMoves;
        if (!pos.equals(cb.pos)) {
            handlerTimer.removeCallbacks(checkAnalysis);
            analysisComplete = false;
            if (tabs != null && navigation.onBoard()) updateBoardAction();
            thinkingStr1 = thinkingStr2 = ecoInfoStr = bookInfoStr = "";
            pvMoves = new ArrayList<>();
            bookMoves = null;
        }
        cb.setPosition(pos);
        if (gameMode.analysisMode() && analysisPaused && ctrl.getGame() != null) {
            org.petero.droidfish.book.EcoDb.Result eco =
                    org.petero.droidfish.book.EcoDb.getInstance().getEco(ctrl.getGame().tree);
            ecoInfoStr = eco.getName();
            distToEcoTree = eco.distToEcoTree;
        }
        setBoardFlip();
        updateThinkingInfo();
        setEgtbHints(cb.getSelectedSquare());
        if (ctrl != null && ctrl.getGame() != null && ctrl.getGame().tree != null) {
            Game.GameState gameState = ctrl.getGame().getGameState();
            boolean isMate = (gameState == Game.GameState.WHITE_MATE || gameState == Game.GameState.BLACK_MATE);
            if (!isMate && pos != null && MoveGen.inCheck(pos) && MoveGen.instance.legalMoves(pos).isEmpty()) {
                isMate = true;
            }
            boolean isStalemate = (gameState == Game.GameState.WHITE_STALEMATE || gameState == Game.GameState.BLACK_STALEMATE);
            if (!isStalemate && pos != null && !MoveGen.inCheck(pos) && MoveGen.instance.legalMoves(pos).isEmpty()) {
                isStalemate = true;
            }

            GameTree.Node currNode = ctrl.getGame().tree.currentNode;
            if (isMate) {
                boolean whiteWin;
                if (gameState == Game.GameState.WHITE_MATE) {
                    whiteWin = true;
                } else if (gameState == Game.GameState.BLACK_MATE) {
                    whiteWin = false;
                } else {
                    whiteWin = (pos != null) ? !pos.whiteMove : true;
                }
                hasEval = true;
                evalWhiteScore = whiteWin ? 30000 : -30000;
                evalIsMate = true;
                evalMateMoves = 0;
                if (currNode != null) {
                    currNode.evalScore = evalWhiteScore;
                    currNode.evalIsMate = true;
                    currNode.evalMateMoves = 0;
                }
            } else if (isStalemate) {
                hasEval = true;
                evalWhiteScore = 0;
                evalIsMate = false;
                evalMateMoves = 0;
                if (currNode != null) {
                    currNode.evalScore = 0;
                    currNode.evalIsMate = false;
                    currNode.evalMateMoves = 0;
                }
            } else if (currNode != null && currNode.evalScore != Integer.MIN_VALUE) {
                hasEval = true;
                evalWhiteScore = currNode.evalScore;
                evalIsMate = currNode.evalIsMate;
                evalMateMoves = currNode.evalMateMoves;
            } else {
                hasEval = false;
            }
        } else {
            hasEval = false;
        }
        if (evaluationBar != null) {
            evaluationBar.setEvaluation(evalWhiteScore, evalIsMate, evalMateMoves, hasEval, cb != null && cb.flipped);
        }
        updateMoveClassificationState();
    }

    private String thinkingStr1 = "";
    private String thinkingStr2 = "";
    private String bookInfoStr = "";
    private String ecoInfoStr = "";
    private int distToEcoTree = 0;
    private String variantStr = "";
    private ArrayList<ArrayList<Move>> pvMoves = new ArrayList<>();
    private ArrayList<Move> bookMoves = null;
    private ArrayList<Move> variantMoves = null;

    @Override
    public void setThinkingInfo(ThinkingInfo ti) {
        if (ctrl != null && ti.id != ctrl.getSearchId()) {
            return;
        }
        thinkingStr1 = ti.pvStr;
        thinkingStr2 = ti.statStr;
        bookInfoStr = ti.bookInfo;
        ecoInfoStr = ti.eco;
        distToEcoTree = ti.distToEcoTree;
        pvMoves = ti.pvMoves;
        bookMoves = ti.bookMoves;

        if (ctrl != null && ctrl.getGame() != null) {
            Game.GameState gs = ctrl.getGame().getGameState();
            if (gs == Game.GameState.WHITE_MATE || gs == Game.GameState.BLACK_MATE) {
                updateThinkingInfo();
                return;
            }
        }

        if (ti.hasScore) {
            if (gameMode.analysisMode() && !analysisPaused && navigation.onBoard()) {
                if (analysisComplete) {
                    analysisComplete = false;
                    updateBoardAction();
                }
                handlerTimer.removeCallbacks(checkAnalysis);
                handlerTimer.postDelayed(checkAnalysis, 700);
            }
            hasEval = true;
            evalWhiteScore = ti.whiteScore;
            evalIsMate = ti.isMate;
            evalMateMoves = ti.mateMoves;
            if (ctrl != null && ctrl.getGame() != null && ctrl.getGame().tree != null) {
                GameTree.Node currNode = ctrl.getGame().tree.currentNode;
                if (currNode != null) {
                    currNode.evalScore = ti.whiteScore;
                    currNode.evalIsMate = ti.isMate;
                    currNode.evalMateMoves = ti.mateMoves;
                    currNode.hasSecondScore = ti.hasSecondScore;
                    currNode.secondScore = ti.secondScore;
                    currNode.secondIsMate = ti.secondIsMate;
                    currNode.secondMateMoves = ti.secondMateMoves;
                    if (ti.pvMoves != null && !ti.pvMoves.isEmpty()) {
                        ArrayList<Move> pv0 = ti.pvMoves.get(0);
                        if (pv0 != null && !pv0.isEmpty() && pv0.get(0) != null) {
                            currNode.bestMove = pv0.get(0);
                        }
                    }
                }
            }
            if (evaluationBar != null) {
                evaluationBar.setEvaluation(evalWhiteScore, evalIsMate, evalMateMoves, hasEval, cb != null && cb.flipped);
            }
        }
        updateThinkingInfo();

        if (ctrl.computerBusy()) {
            lastComputationMillis = System.currentTimeMillis();
        } else {
            lastComputationMillis = 0;
        }
        updateNotification();
        updateMoveClassificationState();
    }

    // An engine may stop without sending a final score.
    private final Runnable checkPendingClassification = new Runnable() {
        @Override public void run() {
            if (waitingForScore())
                handlerTimer.postDelayed(this, 300);
            else
                clearPendingClassification();
        }
    };

    private boolean waitingForScore() {
        return navigation.onBoard() && !analysisPaused && !analysisComplete &&
                ctrl != null && ctrl.analysisRequested();
    }

    private void clearPendingClassification() {
        handlerTimer.removeCallbacks(checkPendingClassification);
        if (cb != null) cb.clearLoadingClassification();
    }

    private void updateMoveClassificationState() {
        handlerTimer.removeCallbacks(checkPendingClassification);
        if (cb == null)
            return;
        boolean active = mShowMoveClassifications && (gameMode != null) && gameMode.analysisMode();
        cb.setShowMoveClassifications(active);
        if (!active || ctrl == null || ctrl.getGame() == null) {
            cb.setMoveClassification(null, MoveClassification.NONE);
            return;
        }
        Move lastMove = ctrl.getGame().getLastMove();
        if (lastMove == null) {
            cb.setMoveClassification(null, MoveClassification.NONE);
            return;
        }

        GameTree.Node currNode = (ctrl.getGame().tree != null) ? ctrl.getGame().tree.currentNode : null;
        if (currNode == null) {
            cb.setMoveClassification(lastMove, MoveClassification.NONE);
            return;
        }

        Position currPos = ctrl.getGame().currPos();
        Position prevPos = ctrl.getGame().prevPos();
        boolean isWhite = (currPos != null) ? !currPos.whiteMove : true;

        // Check if position is checkmate or stalemate
        Game.GameState gameState = ctrl.getGame().getGameState();
        boolean isMate = (gameState == Game.GameState.WHITE_MATE || gameState == Game.GameState.BLACK_MATE);
        if (!isMate && currPos != null && MoveGen.inCheck(currPos) && MoveGen.instance.legalMoves(currPos).isEmpty()) {
            isMate = true;
        }
        if (isMate) {
            boolean whiteWins;
            if (gameState == Game.GameState.WHITE_MATE) {
                whiteWins = true;
            } else if (gameState == Game.GameState.BLACK_MATE) {
                whiteWins = false;
            } else {
                whiteWins = (currPos != null) ? !currPos.whiteMove : true;
            }
            currNode.evalScore = whiteWins ? 30000 : -30000;
            currNode.evalIsMate = true;
            currNode.evalMateMoves = 0;
            hasEval = true;
            evalWhiteScore = currNode.evalScore;
            evalIsMate = true;
            evalMateMoves = 0;
            if (evaluationBar != null) {
                evaluationBar.setEvaluation(evalWhiteScore, evalIsMate, evalMateMoves, hasEval, cb != null && cb.flipped);
            }
            // Check if checkmate move was a piece sacrifice (brilliant), otherwise best move
            boolean isPieceSacrifice = false;
            if (prevPos != null && currPos != null) {
                int matBefore = MoveClassifier.getMaterialScore(prevPos);
                int matAfter = MoveClassifier.getMaterialScore(currPos);
                int moverMatChange = whiteWins ? (matAfter - matBefore) : (matBefore - matAfter);
                if (moverMatChange <= -200) {
                    isPieceSacrifice = true;
                }
            }
            MoveClassification mc = isPieceSacrifice ? MoveClassification.BRILLIANT : MoveClassification.BEST;
            currNode.moveClassification = mc;
            cb.setMoveClassification(lastMove, mc);
            return;
        }

        boolean isStalemate = (gameState == Game.GameState.WHITE_STALEMATE || gameState == Game.GameState.BLACK_STALEMATE);
        if (!isStalemate && currPos != null && !MoveGen.inCheck(currPos) && MoveGen.instance.legalMoves(currPos).isEmpty()) {
            isStalemate = true;
        }
        if (isStalemate) {
            currNode.evalScore = 0;
            currNode.evalIsMate = false;
            currNode.evalMateMoves = 0;
            hasEval = true;
        }

        if (!hasEval || currNode.evalScore == Integer.MIN_VALUE) {
            MoveClassification badge = MoveClassification.awaitingScore(
                    currNode.moveClassification, waitingForScore());
            cb.setMoveClassification(lastMove, badge);
            if (badge == MoveClassification.LOADING)
                handlerTimer.postDelayed(checkPendingClassification, 300);
            return;
        }

        GameTree.Node parentNode = currNode.getParent();
        boolean isBestMove = false;
        if (parentNode != null && parentNode.bestMove != null && lastMove.equals(parentNode.bestMove)) {
            isBestMove = true;
        }

        int evalBefore;
        boolean mateBefore = false;
        int mateMovesBefore = 0;

        int evalAfter = currNode.evalScore;
        boolean mateAfter = currNode.evalIsMate;
        int mateMovesAfter = currNode.evalMateMoves;

        if (parentNode != null && parentNode.evalScore != Integer.MIN_VALUE) {
            evalBefore = parentNode.evalScore;
            mateBefore = parentNode.evalIsMate;
            mateMovesBefore = parentNode.evalMateMoves;
        } else if (parentNode == (ctrl.getGame().tree != null ? ctrl.getGame().tree.rootNode : null)
                && ctrl.getGame().tree != null && ctrl.getGame().tree.startPos != null
                && TextIO.toFEN(ctrl.getGame().tree.startPos).equals(TextIO.startPosFEN)) {
            evalBefore = 20; // Standard chess starting position evaluation (~ +0.20)
        } else {
            // Parent evaluation was not computed. Approximate evalBefore using material swing
            // instead of blindly assuming 0.00 (which falsely turned every move in losing positions into a blunder!)
            int matBefore = (prevPos != null) ? MoveClassifier.getMaterialScore(prevPos) : 0;
            int matAfter = (currPos != null) ? MoveClassifier.getMaterialScore(currPos) : 0;
            int matDiff = matAfter - matBefore; // Material change from White's perspective
            evalBefore = evalAfter - matDiff;
            mateBefore = false;
            mateMovesBefore = 0;
        }

        // Detect piece sacrifices and material changes
        boolean isPieceSacrifice = false;
        int moverMatChange = 0;
        if (prevPos != null && currPos != null) {
            int matBefore = MoveClassifier.getMaterialScore(prevPos);
            int matAfter = MoveClassifier.getMaterialScore(currPos);
            moverMatChange = isWhite ? (matAfter - matBefore) : (matBefore - matAfter);
            if (moverMatChange <= -200) {
                isPieceSacrifice = true;
            }
        }

        // Check for second-best move evaluation for Great Move detection
        boolean hasSecondScore = false;
        int secondScore = 0;
        boolean secondIsMate = false;
        int secondMateMoves = 0;
        if (parentNode != null && parentNode.hasSecondScore) {
            if (prevPos == null || MoveGen.instance.legalMoves(prevPos).size() > 1) {
                hasSecondScore = true;
                secondScore = parentNode.secondScore;
                secondIsMate = parentNode.secondIsMate;
                secondMateMoves = parentNode.secondMateMoves;
            }
        }

        // PGN NAG override if present
        MoveClassification nagClass = null;
        if (currNode.nag > 0) {
            switch (currNode.nag) {
                case 1: nagClass = MoveClassification.GOOD; break;
                case 2: nagClass = MoveClassification.MISTAKE; break;
                case 3: nagClass = MoveClassification.BRILLIANT; break;
                case 4: nagClass = MoveClassification.BLUNDER; break;
                case 5: nagClass = MoveClassification.GOOD; break;
                case 6: nagClass = MoveClassification.INACCURACY; break;
                case 7: nagClass = MoveClassification.GREAT; break;
            }
        }

        boolean isBook = (bookInfoStr != null && !bookInfoStr.isEmpty());
        MoveClassification mc;
        if (nagClass != null) {
            mc = nagClass;
        } else {
            mc = MoveClassifier.classify(
                isBook,
                isBestMove,
                isWhite,
                evalBefore, mateBefore, mateMovesBefore,
                evalAfter, mateAfter, mateMovesAfter,
                isPieceSacrifice,
                moverMatChange,
                hasSecondScore,
                secondScore,
                secondIsMate,
                secondMateMoves
            );
        }
        currNode.moveClassification = mc;
        cb.setMoveClassification(lastMove, mc);
    }

    /** Truncate line to max "maxLen" characters. Truncates at
     *  space character if possible. */
    private String truncateLine(String line, int maxLen) {
        if (line.length() <= maxLen || maxLen <= 0)
            return line;
        int idx = line.lastIndexOf(' ', maxLen-1);
        if (idx > 0)
            return line.substring(0, idx);
        return line.substring(0, maxLen);
    }

    private void updateThinkingInfo() {
        boolean thinkingEmpty = true;
        {
            StringBuilder sb = new StringBuilder(128);
            if (mShowThinking || gameMode.analysisMode()) {
                if (!thinkingStr1.isEmpty()) {
                    if (fullPVLines) {
                        sb.append(thinkingStr1);
                    } else {
                        String[] lines = thinkingStr1.split("\n");
                        int w = thinking.getWidth();
                        for (int i = 0; i < lines.length; i++) {
                            String line = lines[i];
                            if (i > 0)
                                sb.append('\n');
                            int n = thinking.getPaint().breakText(line, true, w, null);
                            sb.append(truncateLine(lines[i], n));
                        }
                    }
                    thinkingEmpty = false;
                }
                if (mShowStats) {
                    if (!thinkingEmpty)
                        sb.append('\n');
                    sb.append(thinkingStr2);
                    if (!thinkingStr2.isEmpty()) thinkingEmpty = false;
                }
            }
            thinking.setText(sb.toString(), TextView.BufferType.SPANNABLE);
        }
        updateOpeningTitle();
        int maxDistToEcoTree = 10;
        if (!gameMode.analysisMode() && (mEcoHints == ECO_HINTS_ALWAYS ||
            (mEcoHints == ECO_HINTS_AUTO && distToEcoTree <= maxDistToEcoTree)) &&
            !ecoInfoStr.isEmpty()) {
            String s = thinkingEmpty ? "" : "<br>";
            s += ecoInfoStr;
            thinking.append(Html.fromHtml(s));
            thinkingEmpty = false;
        }
        if (mShowBookHints && !bookInfoStr.isEmpty() && ctrl.humansTurn()) {
            String s = thinkingEmpty ? "" : "<br>";
            s += Util.boldStart + getString(R.string.book) + Util.boldStop + bookInfoStr;
            thinking.append(Html.fromHtml(s));
            thinkingEmpty = false;
        }
        if (showVariationLine && (variantStr.indexOf(' ') >= 0)) {
            String s = thinkingEmpty ? "" : "<br>";
            s += Util.boldStart + getString(R.string.variation) + Util.boldStop + variantStr;
            thinking.append(Html.fromHtml(s));
            thinkingEmpty = false;
        }
        thinking.setVisibility(thinkingEmpty ? View.GONE : View.VISIBLE);

        List<Move> hints = null;
        if (mShowThinking || gameMode.analysisMode()) {
            ArrayList<ArrayList<Move>> pvMovesTmp = pvMoves;
            if (pvMovesTmp.size() == 1) {
                hints = pvMovesTmp.get(0);
            } else if (pvMovesTmp.size() > 1) {
                hints = new ArrayList<>();
                for (ArrayList<Move> pv : pvMovesTmp)
                    if (!pv.isEmpty())
                        hints.add(pv.get(0));
            }
        }
        if ((hints == null) && mShowBookHints)
            hints = bookMoves;
        if (((hints == null) || hints.isEmpty()) &&
            (variantMoves != null) && variantMoves.size() > 1) {
            hints = variantMoves;
        }
        if ((hints != null) && (hints.size() > maxNumArrows)) {
            hints = hints.subList(0, maxNumArrows);
        }
        cb.setMoveHints(hints);
    }

    static private final int PROMOTE_DIALOG = 0;
    static         final int BOARD_MENU_DIALOG = 1;
    static private final int ABOUT_DIALOG = 2;
    static private final int SELECT_BOOK_DIALOG = 4;
    static private final int SELECT_ENGINE_DIALOG = 5;
    static private final int SELECT_ENGINE_DIALOG_NOMANAGE = 6;
    static private final int SELECT_PGN_FILE_DIALOG = 7;
    static private final int SELECT_PGN_FILE_SAVE_DIALOG = 8;
    static private final int SET_COLOR_THEME_DIALOG = 9;
    static private final int GAME_MODE_DIALOG = 10;
    static private final int SELECT_PGN_SAVE_NEWFILE_DIALOG = 11;
    static private final int MOVELIST_MENU_DIALOG = 12;
    static private final int THINKING_MENU_DIALOG = 13;
    static private final int GO_BACK_MENU_DIALOG = 14;
    static private final int GO_FORWARD_MENU_DIALOG = 15;
    static private final int FILE_MENU_DIALOG = 16;
    static private final int NEW_GAME_DIALOG = 17;
    static private final int CUSTOM1_BUTTON_DIALOG = 18;
    static private final int CUSTOM2_BUTTON_DIALOG = 19;
    static private final int CUSTOM3_BUTTON_DIALOG = 20;
    static private final int MANAGE_ENGINES_DIALOG = 21;
    static private final int NETWORK_ENGINE_DIALOG = 22;
    static private final int NEW_NETWORK_ENGINE_DIALOG = 23;
    static private final int NETWORK_ENGINE_CONFIG_DIALOG = 24;
    static private final int DELETE_NETWORK_ENGINE_DIALOG = 25;
    static private final int CLIPBOARD_DIALOG = 26;
    static private final int SELECT_FEN_FILE_DIALOG = 27;
    static private final int SET_STRENGTH_DIALOG = 28;

    /** Remove and show a dialog. */
    void reShowDialog(int id) {
        removeDialog(id);
        showDialog(id);
    }

    @Override
    protected Dialog onCreateDialog(int id) {
        switch (id) {
        case NEW_GAME_DIALOG:                return newGameDialog();
        case SET_STRENGTH_DIALOG:            return setStrengthDialog();
        case PROMOTE_DIALOG:                 return promoteDialog();
        case BOARD_MENU_DIALOG:              return boardMenuDialog();
        case FILE_MENU_DIALOG:               return fileMenuDialog();
        case ABOUT_DIALOG:                   return aboutDialog();
        case SELECT_BOOK_DIALOG:             return selectBookDialog();
        case SELECT_ENGINE_DIALOG:           return selectEngineDialog(false);
        case SELECT_ENGINE_DIALOG_NOMANAGE:  return selectEngineDialog(true);
        case SELECT_PGN_FILE_DIALOG:         return selectPgnFileDialog();
        case SELECT_PGN_FILE_SAVE_DIALOG:    return selectPgnFileSaveDialog();
        case SELECT_PGN_SAVE_NEWFILE_DIALOG: return selectPgnSaveNewFileDialog();
        case SET_COLOR_THEME_DIALOG:         return setColorThemeDialog();
        case GAME_MODE_DIALOG:               return gameModeDialog();
        case MOVELIST_MENU_DIALOG:           return moveListMenuDialog();
        case THINKING_MENU_DIALOG:           return thinkingMenuDialog();
        case GO_BACK_MENU_DIALOG:            return goBackMenuDialog();
        case GO_FORWARD_MENU_DIALOG:         return goForwardMenuDialog();
        case CUSTOM1_BUTTON_DIALOG:          return makeButtonDialog(custom1ButtonActions);
        case CUSTOM2_BUTTON_DIALOG:          return makeButtonDialog(custom2ButtonActions);
        case MANAGE_ENGINES_DIALOG:          return manageEnginesDialog();
        case NETWORK_ENGINE_DIALOG:          return networkEngineDialog();
        case NEW_NETWORK_ENGINE_DIALOG:      return newNetworkEngineDialog();
        case NETWORK_ENGINE_CONFIG_DIALOG:   return networkEngineConfigDialog();
        case DELETE_NETWORK_ENGINE_DIALOG:   return deleteNetworkEngineDialog();
        case CLIPBOARD_DIALOG:               return clipBoardDialog();
        case SELECT_FEN_FILE_DIALOG:         return selectFenFileDialog();
        }
        return null;
    }

    private Dialog newGameDialog() {
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.option_new_game);
        builder.setMessage(R.string.start_new_game);
        builder.setNeutralButton(R.string.yes, (dialog, which) -> startNewGame(2));
        builder.setNegativeButton(R.string.white, (dialog, which) -> startNewGame(0));
        builder.setPositiveButton(R.string.black, (dialog, which) -> startNewGame(1));
        return builder.create();
    }

    private Dialog setStrengthDialog() {
        EloStrengthSetter m = new EloStrengthSetter();
        return m.getDialog();
    }

    /** Handle user interface to set engine strength. */
    private class EloStrengthSetter {
        private final EloData eloData = ctrl.eloData();

        private CheckBox checkBox;
        private TextView eloLabel;
        private EditText editTxt;
        private SeekBar seekBar;

        private int progressToElo(int p) {
            return eloData.minElo + p;
        }

        private int eloToProgress(int elo) {
            return elo - eloData.minElo;
        }

        private void updateText(int elo) {
            String txt = Integer.valueOf(elo).toString();
            if (!txt.equals(editTxt.getText().toString())) {
                editTxt.setText(txt);
                editTxt.setSelection(txt.length());
            }
        }

        private void updateEnabledState(boolean enabled) {
            eloLabel.setEnabled(enabled);
            editTxt.setEnabled(enabled);
            seekBar.setEnabled(enabled);
        }

        public Dialog getDialog() {
            if (!eloData.canChangeStrength()) {
                DroidFishApp.toast(R.string.engine_cannot_reduce_strength, Toast.LENGTH_LONG);
                return null;
            }
            AlertDialog.Builder builder = new MaterialAlertDialogBuilder(DroidFish.this);
            builder.setTitle(R.string.set_engine_strength);
            View content = View.inflate(DroidFish.this, R.layout.set_strength, null);
            builder.setView(content);

            checkBox = content.findViewById(R.id.strength_checkbox);
            eloLabel = content.findViewById(R.id.strength_elolabel);
            editTxt = content.findViewById(R.id.strength_edittext);
            seekBar = content.findViewById(R.id.strength_seekbar);

            checkBox.setChecked(eloData.limitStrength);
            seekBar.setMax(eloToProgress(eloData.maxElo));
            seekBar.setProgress(eloToProgress(eloData.elo));
            updateText(eloData.elo);
            updateEnabledState(eloData.limitStrength);

            checkBox.setOnCheckedChangeListener((button, isChecked) -> {
                updateEnabledState(isChecked);
            });
            seekBar.setOnSeekBarChangeListener(new OnSeekBarChangeListener() {
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) { }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) { }
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    updateText(progressToElo(progress));
                }
            });
            editTxt.addTextChangedListener(new TextWatcher() {
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    String txt = editTxt.getText().toString();
                    try {
                        int elo = Integer.parseInt(txt);
                        int p = eloToProgress(elo);
                        if (p != seekBar.getProgress())
                            seekBar.setProgress(p);
                        updateText(progressToElo(p));
                    } catch (NumberFormatException ignore) {
                    }
                }
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
                @Override
                public void afterTextChanged(Editable s) { }
            });

            builder.setNegativeButton(R.string.cancel, null);
            builder.setPositiveButton(android.R.string.ok, (dialog, which) -> {
                boolean limitStrength = checkBox.isChecked();
                int elo = progressToElo(seekBar.getProgress());
                ctrl.setStrength(limitStrength, elo);
            });

            return builder.create();
        }
    }

    private void startNewGame(int type) {
        if (type != 2) {
            int gameModeType = type == 3 ? GameMode.TWO_PLAYERS :
                    type == 0 ? GameMode.PLAYER_WHITE : GameMode.PLAYER_BLACK;
            Editor editor = settings.edit();
            String gameModeStr = String.format(Locale.US, "%d", gameModeType);
            editor.putString("gameMode", gameModeStr);
            editor.apply();
            gameMode = new GameMode(gameModeType);
        }
        TimeControlData tcData = new TimeControlData();
        tcData.setTimeControl(timeControl, movesPerSession, timeIncrement);
        navigation.back();
        speech.flushQueue();
        ctrl.newGame(gameMode, tcData);
        updateModeViews();
        ctrl.startGame();
        setBoardFlip(true);
        updateEngineTitle(ctrl.eloData().getEloToUse()); // Game mode affects Elo setting
    }

    private Dialog promoteDialog() {
        final String[] items = {
            getString(R.string.queen), getString(R.string.rook),
            getString(R.string.bishop), getString(R.string.knight)
        };
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.promote_pawn_to);
        builder.setItems(items, (dialog, item) -> ctrl.reportPromotePiece(item));
        return builder.create();
    }

    private Dialog clipBoardDialog() {
        final int COPY_GAME      = 0;
        final int COPY_POSITION  = 1;
        final int PASTE          = 2;

        setAutoMode(AutoMode.OFF);
        List<String> lst = new ArrayList<>();
        final List<Integer> actions = new ArrayList<>();
        lst.add(getString(R.string.copy_game));     actions.add(COPY_GAME);
        lst.add(getString(R.string.copy_position)); actions.add(COPY_POSITION);
        lst.add(getString(R.string.paste));         actions.add(PASTE);
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.tools_menu);
        builder.setItems(lst.toArray(new String[0]), (dialog, item) -> {
            switch (actions.get(item)) {
            case COPY_GAME: {
                String pgn = ctrl.getPGN();
                ClipboardManager clipboard = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(new ClipData("DroidFish game",
                        new String[]{ "application/x-chess-pgn", ClipDescription.MIMETYPE_TEXT_PLAIN },
                        new ClipData.Item(pgn)));
                break;
            }
            case COPY_POSITION: {
                String fen = ctrl.getFEN() + "\n";
                ClipboardManager clipboard = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(new ClipData(fen,
                        new String[]{ "application/x-chess-fen", ClipDescription.MIMETYPE_TEXT_PLAIN },
                        new ClipData.Item(fen)));
                break;
            }
            case PASTE: {
                ClipboardManager clipboard = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                ClipData clip = clipboard.getPrimaryClip();
                if (clip != null) {
                    StringBuilder fenPgn = new StringBuilder();
                    for (int i = 0; i < clip.getItemCount(); i++)
                        fenPgn.append(clip.getItemAt(i).coerceToText(getApplicationContext()));
                    try {
                        String fenPgnData = fenPgn.toString();
                        ArrayList<GameInfo> gi = PGNFile.getGameInfo(fenPgnData, 2);
                        if (gi.size() > 1) {
                            String fn = FileUtil.getFullFilePath(pgnDir, ".sharedfile.pgn");
                            try (FileOutputStream writer = new FileOutputStream(fn)) {
                                writer.write(fenPgnData.getBytes());
                                writer.close();
                                loadPGNFromFile(fn);
                            } catch (IOException ex) {
                                ctrl.setFENOrPGN(fenPgnData, true);
                            }
                        } else {
                            ctrl.setFENOrPGN(fenPgnData, true);
                        }
                        setBoardFlip(true);
                    } catch (ChessParseError e) {
                        DroidFishApp.toast(getParseErrString(e), Toast.LENGTH_SHORT);
                    }
                }
                break;
            }
            }
        });
        return builder.create();
    }

    private Dialog boardMenuDialog() {
        final int CLIPBOARD        = 0;
        final int FILEMENU         = 1;
        final int SHARE_GAME       = 2;
        final int SHARE_TEXT       = 3;
        final int SHARE_IMAG       = 4;
        final int GET_FEN          = 5;
        final int REPEAT_LAST_MOVE = 6;

        setAutoMode(AutoMode.OFF);
        List<String> lst = new ArrayList<>();
        final List<Integer> actions = new ArrayList<>();
        lst.add(getString(R.string.clipboard));     actions.add(CLIPBOARD);
        if (storageAvailable()) {
            lst.add(getString(R.string.option_file));   actions.add(FILEMENU);
        }
        lst.add(getString(R.string.share_game));         actions.add(SHARE_GAME);
        lst.add(getString(R.string.share_text));         actions.add(SHARE_TEXT);
        lst.add(getString(R.string.share_image));        actions.add(SHARE_IMAG);
        if (hasFenProvider(getPackageManager())) {
            lst.add(getString(R.string.get_fen)); actions.add(GET_FEN);
        }
        if (moveAnnounceType.startsWith("speech_")) {
            lst.add(getString(R.string.repeat_last_move)); actions.add(REPEAT_LAST_MOVE);
        }
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.tools_menu);
        builder.setItems(lst.toArray(new String[0]), (dialog, item) -> {
            switch (actions.get(item)) {
            case CLIPBOARD:
                showDialog(CLIPBOARD_DIALOG);
                break;
            case FILEMENU:
                reShowDialog(FILE_MENU_DIALOG);
                break;
            case SHARE_GAME:
                shareGameOrText(true);
                break;
            case SHARE_TEXT:
                shareGameOrText(false);
                break;
            case SHARE_IMAG:
                shareImage();
                break;
            case GET_FEN:
                getFen();
                break;
            case REPEAT_LAST_MOVE:
                speech.flushQueue();
                ctrl.repeatLastMove();
                break;
            }
        });
        return builder.create();
    }

    private void shareGameOrText(boolean game) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_WHEN_TASK_RESET);
        i.setType(game ? "application/x-chess-pgn" : "text/plain");
        String pgn = ctrl.getPGN();
        if (pgn.length() < 32768) {
            i.putExtra(Intent.EXTRA_TEXT, pgn);
        } else {
            File dir = new File(getFilesDir(), "shared");
            dir.mkdirs();
            File file = new File(dir, game ? "game.pgn" : "game.txt");
            try (FileOutputStream fos = new FileOutputStream(file);
                 OutputStreamWriter ow = new OutputStreamWriter(fos, "UTF-8")) {
                ow.write(pgn);
            } catch (IOException e) {
                DroidFishApp.toast(e.getMessage(), Toast.LENGTH_LONG);
                return;
            }
            String authority = "org.petero.droidfish.fileprovider";
            Uri uri = FileProvider.getUriForFile(this, authority, file);
            i.putExtra(Intent.EXTRA_STREAM, uri);
        }
        try {
            startActivity(Intent.createChooser(i, getString(game ? R.string.share_game :
                                                                   R.string.share_text)));
        } catch (ActivityNotFoundException ignore) {
        }
    }

    private void shareImage() {
        View v = findViewById(R.id.chessboard);
        int w = v.getWidth();
        int h = v.getHeight();
        if (w <= 0 || h <= 0)
            return;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        v.draw(c);
        File imgDir = new File(getFilesDir(), "shared");
        imgDir.mkdirs();
        File file = new File(imgDir, "screenshot.png");
        try {
            try (OutputStream os = new FileOutputStream(file)) {
                b.compress(Bitmap.CompressFormat.PNG, 100, os);
            }
        } catch (IOException e) {
            DroidFishApp.toast(e.getMessage(), Toast.LENGTH_LONG);
            return;
        }

        String authority = "org.petero.droidfish.fileprovider";
        Uri uri = FileProvider.getUriForFile(this, authority, file);

        Intent i = new Intent(Intent.ACTION_SEND);
        i.putExtra(Intent.EXTRA_STREAM, uri);
        i.setType("image/png");
        try {
            startActivity(Intent.createChooser(i, getString(R.string.share_image)));
        } catch (ActivityNotFoundException ignore) {
        }
    }

    private void loadPgnTextDialog() {
        EditText input = new EditText(this);
        input.setHint(R.string.pgn_text_hint);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setMinLines(5);
        input.setMaxLines(12);
        int margin = Math.round(20 * getResources().getDisplayMetrics().density);
        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        container.setPadding(margin, 0, margin, 0);
        container.addView(input);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.load_pgn_text)
                .setView(container)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.pgn_text_load, null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    String pgn = input.getText().toString().trim().replaceFirst("^\uFEFF", "").trim();
                    try {
                        if (!GameTree.isPlayablePgn(pgn, pgnOptions)) {
                            input.setError(getString(R.string.pgn_text_invalid));
                            return;
                        }
                        int mode = ctrl.getGameMode().getModeNr();
                        if (mode != GameMode.ANALYSIS && mode != GameMode.EDIT_GAME)
                            newGameMode(GameMode.EDIT_GAME);
                        ctrl.setFENOrPGN(pgn, true);
                        showBoard();
                        setBoardFlip(true);
                        dialog.dismiss();
                    } catch (ChessParseError e) {
                        input.setError(getParseErrString(e));
                    }
                }));
        dialog.show();
    }

    private static final int LOAD_LAST_FILE    = 0;
    private static final int LOAD_GAME         = 1;
    private static final int LOAD_POS          = 2;
    private static final int LOAD_SCID_GAME    = 3;
    private static final int SAVE_GAME         = 4;
    private static final int LOAD_DELETED_GAME = 5;
    private static final int LOAD_PGN_TEXT     = 6;

    private Dialog fileMenuDialog() {
        return fileActions(null);
    }

    private Dialog fileActions(HomePanel panel) {
        if (panel == null) setAutoMode(AutoMode.OFF);
        List<String> lst = new ArrayList<>();
        final List<Integer> actions = new ArrayList<>();
        if (storageAvailable() && currFileType() != FT_NONE) {
            lst.add(getString(R.string.load_last_file)); actions.add(LOAD_LAST_FILE);
        }
        if (storageAvailable()) {
            lst.add(getString(R.string.load_game)); actions.add(LOAD_GAME);
        }
        lst.add(getString(R.string.load_pgn_text)); actions.add(LOAD_PGN_TEXT);
        if (storageAvailable()) {
            lst.add(getString(R.string.load_position)); actions.add(LOAD_POS);
        }
        if (hasScidProvider()) {
            lst.add(getString(R.string.load_scid_game)); actions.add(LOAD_SCID_GAME);
        }
        if (storageAvailable() && (new File(getAutoSaveFile())).exists()) {
            lst.add(getString(R.string.load_del_game));  actions.add(LOAD_DELETED_GAME);
        }
        if (storageAvailable()) {
            lst.add(getString(R.string.save_game)); actions.add(SAVE_GAME);
        }
        if (panel != null) {
            panel.section(R.string.home_import);
            for (int i = 0; i < actions.size(); i++) {
                int action = actions.get(i);
                if (action == SAVE_GAME) continue;
                int icon = action == LOAD_PGN_TEXT ? R.drawable.ic_paste :
                        action == LOAD_POS ? R.drawable.ic_fen : R.drawable.ic_folder;
                panel.row(icon, lst.get(i), () -> runFileAction(action), action == LOAD_GAME);
            }
            panel.row(R.drawable.ic_copy, R.string.clipboard, () -> showDialog(CLIPBOARD_DIALOG));
            panel.section(R.string.home_export);
            if (actions.contains(SAVE_GAME))
                panel.row(R.drawable.ic_book, R.string.save_game, () -> runFileAction(SAVE_GAME));
            panel.row(R.drawable.ic_swap_horiz, R.string.share_game, () -> shareGameOrText(true));
            recentRows(panel);
            return null;
        }
        return new MaterialAlertDialogBuilder(this).setTitle(R.string.load_save_menu)
                .setItems(lst.toArray(new String[0]), (dialog, item) -> runFileAction(actions.get(item)))
                .create();
    }

    private void runFileAction(int action) {
        switch (action) {
        case LOAD_LAST_FILE:
            loadLastFile();
            break;
        case LOAD_PGN_TEXT:
            loadPgnTextDialog();
            break;
        case LOAD_GAME:
            selectFile(R.string.select_pgn_file, R.string.pgn_load, "currentPGNFile", pgnDir,
                          SELECT_PGN_FILE_DIALOG, RESULT_OI_PGN_LOAD);
            break;
        case SAVE_GAME:
            selectFile(R.string.select_pgn_file_save, R.string.pgn_save, "currentPGNFile", pgnDir,
                          SELECT_PGN_FILE_SAVE_DIALOG, RESULT_OI_PGN_SAVE);
            break;
        case LOAD_POS:
            selectFile(R.string.select_fen_file, R.string.pgn_load, "currentFENFile", fenDir,
                          SELECT_FEN_FILE_DIALOG, RESULT_OI_FEN_LOAD);
            break;
        case LOAD_SCID_GAME:
            selectScidFile();
            break;
        case LOAD_DELETED_GAME:
            loadPGNFromFile(getAutoSaveFile(), false);
            break;
        }
    }

    /** Open dialog to select a game/position from the last used file. */
    private void loadLastFile() {
        String path = currPathName();
        if (path.length() == 0)
            return;
        setAutoMode(AutoMode.OFF);
        switch (currFileType()) {
        case FT_PGN:
            loadPGNFromFile(path);
            break;
        case FT_SCID: {
            Intent data = new Intent(path);
            onActivityResult(RESULT_SELECT_SCID, RESULT_OK, data);
            break;
        }
        case FT_FEN:
            loadFENFromFile(path);
            break;
        }
    }

    private Dialog aboutDialog() {
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        WebView wv = new WebView(this);
        builder.setView(wv);
        try (InputStream is = getResources().openRawResource(R.raw.about)) {
            String data = FileUtil.readFromStream(is);
            if (data == null)
                data = "";
            wv.loadDataWithBaseURL(null, data, "text/html", "utf-8", null);
        } catch (IOException ignore) {
        }
        String title = getString(R.string.app_name);
        try {
            PackageInfo pi = getPackageManager().getPackageInfo("org.petero.droidfish", 0);
            title += " " + pi.versionName;
        } catch (NameNotFoundException ignore) {
        }
        builder.setTitle(title);
        return builder.create();
    }

    private Dialog selectBookDialog() {
        String[] fileNames = FileUtil.findFilesInDirectory(bookDir, filename -> {
            int dotIdx = filename.lastIndexOf(".");
            if (dotIdx < 0)
                return false;
            String ext = filename.substring(dotIdx+1);
            return ("ctg".equals(ext) || "bin".equals(ext) || "abk".equals(ext));
        });
        final int numFiles = fileNames.length;
        final String[] items = new String[numFiles + 3];
        for (int i = 0; i < numFiles; i++)
            items[i] = fileNames[i];
        items[numFiles] = getString(R.string.internal_book);
        items[numFiles + 1] = getString(R.string.eco_book);
        items[numFiles + 2] = getString(R.string.no_book);

        int defaultItem = numFiles;
        if ("eco:".equals(bookOptions.filename))
            defaultItem = numFiles + 1;
        else if ("nobook:".equals(bookOptions.filename))
            defaultItem = numFiles + 2;
        String oldName = bookOptions.filename;
        File extDir = Environment.getExternalStorageDirectory();
        String sep = File.separator;
        String defDir = extDir.getAbsolutePath() + sep + bookDir + sep;
        if (oldName.startsWith(defDir))
            oldName = oldName.substring(defDir.length());
        for (int i = 0; i < numFiles; i++) {
            if (oldName.equals(items[i])) {
                defaultItem = i;
                break;
            }
        }

        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.select_opening_book_file);
        builder.setSingleChoiceItems(items, defaultItem, (dialog, item) -> {
            Editor editor = settings.edit();
            final String bookFile;
            if (item == numFiles)
                bookFile = "internal:";
            else if (item == numFiles + 1)
                bookFile = "eco:";
            else if (item == numFiles + 2)
                bookFile = "nobook:";
            else
                bookFile = items[item];
            editor.putString("bookFile", bookFile);
            editor.apply();
            bookOptions.filename = bookFile;
            setBookOptions();
            dialog.dismiss();
        });
        return builder.create();
    }

    private static boolean reservedEngineName(String name) {
        return "cuckoochess".equals(name) ||
               "stockfish".equals(name) ||
               name.endsWith(".ini");
    }

    private Dialog selectEngineDialog(final boolean abortOnCancel) {
        final ArrayList<String> items = new ArrayList<>();
        final ArrayList<String> ids = new ArrayList<>();
        ids.add("stockfish"); items.add(getString(R.string.stockfish_engine));
        ids.add("cuckoochess"); items.add(getString(R.string.cuckoochess_engine));

        if (storageAvailable()) {
            final String sep = File.separator;
            final String base = Environment.getExternalStorageDirectory() + sep + engineDir + sep;
            {
                ChessEngineResolver resolver = new ChessEngineResolver(this);
                List<ChessEngine> engines = resolver.resolveEngines();
                ArrayList<Pair<String,String>> oexEngines = new ArrayList<>();
                for (ChessEngine engine : engines) {
                    if ((engine.getName() != null) && (engine.getFileName() != null) &&
                            (engine.getPackageName() != null)) {
                        oexEngines.add(new Pair<>(EngineUtil.openExchangeFileName(engine),
                                engine.getName()));
                    }
                }
                Collections.sort(oexEngines, (lhs, rhs) -> lhs.second.compareTo(rhs.second));
                for (Pair<String,String> eng : oexEngines) {
                    ids.add(base + EngineUtil.openExchangeDir + sep + eng.first);
                    items.add(eng.second);
                }
            }

            String[] fileNames = FileUtil.findFilesInDirectory(engineDir,
                                                               fname -> !reservedEngineName(fname));
            for (String file : fileNames) {
                ids.add(base + file);
                items.add(file);
            }
        }

        String currEngine = ctrl.getEngine();
        int defaultItem = 0;
        final int nEngines = items.size();
        for (int i = 0; i < nEngines; i++) {
            if (ids.get(i).equals(currEngine)) {
                defaultItem = i;
                break;
            }
        }
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.select_chess_engine);
        builder.setSingleChoiceItems(items.toArray(new String[0]), defaultItem,
                (dialog, item) -> {
                    if ((item < 0) || (item >= nEngines))
                        return;
                    Editor editor = settings.edit();
                    String engine = ids.get(item);
                    editor.putString("engine", engine);
                    editor.apply();
                    dialog.dismiss();
                    setEngineOptions(false);
                    setEngine(engine);
                });
        builder.setOnCancelListener(dialog -> {
            if (!abortOnCancel)
                reShowDialog(MANAGE_ENGINES_DIALOG);
        });
        return builder.create();
    }

    private interface Loader {
        void load(String pathName);
    }

    private Dialog selectPgnFileDialog() {
        return selectFileDialog(pgnDir, R.string.select_pgn_file, R.string.no_pgn_files,
                                "currentPGNFile", this::loadPGNFromFile);
    }

    private Dialog selectFenFileDialog() {
        return selectFileDialog(fenDir, R.string.select_fen_file, R.string.no_fen_files,
                                "currentFENFile", this::loadFENFromFile);
    }

    private Dialog selectFileDialog(final String defaultDir, int selectFileMsg, int noFilesMsg,
                                          String settingsName, final Loader loader) {
        setAutoMode(AutoMode.OFF);
        final String[] fileNames = FileUtil.findFilesInDirectory(defaultDir, null);
        final int numFiles = fileNames.length;
        final int targetResult = defaultDir.equals(pgnDir) ? RESULT_OI_PGN_LOAD : RESULT_OI_FEN_LOAD;
        final String mimeType = "*/*";

        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(selectFileMsg);
        builder.setNeutralButton(R.string.browse_files, (dialog, which) -> {
            dialog.dismiss();
            startSystemFilePicker(targetResult, mimeType);
        });

        if (numFiles == 0) {
            builder.setMessage(noFilesMsg);
            builder.setNegativeButton(R.string.cancel, null);
            return builder.create();
        }
        int defaultItem = 0;
        String currentFile = settings.getString(settingsName, "");
        currentFile = new File(currentFile).getName();
        for (int i = 0; i < numFiles; i++) {
            if (currentFile.equals(fileNames[i])) {
                defaultItem = i;
                break;
            }
        }
        builder.setSingleChoiceItems(fileNames, defaultItem, (dialog, item) -> {
            dialog.dismiss();
            String fn = fileNames[item];
            String pathName = FileUtil.getFullFilePath(defaultDir, fn);
            loader.load(pathName);
        });
        builder.setNegativeButton(R.string.cancel, null);
        return builder.create();
    }

    private Dialog selectPgnFileSaveDialog() {
        setAutoMode(AutoMode.OFF);
        final String[] fileNames = FileUtil.findFilesInDirectory(pgnDir, null);
        final int numFiles = fileNames.length;
        int defaultItem = 0;
        String currentPGNFile = settings.getString("currentPGNFile", "");
        currentPGNFile = new File(currentPGNFile).getName();
        for (int i = 0; i < numFiles; i++) {
            if (currentPGNFile.equals(fileNames[i])) {
                defaultItem = i;
                break;
            }
        }
        final String[] items = new String[numFiles + 1];
        for (int i = 0; i < numFiles; i++)
            items[i] = fileNames[i];
        items[numFiles] = getString(R.string.new_file);
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.select_pgn_file_save);
        builder.setSingleChoiceItems(items, defaultItem, (dialog, item) -> {
            String pgnFile;
            if (item >= numFiles) {
                dialog.dismiss();
                showDialog(SELECT_PGN_SAVE_NEWFILE_DIALOG);
            } else {
                dialog.dismiss();
                pgnFile = fileNames[item];
                String pathName = FileUtil.getFullFilePath(pgnDir, pgnFile);
                savePGNToFile(pathName);
            }
        });
        builder.setNegativeButton(R.string.cancel, null);
        return builder.create();
    }

    private Dialog selectPgnSaveNewFileDialog() {
        setAutoMode(AutoMode.OFF);
        View content = View.inflate(this, R.layout.create_pgn_file, null);
        final AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setView(content);
        builder.setTitle(R.string.select_pgn_file_save);
        final EditText fileNameView = content.findViewById(R.id.create_pgn_filename);
        fileNameView.setText("");
        final Runnable savePGN = () -> {
            String pgnFile = fileNameView.getText().toString();
            if ((pgnFile.length() > 0) && !pgnFile.contains("."))
                pgnFile += ".pgn";
            String pathName = FileUtil.getFullFilePath(pgnDir, pgnFile);
            savePGNToFile(pathName);
        };
        builder.setPositiveButton(android.R.string.ok, (dialog, which) -> savePGN.run());
        builder.setNegativeButton(R.string.cancel, null);

        final Dialog dialog = builder.create();
        fileNameView.setOnKeyListener((v, keyCode, event) -> {
            if ((event.getAction() == KeyEvent.ACTION_DOWN) && (keyCode == KeyEvent.KEYCODE_ENTER)) {
                savePGN.run();
                dialog.cancel();
                return true;
            }
            return false;
        });
        return dialog;
    }

    private Dialog setColorThemeDialog() {
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.select_color_theme);
        String[] themeNames = new String[ColorTheme.themeNames.length];
        for (int i = 0; i < themeNames.length; i++)
            themeNames[i] = getString(ColorTheme.themeNames[i]);
        builder.setSingleChoiceItems(themeNames, -1, (dialog, item) -> {
            ColorTheme.instance().setTheme(settings, item);
            PieceSet.instance().readPrefs(settings);
            cb.setColors();
            gameTextListener.clear();
            ctrl.prefsChanged(false);
            dialog.dismiss();
            overrideViewAttribs();
            renderHome();
        });
        return builder.create();
    }

    private Dialog gameModeDialog() {
        final String[] items = {
            getString(R.string.analysis_mode),
            getString(R.string.edit_replay_game),
            getString(R.string.play_white),
            getString(R.string.play_black),
            getString(R.string.two_players),
            getString(R.string.comp_vs_comp)
        };
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.select_game_mode);
        builder.setItems(items, (dialog, item) -> {
            int gameModeType = -1;
            boolean matchPlayerNames = false;
            switch (item) {
            case 0: gameModeType = GameMode.ANALYSIS;      break;
            case 1: gameModeType = GameMode.EDIT_GAME;     break;
            case 2: gameModeType = GameMode.PLAYER_WHITE; matchPlayerNames = true; break;
            case 3: gameModeType = GameMode.PLAYER_BLACK; matchPlayerNames = true; break;
            case 4: gameModeType = GameMode.TWO_PLAYERS;   break;
            case 5: gameModeType = GameMode.TWO_COMPUTERS; break;
            default: break;
            }
            dialog.dismiss();
            if (gameModeType >= 0) {
                newGameMode(gameModeType);
                setBoardFlip(matchPlayerNames);
            }
        });
        return builder.create();
    }

    private Dialog moveListMenuDialog() {
        final int EDIT_HEADERS   = 0;
        final int EDIT_COMMENTS  = 1;
        final int ADD_ECO        = 2;
        final int REMOVE_SUBTREE = 3;
        final int MOVE_VAR_UP    = 4;
        final int MOVE_VAR_DOWN  = 5;
        final int ADD_NULL_MOVE  = 6;

        setAutoMode(AutoMode.OFF);
        List<String> lst = new ArrayList<>();
        final List<Integer> actions = new ArrayList<>();
        lst.add(getString(R.string.edit_headers));      actions.add(EDIT_HEADERS);
        if (ctrl.humansTurn()) {
            lst.add(getString(R.string.edit_comments)); actions.add(EDIT_COMMENTS);
        }
        lst.add(getString(R.string.add_eco));           actions.add(ADD_ECO);
        lst.add(getString(R.string.truncate_gametree)); actions.add(REMOVE_SUBTREE);
        if (ctrl.canMoveVariationUp()) {
            lst.add(getString(R.string.move_var_up));   actions.add(MOVE_VAR_UP);
        }
        if (ctrl.canMoveVariationDown()) {
            lst.add(getString(R.string.move_var_down)); actions.add(MOVE_VAR_DOWN);
        }

        boolean allowNullMove =
            (gameMode.analysisMode() ||
             (gameMode.playerWhite() && gameMode.playerBlack() && !gameMode.clocksActive())) &&
             !ctrl.inCheck();
        if (allowNullMove) {
            lst.add(getString(R.string.add_null_move)); actions.add(ADD_NULL_MOVE);
        }
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.edit_game);
        builder.setItems(lst.toArray(new String[0]), (dialog, item) -> {
            switch (actions.get(item)) {
            case EDIT_HEADERS:
                editHeaders();
                break;
            case EDIT_COMMENTS:
                editComments();
                break;
            case ADD_ECO:
                ctrl.addECO();
                break;
            case REMOVE_SUBTREE:
                ctrl.removeSubTree();
                break;
            case MOVE_VAR_UP:
                ctrl.moveVariation(-1);
                break;
            case MOVE_VAR_DOWN:
                ctrl.moveVariation(1);
                break;
            case ADD_NULL_MOVE:
                ctrl.makeHumanNullMove();
                break;
            }
            moveListMenuDlg = null;
        });
        AlertDialog alert = builder.create();
        moveListMenuDlg = alert;
        return alert;
    }

    /** Let the user edit the PGN headers. */
    private void editHeaders() {
        final TreeMap<String,String> headers = new TreeMap<>();
        ctrl.getHeaders(headers);

        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(DroidFish.this);
        builder.setTitle(R.string.edit_headers);
        View content = View.inflate(DroidFish.this, R.layout.edit_headers, null);
        builder.setView(content);

        final TextView event, site, date, round, white, black;

        event = content.findViewById(R.id.ed_header_event);
        site = content.findViewById(R.id.ed_header_site);
        date = content.findViewById(R.id.ed_header_date);
        round = content.findViewById(R.id.ed_header_round);
        white = content.findViewById(R.id.ed_header_white);
        black = content.findViewById(R.id.ed_header_black);

        event.setText(headers.get("Event"));
        site .setText(headers.get("Site"));
        date .setText(headers.get("Date"));
        round.setText(headers.get("Round"));
        white.setText(headers.get("White"));
        black.setText(headers.get("Black"));

        final Spinner gameResult = content.findViewById(R.id.ed_game_result);
        final String[] items = new String[]{"1-0", "1/2-1/2", "0-1", "*"};
        ArrayAdapter<String> adapt =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        adapt.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        gameResult.setAdapter(adapt);
        gameResult.setSelection(Arrays.asList(items).indexOf(headers.get("Result")));

        builder.setNegativeButton(R.string.cancel, null);
        builder.setPositiveButton(android.R.string.ok, (dialog, which) -> {
            headers.put("Event", event.getText().toString().trim());
            headers.put("Site",  site .getText().toString().trim());
            headers.put("Date",  date .getText().toString().trim());
            headers.put("Round", round.getText().toString().trim());
            headers.put("White", white.getText().toString().trim());
            headers.put("Black", black.getText().toString().trim());
            int p = gameResult.getSelectedItemPosition();
            String res = (p >= 0 && p < items.length) ? items[p] : "";
            if (!res.isEmpty())
                headers.put("Result", res);
            ctrl.setHeaders(headers);
            setBoardFlip(true);
        });

        builder.show();
    }

    /** Let the user edit comments related to a move. */
    private void editComments() {
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(DroidFish.this);
        builder.setTitle(R.string.edit_comments);
        View content = View.inflate(DroidFish.this, R.layout.edit_comments, null);
        builder.setView(content);

        Game.CommentInfo commInfo = ctrl.getComments();

        final TextView preComment, moveView, nag, postComment;
        preComment = content.findViewById(R.id.ed_comments_pre);
        moveView = content.findViewById(R.id.ed_comments_move);
        nag = content.findViewById(R.id.ed_comments_nag);
        postComment = content.findViewById(R.id.ed_comments_post);

        preComment.setText(commInfo.preComment);
        postComment.setText(commInfo.postComment);
        moveView.setText(commInfo.move);
        String nagStr = Node.nagStr(commInfo.nag).trim();
        if ((nagStr.length() == 0) && (commInfo.nag > 0))
            nagStr = String.format(Locale.US, "%d", commInfo.nag);
        nag.setText(nagStr);

        builder.setNegativeButton(R.string.cancel, null);
        builder.setPositiveButton(android.R.string.ok, (dialog, which) -> {
            String pre = preComment.getText().toString().trim();
            String post = postComment.getText().toString().trim();
            int nagVal = Node.strToNag(nag.getText().toString());

            commInfo.preComment = pre;
            commInfo.postComment = post;
            commInfo.nag = nagVal;
            ctrl.setComments(commInfo);
        });

        builder.show();
    }

    private Dialog thinkingMenuDialog() {
        final int ADD_ANALYSIS      = 0;
        final int COPY_TO_CLIPBOARD = 1;
        final int MULTIPV_SET       = 2;
        final int SHOW_WHOLE_VARS   = 3;
        final int TRUNCATE_VARS     = 4;
        final int HIDE_STATISTICS   = 5;
        final int SHOW_STATISTICS   = 6;
        List<String> lst = new ArrayList<>();
        final List<Integer> actions = new ArrayList<>();
        lst.add(getString(R.string.add_analysis));      actions.add(ADD_ANALYSIS);
        lst.add(getString(R.string.copy_to_clipboard)); actions.add(COPY_TO_CLIPBOARD);
        int numPV = this.numPV;
        final int maxPV = ctrl.maxPV();
        if (gameMode.analysisMode()) {
            numPV = Math.min(Math.max(numPV, 1), maxPV);
            if (maxPV > 1) {
                lst.add(getString(R.string.num_variations)); actions.add(MULTIPV_SET);
            }
        }
        final int numPVF = numPV;
        if (thinkingStr1.length() > 0) {
            if (fullPVLines) {
                lst.add(getString(R.string.truncate_variations)); actions.add(TRUNCATE_VARS);
            } else {
                lst.add(getString(R.string.show_whole_variations)); actions.add(SHOW_WHOLE_VARS);
            }
            if (mShowStats) {
                lst.add(getString(R.string.hide_statistics)); actions.add(HIDE_STATISTICS);
            } else {
                lst.add(getString(R.string.show_statistics)); actions.add(SHOW_STATISTICS);
            }
        }
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.analysis);
        builder.setItems(lst.toArray(new String[0]), (dialog, item) -> {
            switch (actions.get(item)) {
            case ADD_ANALYSIS: {
                ArrayList<ArrayList<Move>> pvMovesTmp = pvMoves;
                String[] pvStrs = thinkingStr1.split("\n");
                for (int i = 0; i < pvMovesTmp.size(); i++) {
                    ArrayList<Move> pv = pvMovesTmp.get(i);
                    StringBuilder preComment = new StringBuilder();
                    if (i < pvStrs.length) {
                        String[] tmp = pvStrs[i].split(" ");
                        for (int j = 0; j < 2; j++) {
                            if (j < tmp.length) {
                                if (j > 0) preComment.append(' ');
                                preComment.append(tmp[j]);
                            }
                        }
                        if (preComment.length() > 0) preComment.append(':');
                    }
                    boolean updateDefault = (i == 0);
                    ctrl.addVariation(preComment.toString(), pv, updateDefault);
                }
                break;
            }
            case COPY_TO_CLIPBOARD: {
                StringBuilder sb = new StringBuilder();
                if (!thinkingStr1.isEmpty()) {
                    sb.append(thinkingStr1);
                    if (!thinkingStr2.isEmpty())
                        sb.append('\n');
                }
                sb.append(thinkingStr2);
                ClipboardManager clipboard = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                ClipData cd = new ClipData("DroidFish analysis",
                                           new String[]{ ClipDescription.MIMETYPE_TEXT_PLAIN },
                                           new ClipData.Item(sb.toString()));
                clipboard.setPrimaryClip(cd);
                break;
            }
            case MULTIPV_SET: {
                MultiPVSet m = new MultiPVSet();
                m.multiPVDialog(numPVF, maxPV);
                break;
            }
            case SHOW_WHOLE_VARS:
            case TRUNCATE_VARS: {
                fullPVLines = actions.get(item) == SHOW_WHOLE_VARS;
                Editor editor = settings.edit();
                editor.putBoolean("fullPVLines", fullPVLines);
                editor.apply();
                updateThinkingInfo();
                break;
            }
            case HIDE_STATISTICS:
            case SHOW_STATISTICS: {
                mShowStats = actions.get(item) == SHOW_STATISTICS;
                Editor editor = settings.edit();
                editor.putBoolean("showStats", mShowStats);
                editor.apply();
                updateThinkingInfo();
                break;
            }
            }
        });
        return builder.create();
    }

    /** Handle user interface to set MultiPV value. */
    private class MultiPVSet {
        private void setMultiPVMode(int nPV) {
            numPV = nPV;
            Editor editor = settings.edit();
            editor.putInt("numPV", numPV);
            editor.apply();
            ctrl.setMultiPVMode(numPV);
        }

        private int maxProgress(int maxPV) { // [1,maxPV] -> [0, maxProgress]
            return (maxPV - 1) * 10;
        }

        private int progressToNumPV(int p, int maxPV) {
            int maxProg = maxProgress(maxPV);
            p = Math.max(0, p);
            p = Math.min(maxProg, p);
            double x = p / (double)maxProg;
            return (int)Math.round(x * x * (maxPV - 1) + 1);
        }

        private int numPVToProgress(int nPV, int maxPV) {
            nPV = Math.max(1, nPV);
            nPV = Math.min(maxPV, nPV);
            double x = Math.sqrt((nPV - 1) / (double)(maxPV - 1));
            return (int)Math.round(x * maxProgress(maxPV));
        }
        
        private void updateText(EditText editTxt, int nPV) {
            String txt = Integer.valueOf(nPV).toString();
            if (!txt.equals(editTxt.getText().toString())) {
                editTxt.setText(txt);
                editTxt.setSelection(txt.length());
            }
        }

        /** Ask user what MultiPV value to use. */
        public void multiPVDialog(int numPV, int maxPV0) {
            final int maxPV = Math.min(100, maxPV0);
            numPV = Math.min(maxPV, numPV);

            AlertDialog.Builder builder = new MaterialAlertDialogBuilder(DroidFish.this);
            builder.setTitle(R.string.num_variations);
            View content = View.inflate(DroidFish.this, R.layout.num_variations, null);
            builder.setView(content);

            final SeekBar seekBar = content.findViewById(R.id.numvar_seekbar);
            final EditText editTxt = content.findViewById(R.id.numvar_edittext);

            seekBar.setMax(numPVToProgress(maxPV, maxPV));
            seekBar.setProgress(numPVToProgress(numPV, maxPV));
            updateText(editTxt, numPV);

            seekBar.setOnSeekBarChangeListener(new OnSeekBarChangeListener() {
                @Override
                public void onStopTrackingTouch(SeekBar seekBar) { }
                @Override
                public void onStartTrackingTouch(SeekBar seekBar) { }
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    int nPV = progressToNumPV(progress, maxPV);
                    updateText(editTxt, nPV);
                }
            });
            editTxt.addTextChangedListener(new TextWatcher() {
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    String txt = editTxt.getText().toString();
                    try {
                        int nPV = Integer.parseInt(txt);
                        int p = numPVToProgress(nPV, maxPV);
                        if (p != seekBar.getProgress())
                            seekBar.setProgress(p);
                        updateText(editTxt, progressToNumPV(p, maxPV));
                        
                    } catch (NumberFormatException ignore) {
                    }
                }
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
                @Override
                public void afterTextChanged(Editable s) { }
            });

            builder.setNegativeButton(R.string.cancel, null);
            builder.setPositiveButton(android.R.string.ok, (dialog, which) -> {
                int p = seekBar.getProgress();
                int nPV = progressToNumPV(p, maxPV);
                setMultiPVMode(nPV);
            });

            builder.show();
        }
    }

    private Dialog goBackMenuDialog() {
        final int GOTO_START_GAME = 0;
        final int GOTO_START_VAR  = 1;
        final int GOTO_PREV_VAR   = 2;
        final int LOAD_PREV_GAME  = 3;
        final int AUTO_BACKWARD   = 4;

        setAutoMode(AutoMode.OFF);
        List<String> lst = new ArrayList<>();
        final List<Integer> actions = new ArrayList<>();
        lst.add(getString(R.string.goto_start_game));      actions.add(GOTO_START_GAME);
        lst.add(getString(R.string.goto_start_variation)); actions.add(GOTO_START_VAR);
        if (ctrl.currVariation() > 0) {
            lst.add(getString(R.string.goto_prev_variation)); actions.add(GOTO_PREV_VAR);
        }
        final UIAction prevGame = actionFactory.getAction("prevGame");
        if (prevGame.enabled()) {
            lst.add(getString(R.string.load_prev_game)); actions.add(LOAD_PREV_GAME);
        }
        if (!gameMode.clocksActive()) {
            lst.add(getString(R.string.auto_backward)); actions.add(AUTO_BACKWARD);
        }
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.go_back);
        builder.setItems(lst.toArray(new String[0]), (dialog, item) -> {
            switch (actions.get(item)) {
            case GOTO_START_GAME: ctrl.gotoMove(0); break;
            case GOTO_START_VAR:  ctrl.gotoStartOfVariation(); break;
            case GOTO_PREV_VAR:   ctrl.changeVariation(-1); break;
            case LOAD_PREV_GAME:
                prevGame.run();
                break;
            case AUTO_BACKWARD:
                setAutoMode(AutoMode.BACKWARD);
                break;
            }
        });
        return builder.create();
    }

    private Dialog goForwardMenuDialog() {
        final int GOTO_END_VAR   = 0;
        final int GOTO_NEXT_VAR  = 1;
        final int LOAD_NEXT_GAME = 2;
        final int AUTO_FORWARD   = 3;

        setAutoMode(AutoMode.OFF);
        List<String> lst = new ArrayList<>();
        final List<Integer> actions = new ArrayList<>();
        lst.add(getString(R.string.goto_end_variation)); actions.add(GOTO_END_VAR);
        if (ctrl.currVariation() < ctrl.numVariations() - 1) {
            lst.add(getString(R.string.goto_next_variation)); actions.add(GOTO_NEXT_VAR);
        }
        final UIAction nextGame = actionFactory.getAction("nextGame");
        if (nextGame.enabled()) {
            lst.add(getString(R.string.load_next_game)); actions.add(LOAD_NEXT_GAME);
        }
        if (!gameMode.clocksActive()) {
            lst.add(getString(R.string.auto_forward)); actions.add(AUTO_FORWARD);
        }
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.go_forward);
        builder.setItems(lst.toArray(new String[0]), (dialog, item) -> {
            switch (actions.get(item)) {
            case GOTO_END_VAR:  ctrl.gotoMove(Integer.MAX_VALUE); break;
            case GOTO_NEXT_VAR: ctrl.changeVariation(1); break;
            case LOAD_NEXT_GAME:
                nextGame.run();
                break;
            case AUTO_FORWARD:
                setAutoMode(AutoMode.FORWARD);
                break;
            }
        });
        return builder.create();
    }

    private Dialog makeButtonDialog(ButtonActions buttonActions) {
        final List<UIAction> actions = new ArrayList<>();

        HashSet<String> used = new HashSet<>();
        for (UIAction a : buttonActions.getMenuActions()) {
            if ((a != null) && a.enabled() && !used.contains(a.getId())) {
                actions.add(a);
                used.add(a.getId());
            }
        }
        ArrayAdapter<UIAction> adapter = new ArrayAdapter<UIAction>(this, R.layout.button_menu_item, actions) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = convertView;
                if (view == null) {
                    view = getLayoutInflater().inflate(R.layout.button_menu_item, parent, false);
                }
                UIAction a = getItem(position);
                TextView textView = view.findViewById(R.id.menu_item_text);
                CheckBox checkBox = view.findViewById(R.id.menu_item_checkbox);

                if (a != null) {
                    textView.setText(a.getName());
                    if (a.isToggle()) {
                        checkBox.setVisibility(View.VISIBLE);
                        checkBox.setChecked(a.isChecked());
                    } else {
                        checkBox.setVisibility(View.GONE);
                    }
                }
                return view;
            }
        };

        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(buttonActions.getMenuTitle());
        builder.setAdapter(adapter, (dialog, item) -> {
            UIAction a = actions.get(item);
            a.run();
        });
        return builder.create();
    }

    private Dialog manageEnginesDialog() {
        final int SELECT_ENGINE = 0;
        final int SET_ENGINE_OPTIONS = 1;
        final int CONFIG_NET_ENGINE = 2;
        List<String> lst = new ArrayList<>();
        final List<Integer> actions = new ArrayList<>();
        lst.add(getString(R.string.select_engine)); actions.add(SELECT_ENGINE);
        if (canSetEngineOptions()) {
            lst.add(getString(R.string.set_engine_options));
            actions.add(SET_ENGINE_OPTIONS);
        }
        lst.add(getString(R.string.configure_network_engine)); actions.add(CONFIG_NET_ENGINE);
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.option_manage_engines);
        builder.setItems(lst.toArray(new String[0]), (dialog, item) -> {
            switch (actions.get(item)) {
            case SELECT_ENGINE:
                reShowDialog(SELECT_ENGINE_DIALOG);
                break;
            case SET_ENGINE_OPTIONS:
                setEngineOptions();
                break;
            case CONFIG_NET_ENGINE:
                reShowDialog(NETWORK_ENGINE_DIALOG);
                break;
            }
        });
        return builder.create();
    }

    /** Return true if engine UCI options can be set now. */
    private boolean canSetEngineOptions() {
        if (!storageAvailable())
            return false;
        UCIOptions uciOpts = ctrl.getUCIOptions();
        if (uciOpts == null)
            return false;
        for (String name : uciOpts.getOptionNames())
            if (uciOpts.getOption(name).visible)
                return true;
        return false;
    }

    /** Start activity to set engine options. */
    private void setEngineOptions() {
        Intent i = new Intent(DroidFish.this, EditOptions.class);
        UCIOptions uciOpts = ctrl.getUCIOptions();
        if (uciOpts != null) {
            i.putExtra("org.petero.droidfish.ucioptions", uciOpts);
            i.putExtra("org.petero.droidfish.enginename", engineTitleText.getText());
            i.putExtra("org.petero.droidfish.workDir", engineOptions.workDir);
            boolean localEngine = engineOptions.networkID.isEmpty();
            i.putExtra("org.petero.droidfish.localEngine", localEngine);
            startActivityForResult(i, RESULT_EDITOPTIONS);
        }
    }

    private Dialog networkEngineDialog() {
        String[] fileNames = FileUtil.findFilesInDirectory(engineDir, filename -> {
            if (reservedEngineName(filename))
                return false;
            return EngineUtil.isNetEngine(filename);
        });
        final int numItems = fileNames.length + 1;
        final String[] items = new String[numItems];
        final String[] ids = new String[numItems];
        int idx = 0;
        String sep = File.separator;
        String base = Environment.getExternalStorageDirectory() + sep + engineDir + sep;
        for (String fileName : fileNames) {
            ids[idx] = base + fileName;
            items[idx] = fileName;
            idx++;
        }
        ids[idx] = ""; items[idx] = getString(R.string.new_engine); idx++;
        String currEngine = ctrl.getEngine();
        int defaultItem = 0;
        for (int i = 0; i < numItems; i++)
            if (ids[i].equals(currEngine)) {
                defaultItem = i;
                break;
            }
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.configure_network_engine);
        builder.setSingleChoiceItems(items, defaultItem, (dialog, item) -> {
            if ((item < 0) || (item >= numItems))
                return;
            dialog.dismiss();
            if (item == numItems - 1) {
                showDialog(NEW_NETWORK_ENGINE_DIALOG);
            } else {
                networkEngineToConfig = ids[item];
                reShowDialog(NETWORK_ENGINE_CONFIG_DIALOG);
            }
        });
        builder.setOnCancelListener(dialog -> reShowDialog(MANAGE_ENGINES_DIALOG));
        return builder.create();
    }

    // Filename of network engine to configure
    private String networkEngineToConfig = "";

    // Ask for name of new network engine
    private Dialog newNetworkEngineDialog() {
        View content = View.inflate(this, R.layout.create_network_engine, null);
        final AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setView(content);
        builder.setTitle(R.string.create_network_engine);
        final EditText engineNameView = content.findViewById(R.id.create_network_engine);
        engineNameView.setText("");
        final Runnable createEngine = () -> {
            String engineName = engineNameView.getText().toString();
            String sep = File.separator;
            String pathName = Environment.getExternalStorageDirectory() + sep + engineDir + sep + engineName;
            File file = new File(pathName);
            boolean nameOk = true;
            int errMsg = -1;
            if (engineName.contains("/")) {
                nameOk = false;
                errMsg = R.string.slash_not_allowed;
            } else if (reservedEngineName(engineName) || file.exists()) {
                nameOk = false;
                errMsg = R.string.engine_name_in_use;
            }
            if (!nameOk) {
                DroidFishApp.toast(errMsg, Toast.LENGTH_LONG);
                reShowDialog(NETWORK_ENGINE_DIALOG);
                return;
            }
            networkEngineToConfig = pathName;
            reShowDialog(NETWORK_ENGINE_CONFIG_DIALOG);
        };
        builder.setPositiveButton(android.R.string.ok, (dialog, which) -> createEngine.run());
        builder.setNegativeButton(R.string.cancel, (dialog, which) -> reShowDialog(NETWORK_ENGINE_DIALOG));
        builder.setOnCancelListener(dialog -> reShowDialog(NETWORK_ENGINE_DIALOG));

        final Dialog dialog = builder.create();
        engineNameView.setOnKeyListener((v, keyCode, event) -> {
            if ((event.getAction() == KeyEvent.ACTION_DOWN) && (keyCode == KeyEvent.KEYCODE_ENTER)) {
                createEngine.run();
                dialog.cancel();
                return true;
            }
            return false;
        });
        return dialog;
    }

    // Configure network engine settings
    private Dialog networkEngineConfigDialog() {
        View content = View.inflate(this, R.layout.network_engine_config, null);
        final AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setView(content);
        builder.setTitle(R.string.configure_network_engine);
        final EditText hostNameView = content.findViewById(R.id.network_engine_host);
        final EditText portView = content.findViewById(R.id.network_engine_port);
        String hostName = "";
        String port = "0";
        try {
            if (EngineUtil.isNetEngine(networkEngineToConfig)) {
                String[] lines = FileUtil.readFile(networkEngineToConfig);
                if (lines.length > 1)
                    hostName = lines[1];
                if (lines.length > 2)
                    port = lines[2];
            }
        } catch (IOException ignore) {
        }
        hostNameView.setText(hostName);
        portView.setText(port);
        final Runnable writeConfig = () -> {
            String hostName1 = hostNameView.getText().toString();
            String port1 = portView.getText().toString();
            try (FileWriter fw = new FileWriter(new File(networkEngineToConfig), false)) {
                fw.write("NETE\n");
                fw.write(hostName1); fw.write("\n");
                fw.write(port1); fw.write("\n");
                setEngineOptions(true);
            } catch (IOException e) {
                DroidFishApp.toast(e.getMessage(), Toast.LENGTH_LONG);
            }
        };
        builder.setPositiveButton(android.R.string.ok, (dialog, which) -> {
            writeConfig.run();
            reShowDialog(NETWORK_ENGINE_DIALOG);
        });
        builder.setNegativeButton(R.string.cancel, (dialog, which) -> reShowDialog(NETWORK_ENGINE_DIALOG));
        builder.setOnCancelListener(dialog -> reShowDialog(NETWORK_ENGINE_DIALOG));
        builder.setNeutralButton(R.string.delete, (dialog, which) -> reShowDialog(DELETE_NETWORK_ENGINE_DIALOG));

        final Dialog dialog = builder.create();
        portView.setOnKeyListener((v, keyCode, event) -> {
            if ((event.getAction() == KeyEvent.ACTION_DOWN) && (keyCode == KeyEvent.KEYCODE_ENTER)) {
                writeConfig.run();
                dialog.cancel();
                reShowDialog(NETWORK_ENGINE_DIALOG);
                return true;
            }
            return false;
        });
        return dialog;
    }

    private Dialog deleteNetworkEngineDialog() {
        AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.delete_network_engine);
        String msg = networkEngineToConfig;
        if (msg.lastIndexOf('/') >= 0)
            msg = msg.substring(msg.lastIndexOf('/')+1);
        builder.setMessage(getString(R.string.network_engine) + ": " + msg);
        builder.setPositiveButton(R.string.yes, (dialog, id) -> {
            new File(networkEngineToConfig).delete();
            String engine = settings.getString("engine", "stockfish");
            if (engine.equals(networkEngineToConfig)) {
                engine = "stockfish";
                Editor editor = settings.edit();
                editor.putString("engine", engine);
                editor.apply();
                dialog.dismiss();
                setEngineOptions(false);
                setEngine(engine);
            }
            dialog.cancel();
            reShowDialog(NETWORK_ENGINE_DIALOG);
        });
        builder.setNegativeButton(R.string.no, (dialog, id) -> {
            dialog.cancel();
            reShowDialog(NETWORK_ENGINE_DIALOG);
        });
        builder.setOnCancelListener(dialog -> reShowDialog(NETWORK_ENGINE_DIALOG));
        return builder.create();
    }

    /** Open a load/save file dialog. */
    private void selectFile(int titleMsg, int buttonMsg, String settingsName, String defaultDir,
                            int dialog, int result) {
        setAutoMode(AutoMode.OFF);
        reShowDialog(dialog);
    }

    private void startSystemFilePicker(int result, String mimeType) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mimeType != null ? mimeType : "*/*");
        try {
            startActivityForResult(intent, result);
        } catch (ActivityNotFoundException e) {
            intent.setAction(Intent.ACTION_GET_CONTENT);
            try {
                startActivityForResult(intent, result);
            } catch (ActivityNotFoundException ex) {
                DroidFishApp.toast(ex.getMessage(), Toast.LENGTH_SHORT);
            }
        }
    }

    private boolean hasScidProvider() {
        try {
            getPackageManager().getPackageInfo("org.scid.android", 0);
            return true;
        } catch (NameNotFoundException ex) {
            return false;
        }
    }

    private void selectScidFile() {
        setAutoMode(AutoMode.OFF);
        Intent intent = new Intent();
        intent.setComponent(new ComponentName("org.scid.android",
                                              "org.scid.android.SelectFileActivity"));
        intent.setAction(".si4");
        try {
            startActivityForResult(intent, RESULT_SELECT_SCID);
        } catch (ActivityNotFoundException e) {
            DroidFishApp.toast(e.getMessage(), Toast.LENGTH_LONG);
        }
    }

    public static boolean hasFenProvider(PackageManager manager) {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT); 
        i.setType("application/x-chess-fen");
        List<ResolveInfo> resolvers = manager.queryIntentActivities(i, 0);
        return (resolvers != null) && (resolvers.size() > 0);
    }

    private void getFen() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT); 
        i.setType("application/x-chess-fen");
        try {
            startActivityForResult(i, RESULT_GET_FEN);
        } catch (ActivityNotFoundException e) {
            DroidFishApp.toast(e.getMessage(), Toast.LENGTH_LONG);
        }
    }

    final static int FT_NONE = 0;
    final static int FT_PGN  = 1;
    final static int FT_SCID = 2;
    final static int FT_FEN  = 3;

    private int currFileType() {
        return settings.getInt("currFT", FT_NONE);
    }

    /** Return path name for the last used PGN or SCID file. */
    private String currPathName() {
        int ft = settings.getInt("currFT", FT_NONE);
        switch (ft) {
        case FT_PGN: {
            String ret = settings.getString("currentPGNFile", "");
            if (!ret.contains(File.separator))
                ret = FileUtil.getFullFilePath(pgnDir, ret);
            return ret;
        }
        case FT_SCID:
            return settings.getString("currentScidFile", "");
        case FT_FEN:
            return settings.getString("currentFENFile", "");
        default:
            return "";
        }
    }

    /** Save current game to a PGN file. */
    private void savePGNToFile(String pathName) {
        String pgn = ctrl.getPGN();
        String pgnToken = cache.storeString(pgn);
        Editor editor = settings.edit();
        editor.putString("currentPGNFile", pathName);
        editor.putInt("currFT", FT_PGN);
        editor.apply();
        Intent i = new Intent(DroidFish.this, EditPGNSave.class);
        i.setAction("org.petero.droidfish.saveFile");
        i.putExtra("org.petero.droidfish.pathname", pathName);
        i.putExtra("org.petero.droidfish.pgn", pgnToken);
        setEditPGNBackup(i, pathName);
        startActivityForResult(i, RESULT_SAVE_PGN);
    }

    /** Set a Boolean value in the Intent to decide if backups should be made
     *  when games in a PGN file are overwritten or deleted. */
    private void setEditPGNBackup(Intent i, String pathName) {
        boolean backup = storageAvailable() && !pathName.equals(getAutoSaveFile());
        i.putExtra("org.petero.droidfish.backup", backup);
    }

    /** Get the full path to the auto-save file. */
    private static String getAutoSaveFile() {
        return FileUtil.getFullFilePath(pgnDir, ".autosave.pgn");
    }

    @Override
    public void autoSaveGameIfAllowed(String pgn) {
        if (storageAvailable())
            autoSaveGame(pgn);
    }

    /** Save a copy of the pgn data in the .autosave.pgn file. */
    public static void autoSaveGame(String pgn) {
        PGNFile pgnFile = new PGNFile(getAutoSaveFile());
        pgnFile.autoSave(pgn);
    }

    /** Load a PGN game from a file. */
    private void loadPGNFromFile(String pathName) {
        loadPGNFromFile(pathName, true);
    }

    /** Load a PGN game from a file. */
    private void loadPGNFromFile(String pathName, boolean updateCurrFile) {
        pendingFile = updateCurrFile ? pathName : null;
        if (updateCurrFile) {
            Editor editor = settings.edit();
            editor.putString("currentPGNFile", pathName);
            editor.putInt("currFT", FT_PGN);
            editor.apply();
        }
        Intent i = new Intent(DroidFish.this, EditPGNLoad.class);
        i.setAction("org.petero.droidfish.loadFile");
        i.putExtra("org.petero.droidfish.pathname", pathName);
        i.putExtra("org.petero.droidfish.updateDefFilePos", updateCurrFile);
        setEditPGNBackup(i, pathName);
        startActivityForResult(i, RESULT_LOAD_PGN);
    }

    /** Load a FEN position from a file. */
    private void loadFENFromFile(String pathName) {
        if (pathName == null)
            return;
        Editor editor = settings.edit();
        pendingFile = pathName;
        editor.putString("currentFENFile", pathName);
        editor.putInt("currFT", FT_FEN);
        editor.apply();
        Intent i = new Intent(DroidFish.this, LoadFEN.class);
        i.setAction("org.petero.droidfish.loadFen");
        i.putExtra("org.petero.droidfish.pathname", pathName);
        startActivityForResult(i, RESULT_LOAD_FEN);
    }

    private void setFenHelper(String fen, boolean setModified) {
        if (fen == null)
            return;
        try {
            ctrl.setFENOrPGN(fen, setModified);
            if (!setModified) finishImport(true);
            else showBoard();
        } catch (ChessParseError e) {
            // If FEN corresponds to illegal chess position, go into edit board mode.
            try {
                TextIO.readFEN(fen);
            } catch (ChessParseError e2) {
                if (e2.pos != null)
                    startEditBoard(TextIO.toFEN(e2.pos));
            }
        }
    }

    @Override
    public void requestPromotePiece() {
        showDialog(PROMOTE_DIALOG);
    }

    @Override
    public void reportInvalidMove(Move m) {
        String msg = String.format(Locale.US, "%s %s-%s",
                                   getString(R.string.invalid_move),
                                   TextIO.squareToString(m.from), TextIO.squareToString(m.to));
        DroidFishApp.toast(msg, Toast.LENGTH_SHORT);
    }

    @Override
    public void reportEngineName(String engine) {
        String msg = String.format(Locale.US, "%s: %s",
                                   getString(R.string.engine), engine);
        DroidFishApp.toast(msg, Toast.LENGTH_SHORT);
    }

    @Override
    public void reportEngineError(String errMsg) {
        String msg = String.format(Locale.US, "%s: %s",
                                   getString(R.string.engine_error), errMsg);
        DroidFishApp.toast(msg, Toast.LENGTH_LONG);
    }

    /** Initialize text to speech if enabled in settings. */
    private void initSpeech() {
        if (moveAnnounceType.startsWith("speech_"))
            speech.initialize(this, moveAnnounceType.substring(7));
    }

    @Override
    public void movePlayed(Position pos, Move move, boolean computerMove) {
        if (moveAnnounceType.startsWith("speech_")) {
            speech.say(pos, move, moveSoundEnabled && computerMove);
        } else if (moveSoundEnabled && computerMove) {
            if (moveSound != null)
                moveSound.release();
            try {
                moveSound = MediaPlayer.create(this, R.raw.movesound);
                if (moveSound != null)
                    moveSound.start();
            } catch (NotFoundException ignore) {
            }
        }
        if (vibrateEnabled && computerMove) {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            v.vibrate(500);
        }
    }

    @Override
    public void runOnUIThread(Runnable runnable) {
        runOnUiThread(runnable);
    }

    /** Decide if user should be warned about heavy CPU usage. */
    private void updateNotification() {
        boolean warn = false;
        if (lastVisibleMillis != 0) { // GUI not visible
            warn = lastComputationMillis >= lastVisibleMillis + 60000;
        }
        setNotification(warn);
    }

    private boolean notificationActive = false;
    private NotificationChannel notificationChannel = null;

    /** Set/clear the "heavy CPU usage" notification. */
    private void setNotification(boolean show) {
        if (notificationActive == show)
            return;
        notificationActive = show;

        final int cpuUsage = 1;
        Context context = getApplicationContext();
        NotificationManagerCompat notificationManagerCompat =
                NotificationManagerCompat.from(context);

        if (show) {
            final int sdkVer = Build.VERSION.SDK_INT;
            String channelId = "general";
            if (notificationChannel == null && sdkVer >= 26) {
                notificationChannel = new NotificationChannel(channelId, "General",
                                                              NotificationManager.IMPORTANCE_HIGH);
                NotificationManager notificationManager =
                        (NotificationManager)getSystemService(Context.NOTIFICATION_SERVICE);
                notificationManager.createNotificationChannel(notificationChannel);
            }

            int icon = (sdkVer >= 21) ? R.drawable.silhouette : R.mipmap.ic_launcher;
            String tickerText = getString(R.string.heavy_cpu_usage);
            String contentTitle = getString(R.string.background_processing);
            String contentText = getString(R.string.lot_cpu_power);
            Intent notificationIntent = new Intent(this, CPUWarning.class);
            int flags = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) ? PendingIntent.FLAG_IMMUTABLE : 0;
            PendingIntent contentIntent = PendingIntent.getActivity(this, 0, notificationIntent, flags);

            Notification notification = new NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(icon)
                    .setTicker(tickerText)
                    .setOngoing(true)
                    .setContentTitle(contentTitle)
                    .setContentText(contentText)
                    .setContentIntent(contentIntent)
                    .build();
            notificationManagerCompat.notify(cpuUsage, notification);
        } else {
            notificationManagerCompat.cancel(cpuUsage);
        }
    }

    private String timeToString(int time) {
        int secs = (int)Math.floor((time + 999) / 1000.0);
        boolean neg = false;
        if (secs < 0) {
            neg = true;
            secs = -secs;
        }
        int mins = secs / 60;
        secs -= mins * 60;
        StringBuilder ret = new StringBuilder();
        if (neg) ret.append('-');
        ret.append(mins);
        ret.append(':');
        if (secs < 10) ret.append('0');
        ret.append(secs);
        return ret.toString();
    }

    private Handler handlerTimer = new Handler();
    private Runnable r = () -> ctrl.updateRemainingTime();

    private static class CenteredImageSpan extends ImageSpan {
        CenteredImageSpan(Drawable d) {
            super(d);
        }

        @Override
        public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
            Drawable d = getDrawable();
            Rect rect = d.getBounds();
            if (fm != null) {
                Paint.FontMetricsInt paintFm = paint.getFontMetricsInt();
                fm.ascent = paintFm.ascent;
                fm.descent = paintFm.descent;
                fm.top = paintFm.top;
                fm.bottom = paintFm.bottom;
            }
            return rect.right;
        }

        @Override
        public void draw(Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, Paint paint) {
            Drawable b = getDrawable();
            canvas.save();
            Paint.FontMetricsInt fm = paint.getFontMetricsInt();
            int transY = y + (fm.descent + fm.ascent - b.getBounds().bottom) / 2;
            canvas.translate(x, transY);
            b.draw(canvas);
            canvas.restore();
        }
    }

    private CharSequence formatClockText(boolean isWhite, String text) {
        if (text == null) text = "";
        SpannableStringBuilder ssb = new SpannableStringBuilder("  " + text);
        int resId = isWhite ? R.drawable.ic_clock_white_square : R.drawable.ic_clock_black_square;
        Drawable d = ContextCompat.getDrawable(this, resId);
        if (d != null) {
            d = d.mutate();
            int size = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 10, getResources().getDisplayMetrics());
            d.setBounds(0, 0, size, size);
            CenteredImageSpan span = new CenteredImageSpan(d);
            ssb.setSpan(span, 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return ssb;
    }

    @Override
    public void setRemainingTime(int wTime, int bTime, int nextUpdate) {
        if (ctrl.getGameMode().clocksActive()) {
            String white = "", black = "";
            if (findViewById(R.id.near_player) != null) {
                TreeMap<String,String> names = new TreeMap<>();
                ctrl.getHeaders(names);
                white = "    " + names.get("White");
                black = "    " + names.get("Black");
            }
            whiteTitleText.setText(formatClockText(true, timeToString(wTime) + white));
            blackTitleText.setText(formatClockText(false, timeToString(bTime) + black));
        } else {
            TreeMap<String,String> headers = new TreeMap<>();
            ctrl.getHeaders(headers);
            whiteTitleText.setText(formatClockText(true, headers.get("White")));
            blackTitleText.setText(formatClockText(false, headers.get("Black")));
        }
        updatePlayerRows();
        handlerTimer.removeCallbacks(r);
        if (nextUpdate > 0)
            handlerTimer.postDelayed(r, nextUpdate);
    }

    private Handler autoModeTimer = new Handler();
    private Runnable amRunnable = () -> {
        switch (autoMode) {
        case BACKWARD:
            ctrl.undoMove();
            setAutoMode(autoMode);
            break;
        case FORWARD:
            ctrl.redoMove();
            setAutoMode(autoMode);
            break;
        case OFF:
            break;
        }
    };

    /** Set automatic move forward/backward mode. */
    void setAutoMode(AutoMode am) {
        autoMode = am;
        switch (am) {
        case BACKWARD:
        case FORWARD:
            if (autoMoveDelay > 0)
                autoModeTimer.postDelayed(amRunnable, autoMoveDelay);
            break;
        case OFF:
            autoModeTimer.removeCallbacks(amRunnable);
            break;
        }
    }

    /** Disable automatic move mode if clocks are active. */
    void maybeAutoModeOff(GameMode gm) {
        if (gm.clocksActive())
            setAutoMode(AutoMode.OFF);
    }

    /** Go to given node in game tree. */
    public void goNode(Node node) {
        if (ctrl == null)
            return;

        // On android 4.1 this onClick method is called
        // even when you long click the move list. The test
        // below works around the problem.
        Dialog mlmd = moveListMenuDlg;
        if ((mlmd == null) || !mlmd.isShowing()) {
            setAutoMode(AutoMode.OFF);
            ctrl.goNode(node);
        }
    }
}
