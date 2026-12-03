package com.example.cameraapp.dashboard.patient.games.sequencememory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Pure gameplay and scoring engine for Sequence Memory (GAME_002).
 * Manages 12 progressive rounds, non-repeating random sequences, per-round retries (max 3),
 * attempts/mistakes tracking, score, and accuracy.
 */
public class SequenceMemoryEngine {

    public static final String GAME_ID = "GAME_002";
    public static final int TOTAL_ROUNDS = 12;
    public static final int MAX_ATTEMPTS_PER_ROUND = 3;
    public static final int INITIAL_SCORE = 100;
    public static final int MISTAKE_PENALTY = 5;

    public enum ColorButton {
        RED,
        GREEN,
        BLUE,
        YELLOW
    }

    public enum GameState {
        PREPARING,
        PLAYING_SEQUENCE,
        WAITING_FOR_INPUT,
        SHOWING_RETRY_MESSAGE,
        GAME_COMPLETED,
        GAME_FAILED
    }

    public enum TapOutcome {
        IGNORED,
        CORRECT_STEP,
        ROUND_COMPLETED,
        INCORRECT_RETRY,
        ROUND_FAILED_GAME_OVER,
        GAME_COMPLETED
    }

    private final Random random;
    private int currentRound;
    private int roundsCompleted;
    private int attemptsUsedInRound;
    private int inputIndex;
    private int totalAttempts;
    private int mistakes;
    private List<ColorButton> currentSequence;
    private GameState gameState;

    public SequenceMemoryEngine() {
        this(new Random());
    }

    public SequenceMemoryEngine(Random random) {
        this.random = random;
        this.currentRound = 1;
        this.roundsCompleted = 0;
        this.attemptsUsedInRound = 0;
        this.inputIndex = 0;
        this.totalAttempts = 0;
        this.mistakes = 0;
        this.currentSequence = generateSequence(getSequenceLengthForRound(1), this.random);
        this.gameState = GameState.PREPARING;
    }

    /**
     * Restores an existing session state (e.g., after Activity configuration change).
     */
    public SequenceMemoryEngine(
            int currentRound,
            int roundsCompleted,
            int attemptsUsedInRound,
            int inputIndex,
            int totalAttempts,
            int mistakes,
            List<ColorButton> restoredSequence,
            GameState gameState
    ) {
        if (restoredSequence == null || restoredSequence.isEmpty()) {
            throw new IllegalArgumentException("Restored sequence must not be empty");
        }
        this.random = new Random();
        this.currentRound = currentRound;
        this.roundsCompleted = roundsCompleted;
        this.attemptsUsedInRound = attemptsUsedInRound;
        this.inputIndex = inputIndex;
        this.totalAttempts = totalAttempts;
        this.mistakes = mistakes;
        this.currentSequence = new ArrayList<>(restoredSequence);
        this.gameState = gameState;
    }

    public static int getSequenceLengthForRound(int round) {
        if (round <= 2) {
            return 2;
        }
        if (round <= 5) {
            return 3;
        }
        if (round <= 8) {
            return 4;
        }
        return 5;
    }

    /**
     * Generates a random sequence of {@code length} colors with no consecutive identical colors.
     */
    public static List<ColorButton> generateSequence(int length, Random random) {
        if (length <= 0) {
            throw new IllegalArgumentException("Sequence length must be positive");
        }
        ColorButton[] allColors = ColorButton.values();
        List<ColorButton> sequence = new ArrayList<>(length);

        ColorButton prev = allColors[random.nextInt(allColors.length)];
        sequence.add(prev);

        for (int i = 1; i < length; i++) {
            int pickIndex = random.nextInt(allColors.length - 1);
            ColorButton next = null;
            int seenOther = 0;
            for (ColorButton candidate : allColors) {
                if (candidate == prev) {
                    continue;
                }
                if (seenOther == pickIndex) {
                    next = candidate;
                    break;
                }
                seenOther++;
            }
            sequence.add(next);
            prev = next;
        }
        return sequence;
    }

    public void beginPlayback() {
        if (gameState == GameState.GAME_COMPLETED || gameState == GameState.GAME_FAILED) {
            return;
        }
        inputIndex = 0;
        gameState = GameState.PLAYING_SEQUENCE;
    }

    public void finishPlayback() {
        if (gameState == GameState.PLAYING_SEQUENCE) {
            inputIndex = 0;
            gameState = GameState.WAITING_FOR_INPUT;
        }
    }

    public void prepareNextRoundPlayback() {
        if (gameState == GameState.PREPARING || gameState == GameState.SHOWING_RETRY_MESSAGE) {
            inputIndex = 0;
            gameState = GameState.PLAYING_SEQUENCE;
        }
    }

    /**
     * Processes a patient's color button tap while waiting for input.
     */
    public TapOutcome submitTap(ColorButton tappedColor) {
        if (gameState != GameState.WAITING_FOR_INPUT || tappedColor == null) {
            return TapOutcome.IGNORED;
        }
        if (inputIndex < 0 || inputIndex >= currentSequence.size()) {
            return TapOutcome.IGNORED;
        }

        ColorButton expected = currentSequence.get(inputIndex);
        if (tappedColor != expected) {
            totalAttempts++;
            mistakes++;
            attemptsUsedInRound++;
            inputIndex = 0;

            if (attemptsUsedInRound >= MAX_ATTEMPTS_PER_ROUND) {
                gameState = GameState.GAME_FAILED;
                return TapOutcome.ROUND_FAILED_GAME_OVER;
            }
            gameState = GameState.SHOWING_RETRY_MESSAGE;
            return TapOutcome.INCORRECT_RETRY;
        }

        inputIndex++;
        if (inputIndex < currentSequence.size()) {
            return TapOutcome.CORRECT_STEP;
        }

        // Complete sequence reproduced correctly.
        totalAttempts++;
        roundsCompleted++;
        inputIndex = 0;

        if (currentRound >= TOTAL_ROUNDS) {
            gameState = GameState.GAME_COMPLETED;
            return TapOutcome.GAME_COMPLETED;
        }

        currentRound++;
        attemptsUsedInRound = 0;
        currentSequence = generateSequence(getSequenceLengthForRound(currentRound), random);
        gameState = GameState.PREPARING;
        return TapOutcome.ROUND_COMPLETED;
    }

    public int getCurrentRound() {
        return currentRound;
    }

    public int getCurrentSequenceLength() {
        return currentSequence.size();
    }

    public int getRoundsCompleted() {
        return roundsCompleted;
    }

    public int getAttemptsUsedInRound() {
        return attemptsUsedInRound;
    }

    public int getInputIndex() {
        return inputIndex;
    }

    public int getTotalAttempts() {
        return totalAttempts;
    }

    public int getMistakes() {
        return mistakes;
    }

    public List<ColorButton> getCurrentSequence() {
        return Collections.unmodifiableList(currentSequence);
    }

    public GameState getGameState() {
        return gameState;
    }

    public boolean isTerminalState() {
        return gameState == GameState.GAME_COMPLETED || gameState == GameState.GAME_FAILED;
    }

    public int getScore() {
        return Math.max(0, INITIAL_SCORE - (mistakes * MISTAKE_PENALTY));
    }

    public double getAccuracy() {
        if (totalAttempts <= 0) {
            return 0.0;
        }
        int correctAttempts = totalAttempts - mistakes;
        return ((double) correctAttempts / totalAttempts) * 100.0;
    }
}
