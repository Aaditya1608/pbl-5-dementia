package com.example.cameraapp.dashboard.patient.games.objectrecognition;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Immutable finalized metrics for a completed Object Recognition (GAME_003) session.
 */
public class ObjectRecognitionResult {

    public static final String EXTRA_SCORE           = "objrec_extra_score";
    public static final String EXTRA_ACCURACY        = "objrec_extra_accuracy";
    public static final String EXTRA_ATTEMPTS        = "objrec_extra_attempts";
    public static final String EXTRA_MISTAKES        = "objrec_extra_mistakes";
    public static final String EXTRA_DURATION_SECONDS = "objrec_extra_duration_seconds";
    public static final String EXTRA_COMPLETED_AT    = "objrec_extra_completed_at";

    private final String gameId;
    private final int    score;
    private final double accuracy;
    private final int    attempts;
    private final int    mistakes;
    private final int    durationSeconds;
    private final String completedAt;

    public ObjectRecognitionResult(
            String gameId,
            int    score,
            double accuracy,
            int    attempts,
            int    mistakes,
            int    durationSeconds,
            String completedAt
    ) {
        this.gameId          = gameId;
        this.score           = score;
        this.accuracy        = accuracy;
        this.attempts        = attempts;
        this.mistakes        = mistakes;
        this.durationSeconds = durationSeconds;
        this.completedAt     = completedAt;
    }

    /**
     * Builds a finalized result from an engine snapshot and timing information.
     */
    public static ObjectRecognitionResult fromEngine(
            ObjectRecognitionEngine engine,
            long startElapsedMs,
            long endElapsedMs,
            Date completedDate
    ) {
        long elapsedMs       = Math.max(0L, endElapsedMs - startElapsedMs);
        int  durationSeconds = (int) (elapsedMs / 1000L);
        return new ObjectRecognitionResult(
                ObjectRecognitionEngine.GAME_ID,
                engine.getScore(),
                engine.getAccuracy(),
                engine.getAttempts(),
                engine.getMistakes(),
                durationSeconds,
                formatIso8601Utc(completedDate)
        );
    }

    public static String formatIso8601Utc(Date date) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        return fmt.format(date);
    }

    public String getGameId()          { return gameId; }
    public int    getScore()           { return score; }
    public double getAccuracy()        { return accuracy; }
    public int    getAttempts()        { return attempts; }
    public int    getMistakes()        { return mistakes; }
    public int    getDurationSeconds() { return durationSeconds; }
    public String getCompletedAt()     { return completedAt; }
}
