package com.brainarena.app.games.memorymatrix;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure Java pattern generator for Memory Matrix.
 * Guarantees valid grid sizes (3x3 to 6x6) and zero duplicate cell positions.
 */
public final class MemoryPatternGenerator {
    private static final SecureRandom RANDOM = new SecureRandom();

    public static class GridConfig {
        public final int gridSize;
        public final int targetCount;
        public final long memorizeDurationMs;
        public final long recallDurationMs;

        public GridConfig(int gridSize, int targetCount, long memorizeDurationMs, long recallDurationMs) {
            this.gridSize = gridSize;
            this.targetCount = targetCount;
            this.memorizeDurationMs = memorizeDurationMs;
            this.recallDurationMs = recallDurationMs;
        }
    }

    private MemoryPatternGenerator() {}

    public static GridConfig configFor(int difficulty, int roundIndex) {
        int clampedDiff = Math.max(1, Math.min(10, difficulty));
        int gridSize;
        int baseTargets;
        if (clampedDiff <= 2) {
            gridSize = 3;
            baseTargets = 3 + (roundIndex / 2);
        } else if (clampedDiff <= 4) {
            gridSize = 4;
            baseTargets = 4 + (roundIndex / 2);
        } else if (clampedDiff <= 7) {
            gridSize = 5;
            baseTargets = 5 + clampedDiff / 2 + (roundIndex / 2);
        } else {
            gridSize = 6;
            baseTargets = 7 + (clampedDiff - 7) + (roundIndex / 2);
        }
        int maxAllowed = (gridSize * gridSize) / 2 + 1;
        int targets = Math.min(maxAllowed, Math.max(3, baseTargets));
        long memorizeMs = Math.max(1800L, 3400L - (clampedDiff * 140L)) + (targets * 140L);
        long recallMs = Math.max(8000L, 14000L - (clampedDiff * 400L));
        return new GridConfig(gridSize, targets, memorizeMs, recallMs);
    }

    public static List<Integer> generateUniqueTargets(int gridSize, int targetCount) {
        int totalCells = gridSize * gridSize;
        int count = Math.min(totalCells, Math.max(1, targetCount));
        List<Integer> indices = new ArrayList<>(totalCells);
        for (int i = 0; i < totalCells; i++) {
            indices.add(i);
        }
        Collections.shuffle(indices, RANDOM);
        return new ArrayList<>(indices.subList(0, count));
    }
}
