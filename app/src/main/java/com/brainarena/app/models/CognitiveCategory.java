package com.brainarena.app.models;

import com.example.R;

public enum CognitiveCategory {
    VISUAL_MEMORY("VISUAL_MEMORY", "Visual Memory", R.color.game_memory_tint),
    LOGICAL_REASONING("LOGICAL_REASONING", "Logical Reasoning", R.color.game_number_tint),
    REACTION_SPEED("REACTION_SPEED", "Reaction Speed", R.color.game_reaction_tint),
    CONCENTRATION("CONCENTRATION", "Concentration", R.color.game_focus_tint),
    NUMERICAL_ABILITY("NUMERICAL_ABILITY", "Numerical Ability", R.color.game_math_tint);

    private final String key;
    private final String displayName;
    private final int colorRes;

    CognitiveCategory(String key, String displayName, int colorRes) {
        this.key = key;
        this.displayName = displayName;
        this.colorRes = colorRes;
    }

    public String getKey() {
        return key;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getColorRes() {
        return colorRes;
    }

    public static CognitiveCategory fromKey(String key) {
        for (CognitiveCategory category : values()) {
            if (category.key.equals(key)) {
                return category;
            }
        }
        return VISUAL_MEMORY;
    }
}
