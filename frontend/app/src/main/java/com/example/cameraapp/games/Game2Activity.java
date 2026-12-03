package com.example.cameraapp.games;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.cameraapp.R;
import com.example.cameraapp.dashboard.patient.games.sequencememory.SequenceMemoryGameActivity;

public class Game2Activity extends AppCompatActivity {

    private static final long CLICK_DEBOUNCE_MS = 500L;
    private long lastPlayClickMs = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_game2);

        View root = findViewById(R.id.main);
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

        Button playButton = findViewById(R.id.play2);
        playButton.setOnClickListener(v -> {
            long now = SystemClock.elapsedRealtime();
            if (now - lastPlayClickMs < CLICK_DEBOUNCE_MS) {
                return;
            }
            lastPlayClickMs = now;
            Intent intent = new Intent(Game2Activity.this, SequenceMemoryGameActivity.class);
            startActivity(intent);
        });
    }
}