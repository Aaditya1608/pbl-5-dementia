package com.example.cameraapp.dashboard.patient.games.memorymatch;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.patient.PatientDashboardActivity;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.games.GameRequest;
import com.example.cameraapp.network.games.GameResponse;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.Date;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Displays finalized Memory Match (GAME_001) session metrics and submits progress
 * to the backend in the background with safe retry support.
 */
public class MemoryMatchResultsActivity extends AppCompatActivity {

    private static final String STATE_HAS_SUBMITTED = "state_has_submitted";
    private static final String STATE_LAST_FAILED = "state_last_failed";

    private int score;
    private double accuracy;
    private int attempts;
    private int mistakes;
    private int durationSeconds;
    private String completedAt;

    private boolean hasSubmitted = false;
    private boolean isSubmitting = false;
    private boolean lastSubmissionFailed = false;
    private Call<GameResponse> activeCall;

    private MaterialCardView cardSaveStatus;
    private ProgressBar progressSaving;
    private TextView tvSaveStatus;
    private MaterialButton btnRetrySave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_memory_match_results);

        applyWindowInsets();
        readResultExtras();

        if (savedInstanceState != null) {
            hasSubmitted = savedInstanceState.getBoolean(STATE_HAS_SUBMITTED, false);
            lastSubmissionFailed = savedInstanceState.getBoolean(STATE_LAST_FAILED, false);
        }

        bindViews();

        if (hasSubmitted) {
            showSaveSuccess();
        } else if (lastSubmissionFailed) {
            showSaveFailed();
        } else {
            submitGameProgress();
        }
    }

    private void applyWindowInsets() {
        View root = findViewById(R.id.memoryResultsRoot);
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

    private void readResultExtras() {
        Intent intent = getIntent();
        score = intent.getIntExtra(MemoryMatchResult.EXTRA_SCORE, 0);
        accuracy = intent.getDoubleExtra(MemoryMatchResult.EXTRA_ACCURACY, 0.0);
        attempts = intent.getIntExtra(MemoryMatchResult.EXTRA_ATTEMPTS, 0);
        mistakes = intent.getIntExtra(MemoryMatchResult.EXTRA_MISTAKES, 0);
        durationSeconds = intent.getIntExtra(MemoryMatchResult.EXTRA_DURATION_SECONDS, 0);
        completedAt = intent.getStringExtra(MemoryMatchResult.EXTRA_COMPLETED_AT);
        if (completedAt == null || completedAt.isEmpty()) {
            completedAt = MemoryMatchResult.formatIso8601Utc(new Date());
        }
    }

    private void bindViews() {
        TextView tvEncouragingMessage = findViewById(R.id.tvEncouragingMessage);
        TextView tvScore = findViewById(R.id.tvResultScore);
        TextView tvAccuracy = findViewById(R.id.tvResultAccuracy);
        TextView tvAttempts = findViewById(R.id.tvResultAttempts);
        TextView tvMistakes = findViewById(R.id.tvResultMistakes);
        TextView tvDuration = findViewById(R.id.tvResultDuration);

        cardSaveStatus = findViewById(R.id.cardSaveStatus);
        progressSaving = findViewById(R.id.progressSaving);
        tvSaveStatus = findViewById(R.id.tvSaveStatus);
        btnRetrySave = findViewById(R.id.btnRetrySave);
        MaterialButton btnBackToGames = findViewById(R.id.btnBackToGames);

        if (mistakes == 0) {
            tvEncouragingMessage.setText(R.string.memory_results_message_perfect);
        } else if (mistakes <= 3) {
            tvEncouragingMessage.setText(R.string.memory_results_message_great);
        } else {
            tvEncouragingMessage.setText(R.string.memory_results_message_encouraging);
        }

        tvScore.setText(String.valueOf(score));
        tvAccuracy.setText(String.format(Locale.getDefault(), "%.0f%%", accuracy));
        tvAttempts.setText(String.valueOf(attempts));
        tvMistakes.setText(String.valueOf(mistakes));
        tvDuration.setText(formatDetailedDuration(durationSeconds));

        btnRetrySave.setOnClickListener(v -> submitGameProgress());
        btnBackToGames.setOnClickListener(v -> navigateBackToGames());
    }

    private void submitGameProgress() {
        if (hasSubmitted || isSubmitting) {
            return;
        }

        isSubmitting = true;
        lastSubmissionFailed = false;
        showSavingInProgress();

        GameRequest request = new GameRequest(
                MemoryMatchEngine.GAME_ID,
                score,
                accuracy,
                attempts,
                mistakes,
                durationSeconds,
                completedAt
        );

        ApiService apiService = RetrofitClient.getApiService(getApplicationContext());
        activeCall = apiService.postGameProgress(request);
        activeCall.enqueue(new Callback<GameResponse>() {
            @Override
            public void onResponse(
                    @NonNull Call<GameResponse> call,
                    @NonNull Response<GameResponse> response
            ) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                isSubmitting = false;
                if (response.isSuccessful()) {
                    hasSubmitted = true;
                    lastSubmissionFailed = false;
                    showSaveSuccess();
                } else {
                    lastSubmissionFailed = true;
                    showSaveFailed();
                }
            }

            @Override
            public void onFailure(@NonNull Call<GameResponse> call, @NonNull Throwable t) {
                if (call.isCanceled() || isFinishing() || isDestroyed()) {
                    return;
                }
                isSubmitting = false;
                lastSubmissionFailed = true;
                showSaveFailed();
            }
        });
    }

    private void showSavingInProgress() {
        cardSaveStatus.setCardBackgroundColor(
                ContextCompat.getColor(this, R.color.memory_status_saving_bg)
        );
        progressSaving.setVisibility(View.VISIBLE);
        tvSaveStatus.setText(R.string.memory_save_in_progress);
        tvSaveStatus.setTextColor(ContextCompat.getColor(this, R.color.memory_text_primary));
        btnRetrySave.setVisibility(View.GONE);
    }

    private void showSaveSuccess() {
        cardSaveStatus.setCardBackgroundColor(
                ContextCompat.getColor(this, R.color.memory_status_saved_bg)
        );
        progressSaving.setVisibility(View.GONE);
        tvSaveStatus.setText(R.string.memory_save_success);
        tvSaveStatus.setTextColor(ContextCompat.getColor(this, R.color.memory_status_saved_text));
        btnRetrySave.setVisibility(View.GONE);
    }

    private void showSaveFailed() {
        cardSaveStatus.setCardBackgroundColor(
                ContextCompat.getColor(this, R.color.memory_status_error_bg)
        );
        progressSaving.setVisibility(View.GONE);
        tvSaveStatus.setText(R.string.memory_save_failed);
        tvSaveStatus.setTextColor(ContextCompat.getColor(this, R.color.memory_status_error_text));
        btnRetrySave.setVisibility(View.VISIBLE);
    }

    private void navigateBackToGames() {
        Intent intent = new Intent(this, PatientDashboardActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(PatientDashboardActivity.EXTRA_SELECTED_TAB, R.id.nav_games);
        startActivity(intent);
        finish();
    }

    private String formatDetailedDuration(int seconds) {
        int minutes = seconds / 60;
        int remainingSeconds = seconds % 60;
        if (minutes == 0) {
            return remainingSeconds + " sec";
        }
        return minutes + " min " + remainingSeconds + " sec";
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_HAS_SUBMITTED, hasSubmitted);
        outState.putBoolean(STATE_LAST_FAILED, lastSubmissionFailed);
    }

    @Override
    protected void onDestroy() {
        if (activeCall != null && !activeCall.isCanceled()) {
            activeCall.cancel();
        }
        super.onDestroy();
    }
}
