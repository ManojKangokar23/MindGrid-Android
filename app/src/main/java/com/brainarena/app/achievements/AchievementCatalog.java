package com.brainarena.app.achievements;

import com.brainarena.app.database.entities.AchievementEntity;

import java.util.ArrayList;
import java.util.List;

public final class AchievementCatalog {
    public static final String ID_FIRST_VICTORY = "first_victory";
    public static final String ID_MEMORY_MASTER = "memory_master";
    public static final String ID_SPEED_DEMON = "speed_demon";
    public static final String ID_PERFECT_FOCUS = "perfect_focus";
    public static final String ID_MATH_GENIUS = "math_genius";
    public static final String ID_SEVEN_DAY_STREAK = "seven_day_streak";
    public static final String ID_HUNDRED_GAMES = "hundred_games";
    public static final String ID_ALL_ROUNDER = "all_rounder";

    private AchievementCatalog() {}

    public static List<AchievementEntity> buildDefaultCatalog() {
        List<AchievementEntity> list = new ArrayList<>();
        list.add(new AchievementEntity(
                ID_FIRST_VICTORY,
                "First Victory",
                "Complete your very first MindGrid game session.",
                50, 25,
                "Complete 1 game session",
                "trophy", 1
        ));
        list.add(new AchievementEntity(
                ID_MEMORY_MASTER,
                "Memory Master",
                "Reach 500+ score with at least 85% accuracy in Memory Matrix.",
                120, 60,
                "Memory Matrix: Score >= 500 & Accuracy >= 85%",
                "memory", 2
        ));
        list.add(new AchievementEntity(
                ID_SPEED_DEMON,
                "Speed Demon",
                "Achieve an average reaction time under 260 ms in Reaction Rush.",
                140, 70,
                "Reaction Rush: Avg <= 260 ms with no false starts",
                "bolt", 3
        ));
        list.add(new AchievementEntity(
                ID_PERFECT_FOCUS,
                "Perfect Focus",
                "Achieve 100% accuracy in a Focus Challenge session.",
                150, 75,
                "Focus Challenge: 100% accuracy",
                "focus", 4
        ));
        list.add(new AchievementEntity(
                ID_MATH_GENIUS,
                "Math Genius",
                "Score 650+ points with 90%+ accuracy in Math Sprint.",
                150, 75,
                "Math Sprint: Score >= 650 & Accuracy >= 90%",
                "math", 5
        ));
        list.add(new AchievementEntity(
                ID_SEVEN_DAY_STREAK,
                "Seven-Day Streak",
                "Complete brain training for 7 consecutive days.",
                250, 150,
                "Reach a 7-day training streak",
                "streak", 6
        ));
        list.add(new AchievementEntity(
                ID_HUNDRED_GAMES,
                "100 Games Completed",
                "Demonstrate dedication by completing 100 total training sessions.",
                500, 300,
                "Complete 100 total games",
                "crown", 7
        ));
        list.add(new AchievementEntity(
                ID_ALL_ROUNDER,
                "Cognitive All-Rounder",
                "Complete at least one session in all five MindGrid games.",
                180, 100,
                "Play all 5 game types",
                "brain", 8
        ));
        return list;
    }
}
