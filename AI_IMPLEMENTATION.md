# BrainArena – Offline Adaptive AI Implementation

BrainArena implements a deterministic, transparent, strictly offline **Adaptive Intelligence Engine** (`com.brainarena.app.ai.*`) in pure Java—with zero cloud LLM/ML endpoints or hardcoded mock recommendations.

---

## Core Components

1. **`AdaptiveEngine` (`ai/engine/AdaptiveEngine.java`)**
   - Analyzes up to the 10 most recent `GameSessionEntity` records for a specific `GameType` in chronological order.
   - **Exponentially Weighted Moving Average (EWMA)**: Smooths noisy single-round spikes using `alpha = 0.45` across accuracy, score, and effective response time (`reactionTimeMs` or `durationMs / roundsCompleted`).
   - **Linear Trend Slope**: Computes least-squares slope over recent session accuracies to detect rapid improvement (`slope > 2.5` per session at `>= 85%` rolling accuracy over `>= 3` rounds).
   - **Bounded Difficulty Adaptation (`1..10`, baseline `2`)**:
     - **Step Up (`+1`)**: Triggered when rolling EWMA accuracy `> 90%` AND at least `2` consecutive recent sessions at or above the current difficulty achieved `>= 90%` accuracy (or strong upward trend at `>= 85%`).
     - **Step Down (`-1`)**: Triggered when rolling EWMA accuracy `< 50%` OR `2+` consecutive sessions fall below `50%` with latest accuracy `< 60%`.
     - **Maintain**: Held steady in the optimal `70%–90%` learning zone.
   - **Speed–Accuracy Balance Feedback**: Compares `avgResponseTimeMs` against game-specific fast/slow thresholds (`REACTION_RUSH`, `FOCUS_CHALLENGE`, `MATH_SPRINT`, `NUMBER_MASTER`, `MEMORY_MATRIX`) to deliver actionable coaching (`Accuracy-focused practice`, `Speed-focused practice`, or `Balanced mastery`).
   - **Category Index (`computeCategoryScore`)**: Produces a `0..100` game-based performance score weighting recent sessions (`limit = 8`), accuracy (`80%`), difficulty bonus (`20%`), and—for `REACTION_RUSH`—milliseconds reaction speed.

2. **`RecommendationGenerator` (`ai/recommendations/RecommendationGenerator.java`)**
   - Reads real `CognitiveScoreEntity`, `GameSessionEntity`, and `AIRecommendationEntity` rows to identify the player's `strongestCategory`, `weakestCategory`, and next `recommendedGame`.
   - Prioritizes unplayed cognitive domains first for balanced baseline calibration, then targets the weakest domain below `65/100`, or challenges peak strengths once all domains exceed `65/100`.

3. **`DailyRoutineGenerator` (`training/DailyRoutineGenerator.java`)**
   - Generates a persisted 3-game daily training sequence per user per local calendar date (`DateUtils.todayKey()`), anchored on the weakest/lowest-scored cognitive domains and scaled by each game's latest `AIRecommendationEntity` difficulty.
