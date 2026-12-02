package com.example.cameraapp.dashboard.patient.games.memorymatch;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.example.cameraapp.R;

/**
 * Represents a single card in the Memory Match (GAME_001) 12-card deck.
 */
public class MemoryCard {

    public enum State {
        FACE_DOWN,
        FACE_UP,
        MATCHED
    }

    public enum ObjectType {
        TEA("Tea", R.string.memory_obj_tea, R.drawable.ic_memory_tea),
        BRUSH("Brush", R.string.memory_obj_brush, R.drawable.ic_memory_brush),
        MOBILE_PHONE("Mobile phone", R.string.memory_obj_mobile_phone, R.drawable.ic_memory_mobile_phone),
        SPOON("Spoon", R.string.memory_obj_spoon, R.drawable.ic_memory_spoon),
        CAT("Cat", R.string.memory_obj_cat, R.drawable.ic_memory_cat),
        UMBRELLA("Umbrella", R.string.memory_obj_umbrella, R.drawable.ic_memory_umbrella);

        private final String displayName;
        @StringRes
        private final int labelResId;
        @DrawableRes
        private final int drawableResId;

        ObjectType(String displayName, @StringRes int labelResId, @DrawableRes int drawableResId) {
            this.displayName = displayName;
            this.labelResId = labelResId;
            this.drawableResId = drawableResId;
        }

        public String getDisplayName() {
            return displayName;
        }

        @StringRes
        public int getLabelResId() {
            return labelResId;
        }

        @DrawableRes
        public int getDrawableResId() {
            return drawableResId;
        }
    }

    private final ObjectType objectType;
    private State state;

    public MemoryCard(ObjectType objectType) {
        this(objectType, State.FACE_DOWN);
    }

    public MemoryCard(ObjectType objectType, State state) {
        this.objectType = objectType;
        this.state = state;
    }

    public ObjectType getObjectType() {
        return objectType;
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    public boolean isFaceDown() {
        return state == State.FACE_DOWN;
    }

    public boolean isFaceUp() {
        return state == State.FACE_UP;
    }

    public boolean isMatched() {
        return state == State.MATCHED;
    }
}
