package com.brainarena.app.models;

import com.example.R;

public enum GameType {
    MEMORY_MATRIX(
            "MEMORY_MATRIX",
            "Memory Matrix",
            CognitiveCategory.VISUAL_MEMORY,
            "Memorize highlighted 2D grid tiles and reproduce the pattern after they fade.",
            "Watch the highlighted tiles carefully during the memorization timer, then tap the exact same cells before the recall timer expires.",
            R.drawable.ic_game_memory,
            R.color.game_memory_tint
    ),
    NUMBER_MASTER(
            "NUMBER_MASTER",
            "Number Master",
            CognitiveCategory.LOGICAL_REASONING,
            "Solve algorithmic number sequences and missing-value logic puzzles.",
            "Identify the rule connecting each sequence and select the missing number before the round timer ends.",
            R.drawable.ic_game_number,
            R.color.game_number_tint
    ),
    REACTION_RUSH(
            "REACTION_RUSH",
            "Reaction Rush",
            CognitiveCategory.REACTION_SPEED,
            "Measure millisecond response speed when the visual target activates.",
            "Press Start, wait calmly while the pad is armed, and tap the instant the target signal turns bright emerald. Tapping early triggers a false start.",
            R.drawable.ic_game_reaction,
            R.color.game_reaction_tint
    ),
    FOCUS_CHALLENGE(
            "FOCUS_CHALLENGE",
            "Focus Challenge",
            CognitiveCategory.CONCENTRATION,
            "Beat Stroop color-word conflict using color and accessible shape cues.",
            "Read the instruction cue carefully: match the FONT COLOR (and paired geometric shape), ignoring the distracting written word.",
            R.drawable.ic_game_focus,
            R.color.game_focus_tint
    ),
    MATH_SPRINT(
            "MATH_SPRINT",
            "Math Sprint",
            CognitiveCategory.NUMERICAL_ABILITY,
            "Rapid arithmetic challenges with multiple-choice or direct numeric input.",
            "Solve as many arithmetic problems accurately as possible within 60 seconds. Switch between Multiple Choice and Direct Input anytime before starting.",
            R.drawable.ic_game_math,
            R.color.game_math_tint
    );

    private final String key;
    private final String displayName;
    private final CognitiveCategory category;
    private final String description;
    private final String instructions;
    private final int iconRes;
    private final int accentColorRes;

    GameType(String key, String displayName, CognitiveCategory category,
             String description, String instructions, int iconRes, int accentColorRes) {
        this.key = key;
        this.displayName = displayName;
        this.category = category;
        this.description = description;
        this.instructions = instructions;
        this.iconRes = iconRes;
        this.accentColorRes = accentColorRes;
    }

    public String getKey() {
        return key;
    }

    public String getDisplayName() {
        return displayName;
    }

    public CognitiveCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getInstructions() {
        return instructions;
    }

    public int getIconRes() {
        return iconRes;
    }

    public int getAccentColorRes() {
        return accentColorRes;
    }

    public static GameType fromKey(String key) {
        for (GameType type : values()) {
            if (type.key.equals(key)) {
                return type;
            }
        }
        return MEMORY_MATRIX;
    }
}
