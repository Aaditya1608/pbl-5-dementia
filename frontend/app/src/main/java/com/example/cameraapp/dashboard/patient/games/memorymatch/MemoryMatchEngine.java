package com.example.cameraapp.dashboard.patient.games.memorymatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Pure gameplay and scoring engine for Memory Match (GAME_001).
 * Manages the 12-card (6-pair) deck, selection guards, attempts, mistakes, score, and accuracy.
 */
public class MemoryMatchEngine {

    public static final String GAME_ID = "GAME_001";
    public static final int TOTAL_PAIRS = 6;
    public static final int TOTAL_CARDS = TOTAL_PAIRS * 2;
    public static final int INITIAL_SCORE = 100;
    public static final int MISTAKE_PENALTY = 10;

    public enum TapOutcome {
        IGNORED,
        FIRST_CARD_REVEALED,
        MATCH_FOUND,
        MISMATCH_FOUND
    }

    public static final class TapResult {
        private final TapOutcome outcome;
        private final int firstIndex;
        private final int secondIndex;
        private final boolean gameCompleted;

        public TapResult(TapOutcome outcome, int firstIndex, int secondIndex, boolean gameCompleted) {
            this.outcome = outcome;
            this.firstIndex = firstIndex;
            this.secondIndex = secondIndex;
            this.gameCompleted = gameCompleted;
        }

        public TapOutcome getOutcome() {
            return outcome;
        }

        public int getFirstIndex() {
            return firstIndex;
        }

        public int getSecondIndex() {
            return secondIndex;
        }

        public boolean isGameCompleted() {
            return gameCompleted;
        }
    }

    private final List<MemoryCard> cards;
    private int attempts;
    private int mistakes;
    private int matchedPairs;
    private int firstSelectedIndex;
    private int secondSelectedIndex;
    private boolean evaluatingMismatch;
    private boolean gameCompleted;

    public MemoryMatchEngine() {
        this(new Random());
    }

    public MemoryMatchEngine(Random random) {
        this.cards = createShuffledDeck(random);
        this.attempts = 0;
        this.mistakes = 0;
        this.matchedPairs = 0;
        this.firstSelectedIndex = -1;
        this.secondSelectedIndex = -1;
        this.evaluatingMismatch = false;
        this.gameCompleted = false;
    }

    /**
     * Restores an existing session state (e.g. after Activity configuration change).
     */
    public MemoryMatchEngine(
            List<MemoryCard> restoredCards,
            int attempts,
            int mistakes,
            int matchedPairs,
            int firstSelectedIndex,
            int secondSelectedIndex,
            boolean evaluatingMismatch,
            boolean gameCompleted
    ) {
        if (restoredCards == null || restoredCards.size() != TOTAL_CARDS) {
            throw new IllegalArgumentException("Deck must contain exactly " + TOTAL_CARDS + " cards");
        }
        this.cards = new ArrayList<>(restoredCards);
        this.attempts = attempts;
        this.mistakes = mistakes;
        this.matchedPairs = matchedPairs;
        this.firstSelectedIndex = firstSelectedIndex;
        this.secondSelectedIndex = secondSelectedIndex;
        this.evaluatingMismatch = evaluatingMismatch;
        this.gameCompleted = gameCompleted;
    }

    private static List<MemoryCard> createShuffledDeck(Random random) {
        List<MemoryCard> deck = new ArrayList<>(TOTAL_CARDS);
        for (MemoryCard.ObjectType type : MemoryCard.ObjectType.values()) {
            deck.add(new MemoryCard(type));
            deck.add(new MemoryCard(type));
        }
        Collections.shuffle(deck, random);
        return deck;
    }

    /**
     * Handles a player tap on the card at {@code index}.
     */
    public TapResult tapCard(int index) {
        if (index < 0 || index >= TOTAL_CARDS) {
            return new TapResult(TapOutcome.IGNORED, -1, -1, gameCompleted);
        }
        if (gameCompleted || evaluatingMismatch) {
            return new TapResult(TapOutcome.IGNORED, firstSelectedIndex, secondSelectedIndex, gameCompleted);
        }

        MemoryCard tapped = cards.get(index);
        if (!tapped.isFaceDown()) {
            // Prevents tapping an already matched card or tapping the same first card twice.
            return new TapResult(TapOutcome.IGNORED, firstSelectedIndex, secondSelectedIndex, gameCompleted);
        }

        tapped.setState(MemoryCard.State.FACE_UP);

        if (firstSelectedIndex == -1) {
            firstSelectedIndex = index;
            return new TapResult(TapOutcome.FIRST_CARD_REVEALED, firstSelectedIndex, -1, false);
        }

        // Second distinct card selected: count attempt and compare.
        secondSelectedIndex = index;
        attempts++;

        MemoryCard firstCard = cards.get(firstSelectedIndex);
        if (firstCard.getObjectType() == tapped.getObjectType()) {
            firstCard.setState(MemoryCard.State.MATCHED);
            tapped.setState(MemoryCard.State.MATCHED);
            matchedPairs++;
            int matchedFirst = firstSelectedIndex;
            int matchedSecond = secondSelectedIndex;
            firstSelectedIndex = -1;
            secondSelectedIndex = -1;
            if (matchedPairs >= TOTAL_PAIRS) {
                gameCompleted = true;
            }
            return new TapResult(TapOutcome.MATCH_FOUND, matchedFirst, matchedSecond, gameCompleted);
        } else {
            mistakes++;
            evaluatingMismatch = true;
            return new TapResult(TapOutcome.MISMATCH_FOUND, firstSelectedIndex, secondSelectedIndex, false);
        }
    }

    /**
     * Flips the currently mismatched pair face-down and re-enables card selection.
     *
     * @return the two card indices that were flipped back, or {@code null} if no mismatch was pending.
     */
    public int[] resolveMismatch() {
        if (!evaluatingMismatch) {
            return null;
        }
        int first = firstSelectedIndex;
        int second = secondSelectedIndex;
        if (first >= 0 && first < TOTAL_CARDS && cards.get(first).isFaceUp()) {
            cards.get(first).setState(MemoryCard.State.FACE_DOWN);
        }
        if (second >= 0 && second < TOTAL_CARDS && cards.get(second).isFaceUp()) {
            cards.get(second).setState(MemoryCard.State.FACE_DOWN);
        }
        firstSelectedIndex = -1;
        secondSelectedIndex = -1;
        evaluatingMismatch = false;
        return new int[]{first, second};
    }

    public List<MemoryCard> getCards() {
        return Collections.unmodifiableList(cards);
    }

    public MemoryCard getCard(int index) {
        return cards.get(index);
    }

    public int getAttempts() {
        return attempts;
    }

    public int getMistakes() {
        return mistakes;
    }

    public int getMatchedPairs() {
        return matchedPairs;
    }

    public int getFirstSelectedIndex() {
        return firstSelectedIndex;
    }

    public int getSecondSelectedIndex() {
        return secondSelectedIndex;
    }

    public boolean isEvaluatingMismatch() {
        return evaluatingMismatch;
    }

    public boolean isGameCompleted() {
        return gameCompleted;
    }

    public int getScore() {
        return Math.max(0, INITIAL_SCORE - (mistakes * MISTAKE_PENALTY));
    }

    public double getAccuracy() {
        if (attempts <= 0) {
            return 0.0;
        }
        int correctAttempts = attempts - mistakes;
        return ((double) correctAttempts / attempts) * 100.0;
    }
}
