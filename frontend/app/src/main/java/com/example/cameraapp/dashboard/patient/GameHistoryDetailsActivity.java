package com.example.cameraapp.dashboard.patient;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cameraapp.R;
import com.example.cameraapp.network.ApiService;
import com.example.cameraapp.network.RetrofitClient;
import com.example.cameraapp.network.gameprogress.GameProgressResponse;
import com.example.cameraapp.network.gameprogress.GameNameUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GameHistoryDetailsActivity extends AppCompatActivity {

    private TextView tvGameName;
    private TextView tvCompletedAt;
    private TextView tvScore;
    private TextView tvAccuracy;
    private TextView tvAttempts;
    private TextView tvMistakes;
    private TextView tvDuration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_game_history_details);

        tvGameName = findViewById(R.id.tvDetailGameName);
        tvCompletedAt = findViewById(R.id.tvDetailCompletedAt);
        tvScore = findViewById(R.id.tvDetailScore);
        tvAccuracy = findViewById(R.id.tvDetailAccuracy);
        tvAttempts = findViewById(R.id.tvDetailAttempts);
        tvMistakes = findViewById(R.id.tvDetailMistakes);
        tvDuration = findViewById(R.id.tvDetailDuration);

        String sessionId = getIntent().getStringExtra("session_id");

        if (sessionId == null) {

            Toast.makeText(
                    this,
                    "Session ID missing",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        fetchGameDetails(sessionId);
    }

    private void fetchGameDetails(String sessionId) {

        ApiService apiService =
                RetrofitClient.getApiService(this);

        apiService.getGameProgressDetails(sessionId)
                .enqueue(new Callback<GameProgressResponse>() {

                    @Override
                    public void onResponse(
                            Call<GameProgressResponse> call,
                            Response<GameProgressResponse> response
                    ) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            displayDetails(response.body());

                        } else {

                            Toast.makeText(
                                    GameHistoryDetailsActivity.this,
                                    "Failed to load game details: "
                                            + response.code(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<GameProgressResponse> call,
                            Throwable t
                    ) {

                        Toast.makeText(
                                GameHistoryDetailsActivity.this,
                                "Network error: " + t.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private void displayDetails(
            GameProgressResponse progress
    ) {

        tvGameName.setText(
                GameNameUtils.getGameName(progress.getGameId())
        );

        tvCompletedAt.setText(
                formatDate(progress.getCompletedAt())
        );

        tvScore.setText(
                String.valueOf(progress.getScore())
        );

        tvAccuracy.setText(
                String.format(
                        Locale.getDefault(),
                        "%.0f%%",
                        progress.getAccuracy()
                )
        );

        tvAttempts.setText(
                String.valueOf(progress.getAttempts())
        );

        tvMistakes.setText(
                String.valueOf(progress.getMistakes())
        );

        tvDuration.setText(
                formatDetailedDuration(
                        progress.getDurationSeconds()
                )
        );
    }

    private String formatDetailedDuration(int seconds) {

        int minutes = seconds / 60;
        int remainingSeconds = seconds % 60;

        if (minutes == 0) {
            return remainingSeconds + " sec";
        }

        return minutes + " min "
                + remainingSeconds + " sec";
    }

    private String formatDate(String dateString) {

        if (dateString == null || dateString.isEmpty()) {
            return "Date unavailable";
        }

        try {

            SimpleDateFormat inputFormat =
                    new SimpleDateFormat(
                            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
                            Locale.getDefault()
                    );

            Date date = inputFormat.parse(dateString);

            SimpleDateFormat outputFormat =
                    new SimpleDateFormat(
                            "MMMM dd, yyyy · hh:mm a",
                            Locale.getDefault()
                    );

            return "Completed on " + outputFormat.format(date);

        } catch (Exception e) {

            return dateString;
        }
    }
}