package com.example.cameraapp.dashboard.patient.games.sequencememory;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.patient.games.sequencememory.SequenceMemoryEngine.ColorButton;
import com.example.cameraapp.dashboard.patient.games.sequencememory.SequenceMemoryEngine.GameState;
import com.example.cameraapp.dashboard.patient.games.sequencememory.SequenceMemoryEngine.TapOutcome;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Gameplay screen for Sequence Memory (GAME_002).
 * Plays back progressive color sequences across 12 rounds and evaluates patient taps.
 */
public class SequenceMemoryGameActivity extends AppCompatActivity {

    private static final long INITIAL_PREPARE_DELAY_MS = 700L;
    private static final long PLAYBACK_HIGHLIGHT_MS = 700L;
    private static final long PLAYBACK_GAP_MS = 350L;
    private static final long TAP_HIGHLIGHT_MS = 260L;
    private static final long RETRY_MESSAGE_DELAY_MS = 2000L;
    private static final long NEXT_ROUND_DELAY_MS = 850L;
    private static final long TERMINAL_NAV_DELAY_MS = 1100L;
    private static final long SCALE_ANIM_MS = 140L;
    private static final float HIGHLIGHT_SCALE = 1.07f;

    private static final String STATE_ROUND = "state_round";
    private static final String STATE_ROUNDS_COMPLETED = "state_rounds_completed";
    private static final String STATE_ATTEMPTS_IN_ROUND = "state_attempts_in_round";
    private static final String STATE_INPUT_INDEX = "state_input_index";
    private static final String STATE_TOTAL_ATTEMPTS = "state_total_attempts";
    private static final String STATE_MISTAKES = "state_mistakes";
    private static final String STATE_SEQUENCE = "state_sequence";
    private static final String STATE_GAME_STATE = "state_game_state";
    private static final String STATE_START_ELAPSED_MS = "state_start_elapsed_ms";
    private static final String STATE_RESULTS_FINALIZED = "state_results_finalized";
    private static final String STATE_FINAL_SCORE = "state_final_score";
    private static final String STATE_FINAL_ACCURACY = "state_final_accuracy";
    private static final String STATE_FINAL_ATTEMPTS = "state_final_attempts";
    private static final String STATE_FINAL_MISTAKES = "state_final_mistakes";
    private static final String STATE_FINAL_DURATION = "state_final_duration";
    private static final String STATE_FINAL_COMPLETED_AT = "state_final_completed_at";
    private static final String STATE_FINAL_ROUNDS_COMPLETED = "state_final_rounds_completed";
    private static final String STATE_FINAL_COMPLETED_ALL = "state_final_completed_all";

    private SequenceMemoryEngine engine;
    private long startElapsedMs;
    private boolean resultsFinalized = false;
    private SequenceMemoryResult finalizedResult;

    private TextView tvRoundIndicator;
    private TextView tvSequenceLength;
    private LinearProgressIndicator progressRounds;
    private MaterialCardView cardStatusBanner;
    private TextView tvGameStatus;

    private final Map<ColorButton, ButtonVisuals> buttonMap = new EnumMap<>(ColorButton.class);
    private final Map<ColorButton, Runnable> pendingUnhighlightRunnables = new EnumMap<>(ColorButton.class);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private AlertDialog exitDialog;

    private int normalStrokePx;
    private int highlightStrokePx;
    private float normalElevationPx;
    private float highlightElevationPx;
    private int normalStrokeColor;
    private int highlightStrokeColor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sequence_memory_game);

        applyWindowInsets();
        initDimensionsAndColors();
        bindViews();
        restoreOrCreateSession(savedInstanceState);
        updateHeaderViews();
        registerBackConfirmation();

        if (resultsFinalized && finalizedResult != null) {
            navigateToResults();
            return;
        }

        resumeForCurrentState();
    }

    private void applyWindowInsets() {
        View root = findViewById(R.id.sequenceGameRoot);
        final int initialLeft = root.getPaddingLeft();
        final int initialTop = root.getPaddingTop();
        final int initialRight = root.getPaddingRight();
        final int initialBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    initialLeft + systemBars.left,
                    initialTop + systemBars.top,
                    initialRight + systemBars.right,
                    initialBottom + systemBars.bottom
            );
            return insets;
        });
    }

    private void initDimensionsAndColors() {
        float density = getResources().getDisplayMetrics().density;
        normalStrokePx = Math.round(2 * density);
        highlightStrokePx = Math.round(5 * density);
        normalElevationPx = 4f * density;
        highlightElevationPx = 12f * density;
        normalStrokeColor = ContextCompat.getColor(this, R.color.sequence_button_normal_stroke);
        highlightStrokeColor = ContextCompat.getColor(this, R.color.white);
    }

    private void bindViews() {
        tvRoundIndicator = findViewById(R.id.tvRoundIndicator);
        tvSequenceLength = findViewById(R.id.tvSequenceLength);
        progressRounds = findViewById(R.id.progressRounds);
        cardStatusBanner = findViewById(R.id.cardStatusBanner);
        tvGameStatus = findViewById(R.id.tvGameStatus);

        registerColorButton(
                ColorButton.RED,
                findViewById(R.id.cardBtnRed),
                R.color.sequence_red_base,
                R.color.sequence_red_highlight
        );
        registerColorButton(
                ColorButton.GREEN,
                findViewById(R.id.cardBtnGreen),
                R.color.sequence_green_base,
                R.color.sequence_green_highlight
        );
        registerColorButton(
                ColorButton.BLUE,
                findViewById(R.id.cardBtnBlue),
                R.color.sequence_blue_base,
                R.color.sequence_blue_highlight
        );
        registerColorButton(
                ColorButton.YELLOW,
                findViewById(R.id.cardBtnYellow),
                R.color.sequence_yellow_base,
                R.color.sequence_yellow_highlight
        );
    }

    private void registerColorButton(
            ColorButton color,
            MaterialCardView card,
            int baseColorRes,
            int highlightColorRes
    ) {
        ButtonVisuals visuals = new ButtonVisuals(
                card,
                ContextCompat.getColor(this, baseColorRes),
                ContextCompat.getColor(this, highlightColorRes)
        );
        buttonMap.put(color, visuals);
        card.setOnClickListener(v -> onColorButtonTapped(color));
    }

    private void restoreOrCreateSession(Bundle savedInstanceState) {
        if (savedInstanceState != null && savedInstanceState.containsKey(STATE_SEQUENCE)) {
            String[] sequenceNames = savedInstanceState.getStringArray(STATE_SEQUENCE);
            String gameStateName = savedInstanceState.getString(STATE_GAME_STATE);
            if (sequenceNames != null && sequenceNames.length > 0 && gameStateName != null) {
                List<ColorButton> restoredSeq = new ArrayList<>(sequenceNames.length);
                for (String name : sequenceNames) {
                    restoredSeq.add(ColorButton.valueOf(name));
                }
                engine = new SequenceMemoryEngine(
                        savedInstanceState.getInt(STATE_ROUND, 1),
                        savedInstanceState.getInt(STATE_ROUNDS_COMPLETED, 0),
                        savedInstanceState.getInt(STATE_ATTEMPTS_IN_ROUND, 0),
                        savedInstanceState.getInt(STATE_INPUT_INDEX, 0),
                        savedInstanceState.getInt(STATE_TOTAL_ATTEMPTS, 0),
                        savedInstanceState.getInt(STATE_MISTAKES, 0),
                        restoredSeq,
                        GameState.valueOf(gameStateName)
                );
                startElapsedMs = savedInstanceState.getLong(
                        STATE_START_ELAPSED_MS,
                        SystemClock.elapsedRealtime()
                );
                resultsFinalized = savedInstanceState.getBoolean(STATE_RESULTS_FINALIZED, false);
                if (resultsFinalized) {
                    finalizedResult = new SequenceMemoryResult(
                            SequenceMemoryEngine.GAME_ID,
                            savedInstanceState.getInt(STATE_FINAL_SCORE, 0),
                            savedInstanceState.getDouble(STATE_FINAL_ACCURACY, 0.0),
                            savedInstanceState.getInt(STATE_FINAL_ATTEMPTS, 0),
                            savedInstanceState.getInt(STATE_FINAL_MISTAKES, 0),
                            savedInstanceState.getInt(STATE_FINAL_DURATION, 0),
                            savedInstanceState.getString(STATE_FINAL_COMPLETED_AT, ""),
                            savedInstanceState.getInt(STATE_FINAL_ROUNDS_COMPLETED, 0),
                            savedInstanceState.getBoolean(STATE_FINAL_COMPLETED_ALL, false)
                    );
                }
                return;
            }
        }

        engine = new SequenceMemoryEngine();
        startElapsedMs = SystemClock.elapsedRealtime();
    }

    private void resumeForCurrentState() {
        GameState state = engine.getGameState();
        if (state == GameState.WAITING_FOR_INPUT) {
            showYourTurnBanner();
            setButtonsInteractive(true);
        } else if (state == GameState.SHOWING_RETRY_MESSAGE) {
            setButtonsInteractive(false);
            showRetryBanner();
            mainHandler.postDelayed(this::startRoundPlayback, RETRY_MESSAGE_DELAY_MS);
        } else if (state == GameState.PLAYING_SEQUENCE || state == GameState.PREPARING) {
            setButtonsInteractive(false);
            showWatchBanner();
            mainHandler.postDelayed(this::startRoundPlayback, INITIAL_PREPARE_DELAY_MS);
        } else if (state == GameState.GAME_COMPLETED || state == GameState.GAME_FAILED) {
            setButtonsInteractive(false);
            finalizeSessionIfNeeded();
            navigateToResults();
        }
    }

    private void startRoundPlayback() {
        if (isFinishing() || isDestroyed() || engine.isTerminalState()) {
            return;
        }
        resetAllButtonVisuals();
        setButtonsInteractive(false);
        showWatchBanner();
        engine.beginPlayback();

        List<ColorButton> sequence = engine.getCurrentSequence();
        long offsetMs = 0L;
        for (int i = 0; i < sequence.size(); i++) {
            final ColorButton color = sequence.get(i);
            final long highlightStart = offsetMs;
            final long highlightEnd = highlightStart + PLAYBACK_HIGHLIGHT_MS;

            mainHandler.postDelayed(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    setButtonHighlighted(color, true);
                }
            }, highlightStart);

            mainHandler.postDelayed(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    setButtonHighlighted(color, false);
                }
            }, highlightEnd);

            offsetMs = highlightEnd + PLAYBACK_GAP_MS;
        }

        mainHandler.postDelayed(() -> {
            if (isFinishing() || isDestroyed() || engine.isTerminalState()) {
                return;
            }
            engine.finishPlayback();
            showYourTurnBanner();
            setButtonsInteractive(true);
        }, offsetMs);
    }

    private void onColorButtonTapped(ColorButton color) {
        if (resultsFinalized || engine.getGameState() != GameState.WAITING_FOR_INPUT) {
            return;
        }

        TapOutcome outcome = engine.submitTap(color);
        if (outcome == TapOutcome.IGNORED) {
            return;
        }

        flashTapAcknowledgement(color);

        switch (outcome) {
            case CORRECT_STEP:
                break;

            case ROUND_COMPLETED:
                setButtonsInteractive(false);
                updateHeaderViews();
                showRoundCompleteBanner();
                mainHandler.postDelayed(this::startRoundPlayback, NEXT_ROUND_DELAY_MS);
                break;

            case INCORRECT_RETRY:
                setButtonsInteractive(false);
                showRetryBanner();
                mainHandler.postDelayed(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        engine.prepareNextRoundPlayback();
                        startRoundPlayback();
                    }
                }, RETRY_MESSAGE_DELAY_MS);
                break;

            case ROUND_FAILED_GAME_OVER:
                setButtonsInteractive(false);
                finalizeSessionIfNeeded();
                showEndedBanner();
                mainHandler.postDelayed(this::navigateToResults, TERMINAL_NAV_DELAY_MS);
                break;

            case GAME_COMPLETED:
                setButtonsInteractive(false);
                updateHeaderViews();
                finalizeSessionIfNeeded();
                showCompletedBanner();
                mainHandler.postDelayed(this::navigateToResults, TERMINAL_NAV_DELAY_MS);
                break;

            default:
                break;
        }
    }

    private void flashTapAcknowledgement(ColorButton color) {
        Runnable existing = pendingUnhighlightRunnables.remove(color);
        if (existing != null) {
            mainHandler.removeCallbacks(existing);
        }
        setButtonHighlighted(color, true);
        Runnable unhighlight = () -> {
            pendingUnhighlightRunnables.remove(color);
            if (!isFinishing() && !isDestroyed()) {
                setButtonHighlighted(color, false);
            }
        };
        pendingUnhighlightRunnables.put(color, unhighlight);
        mainHandler.postDelayed(unhighlight, TAP_HIGHLIGHT_MS);
    }

    private void setButtonHighlighted(ColorButton color, boolean highlighted) {
        ButtonVisuals visuals = buttonMap.get(color);
        if (visuals == null) {
            return;
        }
        MaterialCardView card = visuals.cardView;
        card.animate().cancel();
        if (highlighted) {
            card.setCardBackgroundColor(visuals.highlightColor);
            card.setStrokeColor(highlightStrokeColor);
            card.setStrokeWidth(highlightStrokePx);
            card.setCardElevation(highlightElevationPx);
            card.animate()
                    .scaleX(HIGHLIGHT_SCALE)
                    .scaleY(HIGHLIGHT_SCALE)
                    .setDuration(SCALE_ANIM_MS)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            card.setCardBackgroundColor(visuals.baseColor);
            card.setStrokeColor(normalStrokeColor);
            card.setStrokeWidth(normalStrokePx);
            card.setCardElevation(normalElevationPx);
            card.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(SCALE_ANIM_MS)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    private void resetAllButtonVisuals() {
        for (ColorButton color : ColorButton.values()) {
            Runnable pending = pendingUnhighlightRunnables.remove(color);
            if (pending != null) {
                mainHandler.removeCallbacks(pending);
            }
            setButtonHighlighted(color, false);
        }
    }

    private void setButtonsInteractive(boolean interactive) {
        for (ButtonVisuals visuals : buttonMap.values()) {
            visuals.cardView.setClickable(interactive);
            visuals.cardView.setFocusable(interactive);
        }
    }

    private void updateHeaderViews() {
        tvRoundIndicator.setText(getString(
                R.string.sequence_round_format,
                engine.getCurrentRound(),
                SequenceMemoryEngine.TOTAL_ROUNDS
        ));
        tvSequenceLength.setText(getString(
                R.string.sequence_length_format,
                engine.getCurrentSequenceLength()
        ));
        progressRounds.setProgressCompat(engine.getRoundsCompleted(), true);
    }

    private void showWatchBanner() {
        cardStatusBanner.setCardBackgroundColor(
                ContextCompat.getColor(this, R.color.sequence_status_watch_bg)
        );
        tvGameStatus.setTextColor(ContextCompat.getColor(this, R.color.memory_text_primary));
        tvGameStatus.setText(R.string.sequence_status_watch);
    }

    private void showYourTurnBanner() {
        cardStatusBanner.setCardBackgroundColor(
                ContextCompat.getColor(this, R.color.sequence_status_turn_bg)
        );
        tvGameStatus.setTextColor(ContextCompat.getColor(this, R.color.sequence_status_turn_text));
        tvGameStatus.setText(R.string.sequence_status_your_turn);
    }

    private void showRetryBanner() {
        cardStatusBanner.setCardBackgroundColor(
                ContextCompat.getColor(this, R.color.sequence_status_retry_bg)
        );
        tvGameStatus.setTextColor(ContextCompat.getColor(this, R.color.sequence_status_retry_text));
        tvGameStatus.setText(R.string.sequence_status_retry);
    }

    private void showRoundCompleteBanner() {
        cardStatusBanner.setCardBackgroundColor(
                ContextCompat.getColor(this, R.color.sequence_status_turn_bg)
        );
        tvGameStatus.setTextColor(ContextCompat.getColor(this, R.color.sequence_status_turn_text));
        tvGameStatus.setText(R.string.sequence_status_round_complete);
    }

    private void showCompletedBanner() {
        cardStatusBanner.setCardBackgroundColor(
                ContextCompat.getColor(this, R.color.memory_status_saved_bg)
        );
        tvGameStatus.setTextColor(ContextCompat.getColor(this, R.color.memory_status_saved_text));
        tvGameStatus.setText(R.string.sequence_status_completed);
    }

    private void showEndedBanner() {
        cardStatusBanner.setCardBackgroundColor(
                ContextCompat.getColor(this, R.color.sequence_status_ended_bg)
        );
        tvGameStatus.setTextColor(ContextCompat.getColor(this, R.color.memory_text_primary));
        tvGameStatus.setText(R.string.sequence_status_ended);
    }

    private void finalizeSessionIfNeeded() {
        if (resultsFinalized) {
            return;
        }
        long endElapsedMs = SystemClock.elapsedRealtime();
        finalizedResult = SequenceMemoryResult.fromEngine(
                engine,
                startElapsedMs,
                endElapsedMs,
                new Date()
        );
        resultsFinalized = true;
    }

    private void navigateToResults() {
        if (isFinishing() || isDestroyed() || finalizedResult == null) {
            return;
        }
        Intent intent = new Intent(this, SequenceMemoryResultsActivity.class);
        intent.putExtra(SequenceMemoryResult.EXTRA_SCORE, finalizedResult.getScore());
        intent.putExtra(SequenceMemoryResult.EXTRA_ACCURACY, finalizedResult.getAccuracy());
        intent.putExtra(SequenceMemoryResult.EXTRA_ATTEMPTS, finalizedResult.getAttempts());
        intent.putExtra(SequenceMemoryResult.EXTRA_MISTAKES, finalizedResult.getMistakes());
        intent.putExtra(
                SequenceMemoryResult.EXTRA_DURATION_SECONDS,
                finalizedResult.getDurationSeconds()
        );
        intent.putExtra(SequenceMemoryResult.EXTRA_COMPLETED_AT, finalizedResult.getCompletedAt());
        intent.putExtra(
                SequenceMemoryResult.EXTRA_ROUNDS_COMPLETED,
                finalizedResult.getRoundsCompleted()
        );
        intent.putExtra(
                SequenceMemoryResult.EXTRA_COMPLETED_ALL_ROUNDS,
                finalizedResult.isCompletedAllRounds()
        );
        startActivity(intent);
        finish();
    }

    private void registerBackConfirmation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (resultsFinalized || engine.isTerminalState()) {
                    return;
                }
                showExitConfirmationDialog();
            }
        });
    }

    private void showExitConfirmationDialog() {
        if (exitDialog != null && exitDialog.isShowing()) {
            return;
        }
        exitDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.sequence_exit_dialog_title)
                .setMessage(R.string.sequence_exit_dialog_message)
                .setPositiveButton(R.string.sequence_exit_continue, (dialog, which) -> dialog.dismiss())
                .setNegativeButton(R.string.sequence_exit_confirm, (dialog, which) -> {
                    dialog.dismiss();
                    finish();
                })
                .create();
        exitDialog.show();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        List<ColorButton> seq = engine.getCurrentSequence();
        String[] seqNames = new String[seq.size()];
        for (int i = 0; i < seq.size(); i++) {
            seqNames[i] = seq.get(i).name();
        }
        outState.putInt(STATE_ROUND, engine.getCurrentRound());
        outState.putInt(STATE_ROUNDS_COMPLETED, engine.getRoundsCompleted());
        outState.putInt(STATE_ATTEMPTS_IN_ROUND, engine.getAttemptsUsedInRound());
        outState.putInt(STATE_INPUT_INDEX, engine.getInputIndex());
        outState.putInt(STATE_TOTAL_ATTEMPTS, engine.getTotalAttempts());
        outState.putInt(STATE_MISTAKES, engine.getMistakes());
        outState.putStringArray(STATE_SEQUENCE, seqNames);
        outState.putString(STATE_GAME_STATE, engine.getGameState().name());
        outState.putLong(STATE_START_ELAPSED_MS, startElapsedMs);
        outState.putBoolean(STATE_RESULTS_FINALIZED, resultsFinalized);
        if (resultsFinalized && finalizedResult != null) {
            outState.putInt(STATE_FINAL_SCORE, finalizedResult.getScore());
            outState.putDouble(STATE_FINAL_ACCURACY, finalizedResult.getAccuracy());
            outState.putInt(STATE_FINAL_ATTEMPTS, finalizedResult.getAttempts());
            outState.putInt(STATE_FINAL_MISTAKES, finalizedResult.getMistakes());
            outState.putInt(STATE_FINAL_DURATION, finalizedResult.getDurationSeconds());
            outState.putString(STATE_FINAL_COMPLETED_AT, finalizedResult.getCompletedAt());
            outState.putInt(STATE_FINAL_ROUNDS_COMPLETED, finalizedResult.getRoundsCompleted());
            outState.putBoolean(STATE_FINAL_COMPLETED_ALL, finalizedResult.isCompletedAllRounds());
        }
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        pendingUnhighlightRunnables.clear();
        for (ButtonVisuals visuals : buttonMap.values()) {
            visuals.cardView.animate().cancel();
        }
        if (exitDialog != null && exitDialog.isShowing()) {
            exitDialog.dismiss();
        }
        super.onDestroy();
    }

    private static final class ButtonVisuals {
        final MaterialCardView cardView;
        final int baseColor;
        final int highlightColor;

        ButtonVisuals(MaterialCardView cardView, int baseColor, int highlightColor) {
            this.cardView = cardView;
            this.baseColor = baseColor;
            this.highlightColor = highlightColor;
        }
    }
}
