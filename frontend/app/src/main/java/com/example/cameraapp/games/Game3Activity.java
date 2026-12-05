package com.example.cameraapp.games;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.patient.games.objectrecognition.ObjectRecognitionGameActivity;

/**
 * Description / instructions screen for Object Recognition (GAME_003).
 * Navigates to {@link ObjectRecognitionGameActivity} when the Play button is tapped.
 */
public class Game3Activity extends AppCompatActivity {

    private static final long CLICK_DEBOUNCE_MS = 500L;
    private long lastPlayClickMs = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_game3);

        Button playButton = findViewById(R.id.play3);
        playButton.setOnClickListener(v -> {
            long now = SystemClock.elapsedRealtime();
            if (now - lastPlayClickMs < CLICK_DEBOUNCE_MS) return;
            lastPlayClickMs = now;
            Intent intent = new Intent(Game3Activity.this, ObjectRecognitionGameActivity.class);
            startActivity(intent);
        });
    }
}
