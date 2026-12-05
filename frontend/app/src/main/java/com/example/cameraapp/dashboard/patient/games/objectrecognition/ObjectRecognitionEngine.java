package com.example.cameraapp.dashboard.patient.games.objectrecognition;

import androidx.annotation.DrawableRes;

import com.example.cameraapp.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Pure gameplay and scoring engine for Object Recognition (GAME_003).
 *
 * <p>Manages the 40-object catalogue, session generation (10 unique questions with 4 choices
 * each), answer evaluation, and score / accuracy tracking.  All gameplay is offline.</p>
 */
public class ObjectRecognitionEngine {

    public static final String GAME_ID         = "GAME_003";
    public static final int    TOTAL_QUESTIONS = 10;
    public static final int    CHOICES_PER_Q   = 4;

    // -------------------------------------------------------------------------
    // Object descriptor
    // -------------------------------------------------------------------------

    public static final class ObjectItem {
        private final String displayName;
        private final String category;
        @DrawableRes
        private final int drawableResId;

        public ObjectItem(String displayName, String category, @DrawableRes int drawableResId) {
            this.displayName  = displayName;
            this.category     = category;
            this.drawableResId = drawableResId;
        }

        public String getDisplayName()   { return displayName; }
        public String getCategory()      { return category; }
        @DrawableRes
        public int getDrawableResId()    { return drawableResId; }
    }

    // -------------------------------------------------------------------------
    // Complete 40-object catalogue
    // -------------------------------------------------------------------------

    private static final List<ObjectItem> CATALOGUE = buildCatalogue();

    private static List<ObjectItem> buildCatalogue() {
        List<ObjectItem> list = new ArrayList<>(40);

        // Kitchen
        list.add(new ObjectItem("Cup",           "Kitchen",      R.drawable.object_cup));
        list.add(new ObjectItem("Spoon",         "Kitchen",      R.drawable.object_spoon));
        list.add(new ObjectItem("Plate",         "Kitchen",      R.drawable.object_plate));
        list.add(new ObjectItem("Kettle",        "Kitchen",      R.drawable.object_kettle));
        list.add(new ObjectItem("Fork",          "Kitchen",      R.drawable.object_fork));
        list.add(new ObjectItem("Bowl",          "Kitchen",      R.drawable.object_bowl));
        list.add(new ObjectItem("Knife",         "Kitchen",      R.drawable.object_knife));
        list.add(new ObjectItem("Glass",         "Kitchen",      R.drawable.object_glass));

        // Personal care
        list.add(new ObjectItem("Comb",          "Personal Care", R.drawable.object_comb));
        list.add(new ObjectItem("Toothbrush",    "Personal Care", R.drawable.object_toothbrush));
        list.add(new ObjectItem("Soap",          "Personal Care", R.drawable.object_soap));
        list.add(new ObjectItem("Mirror",        "Personal Care", R.drawable.object_mirror));
        list.add(new ObjectItem("Razor",         "Personal Care", R.drawable.object_razor));

        // Clothing
        list.add(new ObjectItem("Shoes",         "Clothing",     R.drawable.object_shoes));
        list.add(new ObjectItem("Shirt",         "Clothing",     R.drawable.object_shirt));
        list.add(new ObjectItem("Hat",           "Clothing",     R.drawable.object_hat));
        list.add(new ObjectItem("Gloves",        "Clothing",     R.drawable.object_gloves));
        list.add(new ObjectItem("Belt",          "Clothing",     R.drawable.object_belt));
        list.add(new ObjectItem("Socks",         "Clothing",     R.drawable.object_socks));

        // Household
        list.add(new ObjectItem("Clock",         "Household",    R.drawable.object_clock));
        list.add(new ObjectItem("Chair",         "Household",    R.drawable.object_chair));
        list.add(new ObjectItem("Lamp",          "Household",    R.drawable.object_lamp));
        list.add(new ObjectItem("Book",          "Household",    R.drawable.object_book));
        list.add(new ObjectItem("Scissors",      "Household",    R.drawable.object_scissors));
        list.add(new ObjectItem("Candle",        "Household",    R.drawable.object_candle));
        list.add(new ObjectItem("Basket",        "Household",    R.drawable.object_basket));

        // Food
        list.add(new ObjectItem("Apple",         "Food",         R.drawable.object_apple));
        list.add(new ObjectItem("Banana",        "Food",         R.drawable.object_banana));
        list.add(new ObjectItem("Bread",         "Food",         R.drawable.object_bread));
        list.add(new ObjectItem("Orange",        "Food",         R.drawable.object_orange));
        list.add(new ObjectItem("Tomato",        "Food",         R.drawable.object_tomato));
        list.add(new ObjectItem("Carrot",        "Food",         R.drawable.object_carrot));

        // Everyday utilities
        list.add(new ObjectItem("Keys",          "Utilities",    R.drawable.object_keys));
        list.add(new ObjectItem("Umbrella",      "Utilities",    R.drawable.object_umbrella));
        list.add(new ObjectItem("Telephone",     "Utilities",    R.drawable.object_telephone));
        list.add(new ObjectItem("Pen",           "Utilities",    R.drawable.object_pen));
        list.add(new ObjectItem("Bag",           "Utilities",    R.drawable.object_bag));
        list.add(new ObjectItem("Wallet",        "Utilities",    R.drawable.object_wallet));
        list.add(new ObjectItem("Torch",         "Utilities",    R.drawable.object_torch));
        list.add(new ObjectItem("Envelope",      "Utilities",    R.drawable.object_envelope));

        return Collections.unmodifiableList(list);
    }

    public static List<ObjectItem> getCatalogue() {
        return CATALOGUE;
    }

    // -------------------------------------------------------------------------
    // Session state
    // -------------------------------------------------------------------------

    /** The 10 objects selected for this session, in question order. */
    private final List<ObjectItem> sessionObjects;

    /**
     * Choices for each question: a 2-D array where
     * {@code choiceLabels[q][c]} is the display name of choice c for question q.
     */
    private final String[][] choiceLabels;

    /** Index into {@code choiceLabels[q]} that holds the correct answer for question q. */
    private final int[] correctChoiceIndex;

    private int     currentQuestionIndex = 0;
    private int     mistakes             = 0;
    private boolean gameCompleted        = false;

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    /** Creates a fresh session by shuffling the catalogue and picking 10 objects. */
    public ObjectRecognitionEngine() {
        this(new Random());
    }

    public ObjectRecognitionEngine(Random random) {
        // 1. Shuffle catalogue and pick the first 10.
        List<ObjectItem> shuffled = new ArrayList<>(CATALOGUE);
        Collections.shuffle(shuffled, random);
        List<ObjectItem> selected = new ArrayList<>(shuffled.subList(0, TOTAL_QUESTIONS));

        this.sessionObjects      = Collections.unmodifiableList(selected);
        this.choiceLabels        = new String[TOTAL_QUESTIONS][CHOICES_PER_Q];
        this.correctChoiceIndex  = new int[TOTAL_QUESTIONS];

        // 2. Generate choices for every question.
        for (int q = 0; q < TOTAL_QUESTIONS; q++) {
            generateChoicesForQuestion(q, random);
        }
    }

    /**
     * Restores a session from saved state (e.g. after a configuration change).
     */
    public ObjectRecognitionEngine(
            List<ObjectItem>  sessionObjects,
            String[][]        choiceLabels,
            int[]             correctChoiceIndex,
            int               currentQuestionIndex,
            int               mistakes,
            boolean           gameCompleted
    ) {
        if (sessionObjects == null || sessionObjects.size() != TOTAL_QUESTIONS) {
            throw new IllegalArgumentException(
                    "sessionObjects must contain exactly " + TOTAL_QUESTIONS + " items");
        }
        this.sessionObjects       = Collections.unmodifiableList(new ArrayList<>(sessionObjects));
        this.choiceLabels         = deepCopy(choiceLabels);
        this.correctChoiceIndex   = correctChoiceIndex.clone();
        this.currentQuestionIndex = currentQuestionIndex;
        this.mistakes             = mistakes;
        this.gameCompleted        = gameCompleted;
    }

    // -------------------------------------------------------------------------
    // Choice generation
    // -------------------------------------------------------------------------

    private void generateChoicesForQuestion(int q, Random random) {
        ObjectItem correct = sessionObjects.get(q);

        // Pool of distractor names (all catalogue items except the correct one).
        List<String> pool = new ArrayList<>(CATALOGUE.size() - 1);
        for (ObjectItem item : CATALOGUE) {
            if (!item.getDisplayName().equals(correct.getDisplayName())) {
                pool.add(item.getDisplayName());
            }
        }
        Collections.shuffle(pool, random);

        // Pick 3 unique distractors.
        List<String> choices = new ArrayList<>(CHOICES_PER_Q);
        choices.add(correct.getDisplayName());
        for (int i = 0; i < 3; i++) {
            choices.add(pool.get(i));
        }

        // Shuffle so the correct answer is in a random position.
        Collections.shuffle(choices, random);

        for (int c = 0; c < CHOICES_PER_Q; c++) {
            choiceLabels[q][c] = choices.get(c);
        }
        correctChoiceIndex[q] = choices.indexOf(correct.getDisplayName());
    }

    // -------------------------------------------------------------------------
    // Gameplay API
    // -------------------------------------------------------------------------

    /**
     * Records a player answer for the current question.
     *
     * @param choiceIndex 0-3 index of the tapped button.
     * @return {@code true} if the answer was correct.
     * @throws IllegalStateException if the game is already completed.
     */
    public boolean submitAnswer(int choiceIndex) {
        if (gameCompleted) {
            throw new IllegalStateException("Game is already completed");
        }
        boolean correct = (choiceIndex == correctChoiceIndex[currentQuestionIndex]);
        if (!correct) {
            mistakes++;
        }
        currentQuestionIndex++;
        if (currentQuestionIndex >= TOTAL_QUESTIONS) {
            gameCompleted = true;
        }
        return correct;
    }

    // -------------------------------------------------------------------------
    // Accessors
    // -------------------------------------------------------------------------

    public ObjectItem getCurrentObject() {
        if (gameCompleted || currentQuestionIndex >= TOTAL_QUESTIONS) {
            return sessionObjects.get(TOTAL_QUESTIONS - 1);
        }
        return sessionObjects.get(currentQuestionIndex);
    }

    public ObjectItem getObjectAt(int questionIndex) {
        return sessionObjects.get(questionIndex);
    }

    public String[] getChoicesForCurrentQuestion() {
        int q = Math.min(currentQuestionIndex, TOTAL_QUESTIONS - 1);
        return choiceLabels[q].clone();
    }

    public String[] getChoicesForQuestion(int q) {
        return choiceLabels[q].clone();
    }

    public int getCorrectChoiceIndexForQuestion(int q) {
        return correctChoiceIndex[q];
    }

    public String getCorrectNameForQuestion(int q) {
        return sessionObjects.get(q).getDisplayName();
    }

    public int getCurrentQuestionIndex() { return currentQuestionIndex; }
    public int getMistakes()             { return mistakes; }
    public boolean isGameCompleted()     { return gameCompleted; }

    public int getAttempts() {
        // Every question answered increments the attempt count.  If the game is
        // still in progress the number of attempts so far equals the question index.
        return currentQuestionIndex;
    }

    public int getCorrectAnswers() {
        return currentQuestionIndex - mistakes;
    }

    public int getScore() {
        // score = correctAnswers × 10, range 0–100.
        return getCorrectAnswers() * 10;
    }

    public double getAccuracy() {
        int answered = getAttempts();
        if (answered <= 0) return 0.0;
        return ((double) getCorrectAnswers() / answered) * 100.0;
    }

    // -------------------------------------------------------------------------
    // State serialisation helpers
    // -------------------------------------------------------------------------

    /** Returns a mutable copy of the session object list (for Bundle serialisation). */
    public List<ObjectItem> getSessionObjects() {
        return new ArrayList<>(sessionObjects);
    }

    /** Returns a defensive copy of the full choice-labels matrix. */
    public String[][] getChoiceLabels() {
        return deepCopy(choiceLabels);
    }

    /** Returns a defensive copy of the correct-choice-index array. */
    public int[] getCorrectChoiceIndex() {
        return correctChoiceIndex.clone();
    }

    // -------------------------------------------------------------------------
    // Static helpers
    // -------------------------------------------------------------------------

    /**
     * Looks up an {@link ObjectItem} by drawable resource ID.
     * Returns {@code null} if not found.
     */
    public static ObjectItem findByDrawableResId(int resId) {
        for (ObjectItem item : CATALOGUE) {
            if (item.getDrawableResId() == resId) return item;
        }
        return null;
    }

    private static String[][] deepCopy(String[][] src) {
        String[][] copy = new String[src.length][];
        for (int i = 0; i < src.length; i++) {
            copy[i] = src[i].clone();
        }
        return copy;
    }
}
