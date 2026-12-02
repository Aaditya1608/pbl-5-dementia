package com.example.cameraapp.dashboard.patient.games.memorymatch;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.GridLayout;
import android.widget.ImageView;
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
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Gameplay screen for Memory Match (GAME_001).
 * Presents a 3x4 grid of 12 cards (6 everyday object pairs) with gentle flip animations.
 */
public class MemoryMatchGameActivity extends AppCompatActivity {

    private static final int GRID_COLUMNS = 3;
    private static final int GRID_ROWS = 4;
    private static final long FLIP_HALF_DURATION_MS = 160L;
    private static final long MISMATCH_DISPLAY_DELAY_MS = 900L;
    private static final long COMPLETION_NAV_DELAY_MS = 750L;

    private static final String STATE_CARD_TYPES = "state_card_types";
    private static final String STATE_CARD_STATES = "state_card_states";
    private static final String STATE_ATTEMPTS = "state_attempts";
    private static final String STATE_MISTAKES = "state_mistakes";
    private static final String STATE_MATCHED_PAIRS = "state_matched_pairs";
    private static final String STATE_FIRST_INDEX = "state_first_index";
    private static final String STATE_SECOND_INDEX = "state_second_index";
    private static final String STATE_EVALUATING_MISMATCH = "state_evaluating_mismatch";
    private static final String STATE_GAME_COMPLETED = "state_game_completed";
    private static final String STATE_START_ELAPSED_MS = "state_start_elapsed_ms";
    private static final String STATE_RESULTS_FINALIZED = "state_results_finalized";
    private static final String STATE_FINAL_SCORE = "state_final_score";
    private static final String STATE_FINAL_ACCURACY = "state_final_accuracy";
    private static final String STATE_FINAL_ATTEMPTS = "state_final_attempts";
    private static final String STATE_FINAL_MISTAKES = "state_final_mistakes";
    private static final String STATE_FINAL_DURATION = "state_final_duration";
    private static final String STATE_FINAL_COMPLETED_AT = "state_final_completed_at";

    private MemoryMatchEngine engine;
    private long startElapsedMs;
    private boolean resultsFinalized = false;
    private MemoryMatchResult finalizedResult;

    private TextView tvPairsFound;
    private TextView tvAttempts;
    private GridLayout gridMemoryCards;

    private final List<CardViewHolder> cardHolders = new ArrayList<>(MemoryMatchEngine.TOTAL_CARDS);
    private final List<Animator> activeAnimators = new ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private AlertDialog exitDialog;

    private int cardBackBgColor;
    private int cardBackStrokeColor;
    private int cardFrontBgColor;
    private int cardFrontStrokeColor;
    private int cardMatchedBgColor;
    private int cardMatchedStrokeColor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_memory_match_game);

        initColors();
        applyWindowInsets();

        tvPairsFound = findViewById(R.id.tvPairsFound);
        tvAttempts = findViewById(R.id.tvAttempts);
        gridMemoryCards = findViewById(R.id.gridMemoryCards);

        restoreOrCreateSession(savedInstanceState);
        buildCardGrid();
        updateStatusHeader();
        registerBackConfirmation();

        if (resultsFinalized && finalizedResult != null) {
            navigateToResults();
            return;
        }

        if (engine.isEvaluatingMismatch()) {
            scheduleMismatchFlipBack(MISMATCH_DISPLAY_DELAY_MS);
        }
    }

    private void initColors() {
        cardBackBgColor = ContextCompat.getColor(this, R.color.memory_card_back_bg);
        cardBackStrokeColor = ContextCompat.getColor(this, R.color.memory_card_back_stroke);
        cardFrontBgColor = ContextCompat.getColor(this, R.color.memory_card_front_bg);
        cardFrontStrokeColor = ContextCompat.getColor(this, R.color.memory_card_front_stroke);
        cardMatchedBgColor = ContextCompat.getColor(this, R.color.memory_card_matched_bg);
        cardMatchedStrokeColor = ContextCompat.getColor(this, R.color.memory_card_matched_stroke);
    }

    private void applyWindowInsets() {
        View root = findViewById(R.id.memoryGameRoot);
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

    private void restoreOrCreateSession(Bundle savedInstanceState) {
        if (savedInstanceState != null && savedInstanceState.containsKey(STATE_CARD_TYPES)) {
            String[] typeNames = savedInstanceState.getStringArray(STATE_CARD_TYPES);
            int[] stateOrdinals = savedInstanceState.getIntArray(STATE_CARD_STATES);
            if (typeNames != null && stateOrdinals != null
                    && typeNames.length == MemoryMatchEngine.TOTAL_CARDS
                    && stateOrdinals.length == MemoryMatchEngine.TOTAL_CARDS) {
                List<MemoryCard> restored = new ArrayList<>(MemoryMatchEngine.TOTAL_CARDS);
                MemoryCard.State[] states = MemoryCard.State.values();
                for (int i = 0; i < MemoryMatchEngine.TOTAL_CARDS; i++) {
                    MemoryCard.ObjectType type = MemoryCard.ObjectType.valueOf(typeNames[i]);
                    MemoryCard.State state = states[stateOrdinals[i]];
                    restored.add(new MemoryCard(type, state));
                }
                engine = new MemoryMatchEngine(
                        restored,
                        savedInstanceState.getInt(STATE_ATTEMPTS, 0),
                        savedInstanceState.getInt(STATE_MISTAKES, 0),
                        savedInstanceState.getInt(STATE_MATCHED_PAIRS, 0),
                        savedInstanceState.getInt(STATE_FIRST_INDEX, -1),
                        savedInstanceState.getInt(STATE_SECOND_INDEX, -1),
                        savedInstanceState.getBoolean(STATE_EVALUATING_MISMATCH, false),
                        savedInstanceState.getBoolean(STATE_GAME_COMPLETED, false)
                );
                startElapsedMs = savedInstanceState.getLong(STATE_START_ELAPSED_MS, SystemClock.elapsedRealtime());
                resultsFinalized = savedInstanceState.getBoolean(STATE_RESULTS_FINALIZED, false);
                if (resultsFinalized) {
                    finalizedResult = new MemoryMatchResult(
                            MemoryMatchEngine.GAME_ID,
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

        engine = new MemoryMatchEngine();
        startElapsedMs = SystemClock.elapsedRealtime();
    }

    private void buildCardGrid() {
        gridMemoryCards.removeAllViews();
        cardHolders.clear();

        LayoutInflater inflater = LayoutInflater.from(this);
        float density = getResources().getDisplayMetrics().density;
        int cardMarginPx = Math.round(6 * density);
        float cameraDistance = 8000f * density;

        for (int i = 0; i < MemoryMatchEngine.TOTAL_CARDS; i++) {
            final int index = i;
            MaterialCardView cardView = (MaterialCardView) inflater.inflate(
                    R.layout.item_memory_card,
                    gridMemoryCards,
                    false
            );
            cardView.setCameraDistance(cameraDistance);

            int row = i / GRID_COLUMNS;
            int col = i % GRID_COLUMNS;
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(row, 1f),
                    GridLayout.spec(col, 1f)
            );
            params.width = 0;
            params.height = 0;
            params.setMargins(cardMarginPx, cardMarginPx, cardMarginPx, cardMarginPx);
            cardView.setLayoutParams(params);

            CardViewHolder holder = new CardViewHolder(cardView);
            cardHolders.add(holder);

            applyCardStateImmediate(index);

            cardView.setOnClickListener(v -> onCardTapped(index));
            gridMemoryCards.addView(cardView);
        }
    }

    private void onCardTapped(int index) {
        if (resultsFinalized || engine.isGameCompleted()) {
            return;
        }

        MemoryMatchEngine.TapResult result = engine.tapCard(index);
        if (result.getOutcome() == MemoryMatchEngine.TapOutcome.IGNORED) {
            return;
        }

        updateStatusHeader();

        if (result.getOutcome() == MemoryMatchEngine.TapOutcome.FIRST_CARD_REVEALED) {
            animateFlipToFront(result.getFirstIndex(), null);
        } else if (result.getOutcome() == MemoryMatchEngine.TapOutcome.MATCH_FOUND) {
            final int firstIdx = result.getFirstIndex();
            final int secondIdx = result.getSecondIndex();
            final boolean completed = result.isGameCompleted();

            if (completed && !resultsFinalized) {
                // Stop timer and finalize metrics immediately when the sixth pair is matched.
                long endElapsedMs = SystemClock.elapsedRealtime();
                finalizedResult = MemoryMatchResult.fromEngine(
                        engine,
                        startElapsedMs,
                        endElapsedMs,
                        new Date()
                );
                resultsFinalized = true;
                disableAllCards();
            }

            animateFlipToFront(secondIdx, () -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                showMatchedFeedback(firstIdx);
                showMatchedFeedback(secondIdx);

                if (completed) {
                    mainHandler.postDelayed(this::navigateToResults, COMPLETION_NAV_DELAY_MS);
                }
            });
        } else if (result.getOutcome() == MemoryMatchEngine.TapOutcome.MISMATCH_FOUND) {
            animateFlipToFront(result.getSecondIndex(), () -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                scheduleMismatchFlipBack(MISMATCH_DISPLAY_DELAY_MS);
            });
        }
    }

    private void scheduleMismatchFlipBack(long delayMs) {
        mainHandler.postDelayed(() -> {
            if (isFinishing() || isDestroyed() || !engine.isEvaluatingMismatch()) {
                return;
            }
            final int firstIdx = engine.getFirstSelectedIndex();
            final int secondIdx = engine.getSecondSelectedIndex();

            animateFlipToBack(firstIdx, null);
            animateFlipToBack(secondIdx, () -> {
                if (!isFinishing() && !isDestroyed()) {
                    engine.resolveMismatch();
                }
            });
        }, delayMs);
    }

    private void animateFlipToFront(int index, Runnable onEnd) {
        if (index < 0 || index >= cardHolders.size()) {
            return;
        }
        CardViewHolder holder = cardHolders.get(index);
        MemoryCard card = engine.getCard(index);
        holder.cancelCurrentFlip();
        holder.cardView.setRotationY(0f);

        ObjectAnimator firstHalf = ObjectAnimator.ofFloat(holder.cardView, View.ROTATION_Y, 0f, 90f);
        firstHalf.setDuration(FLIP_HALF_DURATION_MS);
        firstHalf.setInterpolator(new AccelerateInterpolator());

        ObjectAnimator secondHalf = ObjectAnimator.ofFloat(holder.cardView, View.ROTATION_Y, -90f, 0f);
        secondHalf.setDuration(FLIP_HALF_DURATION_MS);
        secondHalf.setInterpolator(new DecelerateInterpolator());

        firstHalf.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                bindFrontVisuals(holder, card);
                holder.cardView.setRotationY(-90f);
                holder.currentFlip = secondHalf;
                secondHalf.start();
            }
        });

        secondHalf.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                activeAnimators.remove(secondHalf);
                holder.currentFlip = null;
                if (onEnd != null && !isFinishing() && !isDestroyed()) {
                    onEnd.run();
                }
            }
        });

        activeAnimators.add(firstHalf);
        activeAnimators.add(secondHalf);
        holder.currentFlip = firstHalf;
        firstHalf.start();
    }

    private void animateFlipToBack(int index, Runnable onEnd) {
        if (index < 0 || index >= cardHolders.size()) {
            if (onEnd != null) {
                onEnd.run();
            }
            return;
        }
        CardViewHolder holder = cardHolders.get(index);
        holder.cancelCurrentFlip();
        holder.cardView.setRotationY(0f);

        ObjectAnimator firstHalf = ObjectAnimator.ofFloat(holder.cardView, View.ROTATION_Y, 0f, 90f);
        firstHalf.setDuration(FLIP_HALF_DURATION_MS);
        firstHalf.setInterpolator(new AccelerateInterpolator());

        ObjectAnimator secondHalf = ObjectAnimator.ofFloat(holder.cardView, View.ROTATION_Y, -90f, 0f);
        secondHalf.setDuration(FLIP_HALF_DURATION_MS);
        secondHalf.setInterpolator(new DecelerateInterpolator());

        firstHalf.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                bindBackVisuals(holder, index);
                holder.cardView.setRotationY(-90f);
                holder.currentFlip = secondHalf;
                secondHalf.start();
            }
        });

        secondHalf.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                activeAnimators.remove(secondHalf);
                holder.currentFlip = null;
                if (onEnd != null && !isFinishing() && !isDestroyed()) {
                    onEnd.run();
                }
            }
        });

        activeAnimators.add(firstHalf);
        activeAnimators.add(secondHalf);
        holder.currentFlip = firstHalf;
        firstHalf.start();
    }

    private void applyCardStateImmediate(int index) {
        CardViewHolder holder = cardHolders.get(index);
        MemoryCard card = engine.getCard(index);
        if (card.isFaceDown()) {
            bindBackVisuals(holder, index);
        } else if (card.isFaceUp()) {
            bindFrontVisuals(holder, card);
        } else {
            bindMatchedVisuals(holder, card);
        }
    }

    private void bindBackVisuals(CardViewHolder holder, int index) {
        holder.cardView.setCardBackgroundColor(cardBackBgColor);
        holder.cardView.setStrokeColor(cardBackStrokeColor);
        holder.cardView.setClickable(true);
        holder.ivCardBack.setVisibility(View.VISIBLE);
        holder.ivCardFront.setVisibility(View.GONE);
        holder.ivMatchedBadge.setVisibility(View.GONE);
        holder.cardView.setContentDescription(getString(R.string.memory_card_face_down_cd, index + 1));
    }

    private void bindFrontVisuals(CardViewHolder holder, MemoryCard card) {
        holder.cardView.setCardBackgroundColor(cardFrontBgColor);
        holder.cardView.setStrokeColor(cardFrontStrokeColor);
        holder.ivCardBack.setVisibility(View.GONE);
        holder.ivCardFront.setImageResource(card.getObjectType().getDrawableResId());
        holder.ivCardFront.setVisibility(View.VISIBLE);
        holder.ivMatchedBadge.setVisibility(View.GONE);
        String label = getString(card.getObjectType().getLabelResId());
        holder.cardView.setContentDescription(getString(R.string.memory_card_face_up_cd, label));
    }

    private void bindMatchedVisuals(CardViewHolder holder, MemoryCard card) {
        holder.cardView.setCardBackgroundColor(cardMatchedBgColor);
        holder.cardView.setStrokeColor(cardMatchedStrokeColor);
        holder.cardView.setClickable(false);
        holder.ivCardBack.setVisibility(View.GONE);
        holder.ivCardFront.setImageResource(card.getObjectType().getDrawableResId());
        holder.ivCardFront.setVisibility(View.VISIBLE);
        holder.ivMatchedBadge.setAlpha(1f);
        holder.ivMatchedBadge.setVisibility(View.VISIBLE);
        String label = getString(card.getObjectType().getLabelResId());
        holder.cardView.setContentDescription(getString(R.string.memory_card_matched_cd, label));
    }

    private void showMatchedFeedback(int index) {
        if (index < 0 || index >= cardHolders.size()) {
            return;
        }
        CardViewHolder holder = cardHolders.get(index);
        MemoryCard card = engine.getCard(index);
        bindMatchedVisuals(holder, card);

        holder.ivMatchedBadge.setAlpha(0f);
        holder.ivMatchedBadge.animate()
                .alpha(1f)
                .setDuration(220L)
                .start();

        holder.cardView.animate()
                .scaleX(1.04f)
                .scaleY(1.04f)
                .setDuration(140L)
                .withEndAction(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        holder.cardView.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(140L)
                                .start();
                    }
                })
                .start();
    }

    private void disableAllCards() {
        for (CardViewHolder holder : cardHolders) {
            holder.cardView.setClickable(false);
        }
    }

    private void updateStatusHeader() {
        tvPairsFound.setText(getString(
                R.string.memory_match_pairs_format,
                engine.getMatchedPairs(),
                MemoryMatchEngine.TOTAL_PAIRS
        ));
        tvAttempts.setText(getString(
                R.string.memory_match_attempts_format,
                engine.getAttempts()
        ));
    }

    private void navigateToResults() {
        if (isFinishing() || isDestroyed() || finalizedResult == null) {
            return;
        }
        Intent intent = new Intent(this, MemoryMatchResultsActivity.class);
        intent.putExtra(MemoryMatchResult.EXTRA_SCORE, finalizedResult.getScore());
        intent.putExtra(MemoryMatchResult.EXTRA_ACCURACY, finalizedResult.getAccuracy());
        intent.putExtra(MemoryMatchResult.EXTRA_ATTEMPTS, finalizedResult.getAttempts());
        intent.putExtra(MemoryMatchResult.EXTRA_MISTAKES, finalizedResult.getMistakes());
        intent.putExtra(MemoryMatchResult.EXTRA_DURATION_SECONDS, finalizedResult.getDurationSeconds());
        intent.putExtra(MemoryMatchResult.EXTRA_COMPLETED_AT, finalizedResult.getCompletedAt());
        startActivity(intent);
        finish();
    }

    private void registerBackConfirmation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (resultsFinalized || engine.isGameCompleted()) {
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
                .setTitle(R.string.memory_exit_dialog_title)
                .setMessage(R.string.memory_exit_dialog_message)
                .setPositiveButton(R.string.memory_exit_continue, (dialog, which) -> dialog.dismiss())
                .setNegativeButton(R.string.memory_exit_confirm, (dialog, which) -> {
                    dialog.dismiss();
                    finish();
                })
                .create();
        exitDialog.show();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        String[] typeNames = new String[MemoryMatchEngine.TOTAL_CARDS];
        int[] stateOrdinals = new int[MemoryMatchEngine.TOTAL_CARDS];
        List<MemoryCard> cards = engine.getCards();
        for (int i = 0; i < MemoryMatchEngine.TOTAL_CARDS; i++) {
            MemoryCard card = cards.get(i);
            typeNames[i] = card.getObjectType().name();
            stateOrdinals[i] = card.getState().ordinal();
        }
        outState.putStringArray(STATE_CARD_TYPES, typeNames);
        outState.putIntArray(STATE_CARD_STATES, stateOrdinals);
        outState.putInt(STATE_ATTEMPTS, engine.getAttempts());
        outState.putInt(STATE_MISTAKES, engine.getMistakes());
        outState.putInt(STATE_MATCHED_PAIRS, engine.getMatchedPairs());
        outState.putInt(STATE_FIRST_INDEX, engine.getFirstSelectedIndex());
        outState.putInt(STATE_SECOND_INDEX, engine.getSecondSelectedIndex());
        outState.putBoolean(STATE_EVALUATING_MISMATCH, engine.isEvaluatingMismatch());
        outState.putBoolean(STATE_GAME_COMPLETED, engine.isGameCompleted());
        outState.putLong(STATE_START_ELAPSED_MS, startElapsedMs);
        outState.putBoolean(STATE_RESULTS_FINALIZED, resultsFinalized);
        if (resultsFinalized && finalizedResult != null) {
            outState.putInt(STATE_FINAL_SCORE, finalizedResult.getScore());
            outState.putDouble(STATE_FINAL_ACCURACY, finalizedResult.getAccuracy());
            outState.putInt(STATE_FINAL_ATTEMPTS, finalizedResult.getAttempts());
            outState.putInt(STATE_FINAL_MISTAKES, finalizedResult.getMistakes());
            outState.putInt(STATE_FINAL_DURATION, finalizedResult.getDurationSeconds());
            outState.putString(STATE_FINAL_COMPLETED_AT, finalizedResult.getCompletedAt());
        }
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacksAndMessages(null);
        for (Animator animator : new ArrayList<>(activeAnimators)) {
            animator.cancel();
        }
        activeAnimators.clear();
        for (CardViewHolder holder : cardHolders) {
            holder.cardView.animate().cancel();
            holder.ivMatchedBadge.animate().cancel();
        }
        if (exitDialog != null && exitDialog.isShowing()) {
            exitDialog.dismiss();
        }
        super.onDestroy();
    }

    private static final class CardViewHolder {
        final MaterialCardView cardView;
        final ImageView ivCardBack;
        final ImageView ivCardFront;
        final ImageView ivMatchedBadge;
        Animator currentFlip;

        CardViewHolder(MaterialCardView cardView) {
            this.cardView = cardView;
            this.ivCardBack = cardView.findViewById(R.id.ivCardBack);
            this.ivCardFront = cardView.findViewById(R.id.ivCardFront);
            this.ivMatchedBadge = cardView.findViewById(R.id.ivMatchedBadge);
        }

        void cancelCurrentFlip() {
            if (currentFlip != null) {
                currentFlip.cancel();
                currentFlip = null;
            }
        }
    }
}
