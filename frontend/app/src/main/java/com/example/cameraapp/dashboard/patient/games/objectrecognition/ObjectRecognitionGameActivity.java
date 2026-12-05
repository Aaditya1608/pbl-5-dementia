package com.example.cameraapp.dashboard.patient.games.objectrecognition;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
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
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Object Recognition (GAME_003) gameplay screen.
 *
 * <p>Displays 10 sequential questions, each showing one photograph and four text-only
 * answer buttons.  Tapping an answer locks all buttons, shows feedback for 1.5 s, then
 * advances automatically.  The screen is fully offline; no network access is performed
 * here.</p>
 */
public class ObjectRecognitionGameActivity extends AppCompatActivity {

    // -------------------------------------------------------------------------
    // Constants
    // -------------------------------------------------------------------------

    private static final long FEEDBACK_DELAY_MS    = 1500L;
    private static final long NAV_RESULTS_DELAY_MS = 300L;

    // Bundle state keys
    private static final String STATE_OBJ_DRAWABLES          = "objrec_drawables";
    private static final String STATE_CHOICES_FLAT            = "objrec_choices_flat";
    private static final String STATE_CORRECT_INDICES         = "objrec_correct_indices";
    private static final String STATE_CURRENT_Q              = "objrec_current_q";
    private static final String STATE_MISTAKES               = "objrec_mistakes";
    private static final String STATE_GAME_COMPLETED         = "objrec_game_completed";
    private static final String STATE_START_ELAPSED_MS       = "objrec_start_elapsed_ms";
    private static final String STATE_RESULTS_FINALIZED      = "objrec_results_finalized";
    private static final String STATE_SHOWING_FEEDBACK       = "objrec_showing_feedback";
    private static final String STATE_FINAL_SCORE            = "objrec_final_score";
    private static final String STATE_FINAL_ACCURACY         = "objrec_final_accuracy";
    private static final String STATE_FINAL_ATTEMPTS         = "objrec_final_attempts";
    private static final String STATE_FINAL_MISTAKES         = "objrec_final_mistakes";
    private static final String STATE_FINAL_DURATION         = "objrec_final_duration";
    private static final String STATE_FINAL_COMPLETED_AT     = "objrec_final_completed_at";

    // -------------------------------------------------------------------------
    // Fields
    // -------------------------------------------------------------------------

    private ObjectRecognitionEngine engine;
    private long startElapsedMs;
    private boolean resultsFinalized  = false;
    private boolean showingFeedback   = false;
    private ObjectRecognitionResult finalizedResult;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private AlertDialog exitDialog;

    // Views
    private TextView       tvQuestionNumber;
    private ProgressBar    progressQuestion;
    private ImageView      ivObjectPhoto;
    private TextView       tvFeedback;
    private MaterialButton btnChoice0;
    private MaterialButton btnChoice1;
    private MaterialButton btnChoice2;
    private MaterialButton btnChoice3;
    private MaterialButton[] choiceButtons;

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_object_recognition_game);

        applyWindowInsets();
        bindViews();
        restoreOrCreateSession(savedInstanceState);
        registerBackConfirmation();

        // If we were already finalized before this onCreate (e.g. rapid rotation after
        // question 10), go straight to results.
        if (resultsFinalized && finalizedResult != null) {
            navigateToResults();
            return;
        }

        renderCurrentQuestion();

        // If the Activity is recreated while feedback was showing, re-schedule the
        // advance so the user does not get stuck on a locked screen.
        if (showingFeedback) {
            scheduleAdvance();
        }
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        if (exitDialog != null && exitDialog.isShowing()) {
            exitDialog.dismiss();
        }
        super.onDestroy();
    }

    // -------------------------------------------------------------------------
    // Window insets
    // -------------------------------------------------------------------------

    private void applyWindowInsets() {
        View root = findViewById(R.id.objRecGameRoot);
        final int initialLeft   = root.getPaddingLeft();
        final int initialTop    = root.getPaddingTop();
        final int initialRight  = root.getPaddingRight();
        final int initialBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    initialLeft   + bars.left,
                    initialTop    + bars.top,
                    initialRight  + bars.right,
                    initialBottom + bars.bottom
            );
            return insets;
        });
    }

    // -------------------------------------------------------------------------
    // View binding
    // -------------------------------------------------------------------------

    private void bindViews() {
        tvQuestionNumber  = findViewById(R.id.tvQuestionNumber);
        progressQuestion  = findViewById(R.id.progressQuestion);
        ivObjectPhoto     = findViewById(R.id.ivObjectPhoto);
        tvFeedback        = findViewById(R.id.tvFeedback);
        btnChoice0        = findViewById(R.id.btnChoice0);
        btnChoice1        = findViewById(R.id.btnChoice1);
        btnChoice2        = findViewById(R.id.btnChoice2);
        btnChoice3        = findViewById(R.id.btnChoice3);
        choiceButtons     = new MaterialButton[]{btnChoice0, btnChoice1, btnChoice2, btnChoice3};
    }

    // -------------------------------------------------------------------------
    // Session management
    // -------------------------------------------------------------------------

    private void restoreOrCreateSession(Bundle savedInstanceState) {
        if (savedInstanceState != null && savedInstanceState.containsKey(STATE_OBJ_DRAWABLES)) {
            int[]     drawableIds  = savedInstanceState.getIntArray(STATE_OBJ_DRAWABLES);
            String[]  choicesFlat  = savedInstanceState.getStringArray(STATE_CHOICES_FLAT);
            int[]     correctIdx   = savedInstanceState.getIntArray(STATE_CORRECT_INDICES);
            int       currentQ     = savedInstanceState.getInt(STATE_CURRENT_Q, 0);
            int       mistakes     = savedInstanceState.getInt(STATE_MISTAKES, 0);
            boolean   gameDone     = savedInstanceState.getBoolean(STATE_GAME_COMPLETED, false);

            if (drawableIds != null && drawableIds.length == ObjectRecognitionEngine.TOTAL_QUESTIONS
                    && choicesFlat != null
                    && choicesFlat.length == ObjectRecognitionEngine.TOTAL_QUESTIONS
                                            * ObjectRecognitionEngine.CHOICES_PER_Q
                    && correctIdx != null
                    && correctIdx.length == ObjectRecognitionEngine.TOTAL_QUESTIONS) {

                // Rebuild session object list from drawable IDs.
                List<ObjectRecognitionEngine.ObjectItem> sessionObjects = new ArrayList<>(
                        ObjectRecognitionEngine.TOTAL_QUESTIONS);
                for (int resId : drawableIds) {
                    ObjectRecognitionEngine.ObjectItem item =
                            ObjectRecognitionEngine.findByDrawableResId(resId);
                    if (item == null) {
                        // Safety fallback: re-generate a fresh session.
                        createFreshSession();
                        return;
                    }
                    sessionObjects.add(item);
                }

                // Reshape the flat choices array back to [TOTAL_Q][CHOICES_PER_Q].
                int Q = ObjectRecognitionEngine.TOTAL_QUESTIONS;
                int C = ObjectRecognitionEngine.CHOICES_PER_Q;
                String[][] choiceLabels = new String[Q][C];
                for (int q = 0; q < Q; q++) {
                    for (int c = 0; c < C; c++) {
                        choiceLabels[q][c] = choicesFlat[q * C + c];
                    }
                }

                engine = new ObjectRecognitionEngine(
                        sessionObjects,
                        choiceLabels,
                        correctIdx,
                        currentQ,
                        mistakes,
                        gameDone
                );

                startElapsedMs   = savedInstanceState.getLong(STATE_START_ELAPSED_MS,
                                                              SystemClock.elapsedRealtime());
                resultsFinalized = savedInstanceState.getBoolean(STATE_RESULTS_FINALIZED, false);
                showingFeedback  = savedInstanceState.getBoolean(STATE_SHOWING_FEEDBACK, false);

                if (resultsFinalized) {
                    finalizedResult = new ObjectRecognitionResult(
                            ObjectRecognitionEngine.GAME_ID,
                            savedInstanceState.getInt(STATE_FINAL_SCORE, 0),
                            savedInstanceState.getDouble(STATE_FINAL_ACCURACY, 0.0),
                            savedInstanceState.getInt(STATE_FINAL_ATTEMPTS, 0),
                            savedInstanceState.getInt(STATE_FINAL_MISTAKES, 0),
                            savedInstanceState.getInt(STATE_FINAL_DURATION, 0),
                            savedInstanceState.getString(STATE_FINAL_COMPLETED_AT, "")
                    );
                }
                return;
            }
        }

        createFreshSession();
    }

    private void createFreshSession() {
        engine          = new ObjectRecognitionEngine();
        startElapsedMs  = SystemClock.elapsedRealtime();
        resultsFinalized = false;
        showingFeedback  = false;
    }

    // -------------------------------------------------------------------------
    // UI rendering
    // -------------------------------------------------------------------------

    private void renderCurrentQuestion() {
        if (engine.isGameCompleted() || resultsFinalized) {
            return;
        }

        int questionIndex = engine.getCurrentQuestionIndex();
        int displayNumber = questionIndex + 1; // 1-based for the user

        tvQuestionNumber.setText(getString(R.string.objrec_question_format,
                displayNumber, ObjectRecognitionEngine.TOTAL_QUESTIONS));
        progressQuestion.setProgress(questionIndex);

        ObjectRecognitionEngine.ObjectItem obj = engine.getCurrentObject();

        // Photograph
        ivObjectPhoto.setImageResource(obj.getDrawableResId());
        ivObjectPhoto.setContentDescription(
                getString(R.string.objrec_photo_cd));

        // Clear any previous feedback
        tvFeedback.setText("");
        tvFeedback.setVisibility(View.INVISIBLE);

        // Answer buttons
        String[] choices = engine.getChoicesForCurrentQuestion();
        for (int i = 0; i < choiceButtons.length; i++) {
            MaterialButton btn = choiceButtons[i];
            btn.setText(choices[i]);
            btn.setEnabled(true);
            btn.setAlpha(1f);
            btn.setContentDescription(
                    getString(R.string.objrec_choice_cd, choices[i]));

            // Reset stroke/tint to default
            btn.setStrokeColor(
                    ContextCompat.getColorStateList(this, R.color.memory_divider));
            btn.setTextColor(
                    ContextCompat.getColor(this, R.color.memory_text_primary));
            btn.setBackgroundTintList(
                    ContextCompat.getColorStateList(this, android.R.color.transparent));

            final int choiceIndex = i;
            btn.setOnClickListener(v -> onChoiceTapped(choiceIndex));
        }
    }

    // -------------------------------------------------------------------------
    // Answer handling
    // -------------------------------------------------------------------------

    private void onChoiceTapped(int choiceIndex) {
        if (showingFeedback || resultsFinalized || engine.isGameCompleted()) {
            return;
        }

        // Lock all buttons immediately to prevent duplicate taps.
        lockAllButtons();
        showingFeedback = true;

        int q = engine.getCurrentQuestionIndex();
        boolean correct = engine.submitAnswer(choiceIndex);

        // Show feedback text
        if (correct) {
            tvFeedback.setText(R.string.objrec_feedback_correct);
            tvFeedback.setTextColor(
                    ContextCompat.getColor(this, R.color.memory_status_saved_text));
        } else {
            String correctName = engine.getCorrectNameForQuestion(q);
            tvFeedback.setText(getString(R.string.objrec_feedback_incorrect, correctName));
            tvFeedback.setTextColor(
                    ContextCompat.getColor(this, R.color.memory_status_error_text));
        }
        tvFeedback.setVisibility(View.VISIBLE);

        // Highlight correct answer button (green), incorrect selection (red)
        int correctChoiceIdx = engine.getCorrectChoiceIndexForQuestion(q);
        for (int i = 0; i < choiceButtons.length; i++) {
            if (i == correctChoiceIdx) {
                choiceButtons[i].setStrokeColor(
                        ContextCompat.getColorStateList(this, R.color.memory_card_matched_stroke));
                choiceButtons[i].setTextColor(
                        ContextCompat.getColor(this, R.color.memory_status_saved_text));
            } else if (i == choiceIndex && !correct) {
                choiceButtons[i].setStrokeColor(
                        ContextCompat.getColorStateList(this, R.color.memory_status_error_bg));
                choiceButtons[i].setTextColor(
                        ContextCompat.getColor(this, R.color.memory_status_error_text));
                choiceButtons[i].setAlpha(0.7f);
            } else {
                choiceButtons[i].setAlpha(0.45f);
            }
        }

        // If this was the final question, finalize metrics now so the timer stops
        // before the delay expires.
        if (engine.isGameCompleted() && !resultsFinalized) {
            long endElapsedMs = SystemClock.elapsedRealtime();
            finalizedResult = ObjectRecognitionResult.fromEngine(
                    engine,
                    startElapsedMs,
                    endElapsedMs,
                    new Date()
            );
            resultsFinalized = true;
        }

        scheduleAdvance();
    }

    private void scheduleAdvance() {
        mainHandler.removeCallbacksAndMessages(null);
        mainHandler.postDelayed(this::advanceOrFinish, FEEDBACK_DELAY_MS);
    }

    private void advanceOrFinish() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        showingFeedback = false;

        if (resultsFinalized && finalizedResult != null) {
            mainHandler.postDelayed(this::navigateToResults, NAV_RESULTS_DELAY_MS);
        } else {
            renderCurrentQuestion();
        }
    }

    // -------------------------------------------------------------------------
    // Lock / unlock buttons
    // -------------------------------------------------------------------------

    private void lockAllButtons() {
        for (MaterialButton btn : choiceButtons) {
            btn.setEnabled(false);
        }
    }

    // -------------------------------------------------------------------------
    // Navigation
    // -------------------------------------------------------------------------

    private void navigateToResults() {
        if (isFinishing() || isDestroyed() || finalizedResult == null) {
            return;
        }
        Intent intent = new Intent(this, ObjectRecognitionResultsActivity.class);
        intent.putExtra(ObjectRecognitionResult.EXTRA_SCORE,            finalizedResult.getScore());
        intent.putExtra(ObjectRecognitionResult.EXTRA_ACCURACY,         finalizedResult.getAccuracy());
        intent.putExtra(ObjectRecognitionResult.EXTRA_ATTEMPTS,         finalizedResult.getAttempts());
        intent.putExtra(ObjectRecognitionResult.EXTRA_MISTAKES,         finalizedResult.getMistakes());
        intent.putExtra(ObjectRecognitionResult.EXTRA_DURATION_SECONDS, finalizedResult.getDurationSeconds());
        intent.putExtra(ObjectRecognitionResult.EXTRA_COMPLETED_AT,     finalizedResult.getCompletedAt());
        startActivity(intent);
        finish();
    }

    // -------------------------------------------------------------------------
    // Back navigation
    // -------------------------------------------------------------------------

    private void registerBackConfirmation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (resultsFinalized || engine.isGameCompleted()) {
                    // Should not normally happen (we finish() on completion) but guard anyway.
                    return;
                }
                showExitDialog();
            }
        });
    }

    private void showExitDialog() {
        if (exitDialog != null && exitDialog.isShowing()) {
            return;
        }
        exitDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.objrec_exit_title)
                .setMessage(R.string.objrec_exit_message)
                .setPositiveButton(R.string.objrec_exit_continue, (dialog, which) -> dialog.dismiss())
                .setNegativeButton(R.string.objrec_exit_confirm, (dialog, which) -> {
                    dialog.dismiss();
                    finish();
                })
                .create();
        exitDialog.show();
    }

    // -------------------------------------------------------------------------
    // State preservation
    // -------------------------------------------------------------------------

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Serialise session object list as an array of drawable resource IDs.
        List<ObjectRecognitionEngine.ObjectItem> objects = engine.getSessionObjects();
        int[] drawableIds = new int[objects.size()];
        for (int i = 0; i < objects.size(); i++) {
            drawableIds[i] = objects.get(i).getDrawableResId();
        }
        outState.putIntArray(STATE_OBJ_DRAWABLES, drawableIds);

        // Flatten choices [TOTAL_Q][CHOICES_PER_Q] → one String[].
        String[][] choices = engine.getChoiceLabels();
        int Q = ObjectRecognitionEngine.TOTAL_QUESTIONS;
        int C = ObjectRecognitionEngine.CHOICES_PER_Q;
        String[] flat = new String[Q * C];
        for (int q = 0; q < Q; q++) {
            for (int c = 0; c < C; c++) {
                flat[q * C + c] = choices[q][c];
            }
        }
        outState.putStringArray(STATE_CHOICES_FLAT, flat);

        outState.putIntArray(STATE_CORRECT_INDICES, engine.getCorrectChoiceIndex());
        outState.putInt(STATE_CURRENT_Q,            engine.getCurrentQuestionIndex());
        outState.putInt(STATE_MISTAKES,             engine.getMistakes());
        outState.putBoolean(STATE_GAME_COMPLETED,   engine.isGameCompleted());
        outState.putLong(STATE_START_ELAPSED_MS,    startElapsedMs);
        outState.putBoolean(STATE_RESULTS_FINALIZED, resultsFinalized);
        outState.putBoolean(STATE_SHOWING_FEEDBACK,  showingFeedback);

        if (resultsFinalized && finalizedResult != null) {
            outState.putInt(STATE_FINAL_SCORE,          finalizedResult.getScore());
            outState.putDouble(STATE_FINAL_ACCURACY,    finalizedResult.getAccuracy());
            outState.putInt(STATE_FINAL_ATTEMPTS,       finalizedResult.getAttempts());
            outState.putInt(STATE_FINAL_MISTAKES,       finalizedResult.getMistakes());
            outState.putInt(STATE_FINAL_DURATION,       finalizedResult.getDurationSeconds());
            outState.putString(STATE_FINAL_COMPLETED_AT, finalizedResult.getCompletedAt());
        }
    }
}
