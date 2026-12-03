package com.example.cameraapp.dashboard.patient.games.sequencememory;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class SequenceMemoryEngineTest {

    @Test
    public void roundProgressionScheduleMatchesSpecification() {
        assertEquals(2, SequenceMemoryEngine.getSequenceLengthForRound(1));
        assertEquals(2, SequenceMemoryEngine.getSequenceLengthForRound(2));
        assertEquals(3, SequenceMemoryEngine.getSequenceLengthForRound(3));
        assertEquals(3, SequenceMemoryEngine.getSequenceLengthForRound(5));
        assertEquals(4, SequenceMemoryEngine.getSequenceLengthForRound(6));
        assertEquals(4, SequenceMemoryEngine.getSequenceLengthForRound(8));
        assertEquals(5, SequenceMemoryEngine.getSequenceLengthForRound(9));
        assertEquals(5, SequenceMemoryEngine.getSequenceLengthForRound(12));
    }

    @Test
    public void generatedSequencesNeverImmediatelyRepeatColors() {
        Random random = new Random(123);
        for (int trial = 0; trial < 200; trial++) {
            for (int len = 2; len <= 5; len++) {
                List<SequenceMemoryEngine.ColorButton> seq =
                        SequenceMemoryEngine.generateSequence(len, random);
                assertEquals(len, seq.size());
                for (int i = 1; i < seq.size(); i++) {
                    assertNotEquals(
                            "Consecutive colors must not match at index " + i,
                            seq.get(i - 1),
                            seq.get(i)
                    );
                }
            }
        }
    }

    @Test
    public void perfect12RoundGameCompletesWithScore100AndAccuracy100() {
        SequenceMemoryEngine engine = new SequenceMemoryEngine(new Random(7));

        for (int round = 1; round <= SequenceMemoryEngine.TOTAL_ROUNDS; round++) {
            assertEquals(round, engine.getCurrentRound());
            assertEquals(
                    SequenceMemoryEngine.getSequenceLengthForRound(round),
                    engine.getCurrentSequenceLength()
            );

            engine.beginPlayback();
            assertEquals(SequenceMemoryEngine.GameState.PLAYING_SEQUENCE, engine.getGameState());
            // Taps during playback are ignored
            assertEquals(
                    SequenceMemoryEngine.TapOutcome.IGNORED,
                    engine.submitTap(SequenceMemoryEngine.ColorButton.RED)
            );

            engine.finishPlayback();
            assertEquals(SequenceMemoryEngine.GameState.WAITING_FOR_INPUT, engine.getGameState());

            List<SequenceMemoryEngine.ColorButton> seq = engine.getCurrentSequence();
            for (int i = 0; i < seq.size(); i++) {
                SequenceMemoryEngine.TapOutcome outcome = engine.submitTap(seq.get(i));
                if (i < seq.size() - 1) {
                    assertEquals(SequenceMemoryEngine.TapOutcome.CORRECT_STEP, outcome);
                } else if (round < SequenceMemoryEngine.TOTAL_ROUNDS) {
                    assertEquals(SequenceMemoryEngine.TapOutcome.ROUND_COMPLETED, outcome);
                } else {
                    assertEquals(SequenceMemoryEngine.TapOutcome.GAME_COMPLETED, outcome);
                }
            }
        }

        assertEquals(SequenceMemoryEngine.GameState.GAME_COMPLETED, engine.getGameState());
        assertEquals(12, engine.getRoundsCompleted());
        assertEquals(12, engine.getTotalAttempts());
        assertEquals(0, engine.getMistakes());
        assertEquals(100, engine.getScore());
        assertEquals(100.0, engine.getAccuracy(), 0.001);
    }

    @Test
    public void incorrectAttemptPreservesSameSequenceAndThirdMistakeEndsGame() {
        SequenceMemoryEngine engine = new SequenceMemoryEngine(new Random(99));

        // Complete Round 1 cleanly
        engine.beginPlayback();
        engine.finishPlayback();
        for (SequenceMemoryEngine.ColorButton color : engine.getCurrentSequence()) {
            engine.submitTap(color);
        }
        assertEquals(2, engine.getCurrentRound());
        assertEquals(1, engine.getRoundsCompleted());

        List<SequenceMemoryEngine.ColorButton> round2Seq = new ArrayList<>(engine.getCurrentSequence());
        SequenceMemoryEngine.ColorButton wrongColor = pickDifferentColor(round2Seq.get(0));

        // Attempt 1 wrong
        engine.beginPlayback();
        engine.finishPlayback();
        assertEquals(
                SequenceMemoryEngine.TapOutcome.INCORRECT_RETRY,
                engine.submitTap(wrongColor)
        );
        assertEquals(SequenceMemoryEngine.GameState.SHOWING_RETRY_MESSAGE, engine.getGameState());
        assertEquals(round2Seq, engine.getCurrentSequence());
        assertEquals(2, engine.getTotalAttempts());
        assertEquals(1, engine.getMistakes());

        // Taps during retry message are ignored
        assertEquals(
                SequenceMemoryEngine.TapOutcome.IGNORED,
                engine.submitTap(round2Seq.get(0))
        );

        // Attempt 2 wrong
        engine.prepareNextRoundPlayback();
        engine.finishPlayback();
        assertEquals(
                SequenceMemoryEngine.TapOutcome.INCORRECT_RETRY,
                engine.submitTap(wrongColor)
        );
        assertEquals(round2Seq, engine.getCurrentSequence());
        assertEquals(3, engine.getTotalAttempts());
        assertEquals(2, engine.getMistakes());

        // Attempt 3 wrong -> early termination
        engine.prepareNextRoundPlayback();
        engine.finishPlayback();
        assertEquals(
                SequenceMemoryEngine.TapOutcome.ROUND_FAILED_GAME_OVER,
                engine.submitTap(wrongColor)
        );
        assertEquals(SequenceMemoryEngine.GameState.GAME_FAILED, engine.getGameState());
        assertTrue(engine.isTerminalState());
        assertEquals(1, engine.getRoundsCompleted());
        assertEquals(4, engine.getTotalAttempts());
        assertEquals(3, engine.getMistakes());
        assertEquals(85, engine.getScore()); // 100 - 3*5
        assertEquals(25.0, engine.getAccuracy(), 0.001); // (4 - 3) / 4 * 100
    }

    @Test
    public void scoreFloorsAtZeroWith20OrMoreMistakesAndAccuracyHandlesZeroAttempts() {
        SequenceMemoryEngine fresh = new SequenceMemoryEngine(new Random(1));
        assertEquals(0.0, fresh.getAccuracy(), 0.001);
        assertEquals(100, fresh.getScore());

        SequenceMemoryEngine manyMistakes = new SequenceMemoryEngine(
                10, 9, 0, 0, 30, 21,
                SequenceMemoryEngine.generateSequence(5, new Random(2)),
                SequenceMemoryEngine.GameState.WAITING_FOR_INPUT
        );
        assertEquals(0, manyMistakes.getScore());
        assertEquals(30.0, manyMistakes.getAccuracy(), 0.001);
    }

    @Test
    public void resultCapturesDurationIsoTimestampAndCompletionStatus() {
        SequenceMemoryEngine engine = new SequenceMemoryEngine(new Random(4));
        engine.beginPlayback();
        engine.finishPlayback();
        for (SequenceMemoryEngine.ColorButton color : engine.getCurrentSequence()) {
            engine.submitTap(color);
        }
        // Fail round 2 three times
        for (int i = 0; i < 3; i++) {
            engine.beginPlayback();
            engine.finishPlayback();
            SequenceMemoryEngine.ColorButton wrong =
                    pickDifferentColor(engine.getCurrentSequence().get(0));
            engine.submitTap(wrong);
        }

        SequenceMemoryResult result = SequenceMemoryResult.fromEngine(
                engine,
                20_000L,
                84_900L,
                new Date(1764770000456L)
        );

        assertEquals("GAME_002", result.getGameId());
        assertEquals(85, result.getScore());
        assertEquals(4, result.getAttempts());
        assertEquals(3, result.getMistakes());
        assertEquals(1, result.getRoundsCompleted());
        assertFalse(result.isCompletedAllRounds());
        assertEquals(64, result.getDurationSeconds());
        assertTrue(result.getCompletedAt().endsWith("Z"));
        assertTrue(result.getCompletedAt().contains("T"));
    }

    private static SequenceMemoryEngine.ColorButton pickDifferentColor(
            SequenceMemoryEngine.ColorButton avoid
    ) {
        for (SequenceMemoryEngine.ColorButton color : SequenceMemoryEngine.ColorButton.values()) {
            if (color != avoid) {
                return color;
            }
        }
        throw new IllegalStateException();
    }
}
