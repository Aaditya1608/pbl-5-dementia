package com.example.cameraapp.dashboard.patient.games.memorymatch;

import org.junit.Test;

import java.util.Date;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class MemoryMatchEngineTest {

    @Test
    public void deckAlwaysHas12CardsWithExactlySixPairs() {
        MemoryMatchEngine engine = new MemoryMatchEngine(new Random(42));
        List<MemoryCard> cards = engine.getCards();
        assertEquals(12, cards.size());

        Map<MemoryCard.ObjectType, Integer> counts = new EnumMap<>(MemoryCard.ObjectType.class);
        for (MemoryCard card : cards) {
            assertEquals(MemoryCard.State.FACE_DOWN, card.getState());
            counts.put(card.getObjectType(), counts.getOrDefault(card.getObjectType(), 0) + 1);
        }

        assertEquals(6, counts.size());
        for (MemoryCard.ObjectType expectedType : MemoryCard.ObjectType.values()) {
            assertEquals(Integer.valueOf(2), counts.get(expectedType));
        }
    }

    @Test
    public void differentSeedsShuffleCardPositions() {
        MemoryMatchEngine engine1 = new MemoryMatchEngine(new Random(1));
        MemoryMatchEngine engine2 = new MemoryMatchEngine(new Random(999));

        boolean differs = false;
        for (int i = 0; i < MemoryMatchEngine.TOTAL_CARDS; i++) {
            if (engine1.getCard(i).getObjectType() != engine2.getCard(i).getObjectType()) {
                differs = true;
                break;
            }
        }
        assertTrue(differs);
    }

    @Test
    public void perfectGameScores100With100PercentAccuracy() {
        MemoryMatchEngine engine = new MemoryMatchEngine(new Random(7));

        for (MemoryCard.ObjectType type : MemoryCard.ObjectType.values()) {
            int[] pair = findIndicesOf(engine, type);
            int attemptsBefore = engine.getAttempts();

            MemoryMatchEngine.TapResult first = engine.tapCard(pair[0]);
            assertEquals(MemoryMatchEngine.TapOutcome.FIRST_CARD_REVEALED, first.getOutcome());
            assertEquals(attemptsBefore, engine.getAttempts()); // attempt counted only after second distinct card

            MemoryMatchEngine.TapResult second = engine.tapCard(pair[1]);
            assertEquals(MemoryMatchEngine.TapOutcome.MATCH_FOUND, second.getOutcome());
            assertEquals(attemptsBefore + 1, engine.getAttempts());
            assertEquals(MemoryCard.State.MATCHED, engine.getCard(pair[0]).getState());
            assertEquals(MemoryCard.State.MATCHED, engine.getCard(pair[1]).getState());
        }

        assertTrue(engine.isGameCompleted());
        assertEquals(6, engine.getMatchedPairs());
        assertEquals(6, engine.getAttempts());
        assertEquals(0, engine.getMistakes());
        assertEquals(100, engine.getScore());
        assertEquals(100.0, engine.getAccuracy(), 0.001);
    }

    @Test
    public void mismatchIncrementsMistakesLocksTapsUntilResolvedAndReducesScore() {
        MemoryMatchEngine engine = new MemoryMatchEngine(new Random(11));
        int[] tea = findIndicesOf(engine, MemoryCard.ObjectType.TEA);
        int[] cat = findIndicesOf(engine, MemoryCard.ObjectType.CAT);

        assertEquals(MemoryMatchEngine.TapOutcome.FIRST_CARD_REVEALED, engine.tapCard(tea[0]).getOutcome());

        // Tapping same card twice is ignored
        assertEquals(MemoryMatchEngine.TapOutcome.IGNORED, engine.tapCard(tea[0]).getOutcome());
        assertEquals(0, engine.getAttempts());

        // Tapping non-matching card triggers mismatch
        MemoryMatchEngine.TapResult mismatch = engine.tapCard(cat[0]);
        assertEquals(MemoryMatchEngine.TapOutcome.MISMATCH_FOUND, mismatch.getOutcome());
        assertTrue(engine.isEvaluatingMismatch());
        assertEquals(1, engine.getAttempts());
        assertEquals(1, engine.getMistakes());
        assertEquals(90, engine.getScore());

        // Additional taps while evaluating mismatch are ignored
        assertEquals(MemoryMatchEngine.TapOutcome.IGNORED, engine.tapCard(tea[1]).getOutcome());

        // Resolving mismatch flips cards back face-down
        int[] flippedBack = engine.resolveMismatch();
        assertNotNull(flippedBack);
        assertEquals(tea[0], flippedBack[0]);
        assertEquals(cat[0], flippedBack[1]);
        assertFalse(engine.isEvaluatingMismatch());
        assertEquals(MemoryCard.State.FACE_DOWN, engine.getCard(tea[0]).getState());
        assertEquals(MemoryCard.State.FACE_DOWN, engine.getCard(cat[0]).getState());
        assertNull(engine.resolveMismatch());
    }

    @Test
    public void matchedCardsCannotBeSelectedAgainAndScoreFloorsAtZero() {
        MemoryMatchEngine engine = new MemoryMatchEngine(new Random(3));
        int[] tea = findIndicesOf(engine, MemoryCard.ObjectType.TEA);
        int[] spoon = findIndicesOf(engine, MemoryCard.ObjectType.SPOON);

        // Make 12 mistakes so score floors at 0
        for (int i = 0; i < 12; i++) {
            engine.tapCard(tea[0]);
            engine.tapCard(spoon[0]);
            engine.resolveMismatch();
        }
        assertEquals(12, engine.getMistakes());
        assertEquals(0, engine.getScore());

        // Now match tea pair
        engine.tapCard(tea[0]);
        engine.tapCard(tea[1]);
        assertEquals(1, engine.getMatchedPairs());

        // Tapping matched card again is ignored
        assertEquals(MemoryMatchEngine.TapOutcome.IGNORED, engine.tapCard(tea[0]).getOutcome());
        assertEquals(MemoryMatchEngine.TapOutcome.IGNORED, engine.tapCard(tea[1]).getOutcome());

        // Accuracy check: 13 attempts, 12 mistakes -> 1 correct -> 1/13 * 100
        assertEquals(13, engine.getAttempts());
        assertEquals((1.0 / 13.0) * 100.0, engine.getAccuracy(), 0.001);
    }

    @Test
    public void resultDurationAndIsoTimestampAreCalculatedCorrectly() {
        MemoryMatchEngine engine = new MemoryMatchEngine(new Random(5));
        int[] tea = findIndicesOf(engine, MemoryCard.ObjectType.TEA);
        int[] cat = findIndicesOf(engine, MemoryCard.ObjectType.CAT);

        engine.tapCard(tea[0]);
        engine.tapCard(cat[0]);
        engine.resolveMismatch();

        for (MemoryCard.ObjectType type : MemoryCard.ObjectType.values()) {
            int[] pair = findIndicesOf(engine, type);
            engine.tapCard(pair[0]);
            engine.tapCard(pair[1]);
        }

        MemoryMatchResult result = MemoryMatchResult.fromEngine(
                engine,
                10_000L,
                55_400L,
                new Date(1764650000123L)
        );

        assertEquals("GAME_001", result.getGameId());
        assertEquals(90, result.getScore());
        assertEquals(7, result.getAttempts());
        assertEquals(1, result.getMistakes());
        assertEquals((6.0 / 7.0) * 100.0, result.getAccuracy(), 0.001);
        assertEquals(45, result.getDurationSeconds());
        assertTrue(result.getCompletedAt().endsWith("Z"));
        assertTrue(result.getCompletedAt().contains("T"));
        assertNotEquals("", result.getCompletedAt());
    }

    private static int[] findIndicesOf(MemoryMatchEngine engine, MemoryCard.ObjectType type) {
        int[] result = new int[2];
        int found = 0;
        for (int i = 0; i < MemoryMatchEngine.TOTAL_CARDS; i++) {
            if (engine.getCard(i).getObjectType() == type) {
                result[found++] = i;
            }
        }
        assertEquals(2, found);
        return result;
    }
}
