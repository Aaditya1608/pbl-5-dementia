package com.example.cameraapp.dashboard.patient.games.sequencememory;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Immutable finalized metrics for a completed or terminated Sequence Memory (GAME_002) session.
 */
public class SequenceMemoryResult {

    public static final String EXTRA_SCORE = "extra_score";
    public static final String EXTRA_ACCURACY = "extra_accuracy";
    public static final String EXTRA_ATTEMPTS = "extra_attempts";
    public static final String EXTRA_MISTAKES = "extra_mistakes";
    public static final String EXTRA_DURATION_SECONDS = "extra_duration_seconds";
    public static final String EXTRA_COMPLETED_AT = "extra_completed_at";
    public static final String EXTRA_ROUNDS_COMPLETED = "extra_rounds_completed";
    public static final String EXTRA_COMPLETED_ALL_ROUNDS = "extra_completed_all_rounds";

    private final String gameId;
    private final int score;
    private final double accuracy;
    private final int attempts;
    private final int mistakes;
    private final int durationSeconds;
    private final String completedAt;
    private final int roundsCompleted;
    private final boolean completedAllRounds;

    public SequenceMemoryResult(
            String gameId,
            int score,
            double accuracy,
            int attempts,
            int mistakes,
            int durationSeconds,
            String completedAt,
            int roundsCompleted,
            boolean completedAllRounds
    ) {
        this.gameId = gameId;
        this.score = score;
        this.accuracy = accuracy;
        this.attempts = attempts;
        this.mistakes = mistakes;
        this.durationSeconds = durationSeconds;
        this.completedAt = completedAt;
        this.roundsCompleted = roundsCompleted;
        this.completedAllRounds = completedAllRounds;
    }

    public static SequenceMemoryResult fromEngine(
            SequenceMemoryEngine engine,
            long startElapsedMs,
            long endElapsedMs,
            Date completedDate
    ) {
        long elapsedMs = Math.max(0L, endElapsedMs - startElapsedMs);
        int durationSeconds = (int) (elapsedMs / 1000L);
        boolean completedAll = engine.getGameState() == SequenceMemoryEngine.GameState.GAME_COMPLETED;
        return new SequenceMemoryResult(
                SequenceMemoryEngine.GAME_ID,
                engine.getScore(),
                engine.getAccuracy(),
                engine.getTotalAttempts(),
                engine.getMistakes(),
                durationSeconds,
                formatIso8601Utc(completedDate),
                engine.getRoundsCompleted(),
                completedAll
        );
    }

    public static String formatIso8601Utc(Date date) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(date);
    }

    public String getGameId() {
        return gameId;
    }

    public int getScore() {
        return score;
    }

    public double getAccuracy() {
        return accuracy;
    }

    public int getAttempts() {
        return attempts;
    }

    public int getMistakes() {
        return mistakes;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public String getCompletedAt() {
        return completedAt;
    }

    public int getRoundsCompleted() {
        return roundsCompleted;
    }

    public boolean isCompletedAllRounds() {
        return completedAllRounds;
    }
}
