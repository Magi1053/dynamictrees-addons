package com.skcraft.dtsable.tree;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Assigns each felled piece whole logs, carrying fractional wood to the rooted remainder. */
public final class FellingBudget {
    private FellingBudget() {}

    public record Allocation(List<Map<Integer, Integer>> pieces, Map<Integer, Integer> remainder) {}

    /** Pieces are the cut block followed by the independent bodies (or one saw harvest). */
    public static Allocation allocate(Map<Integer, Integer> carried, List<Map<Integer, Integer>> pieces) {
        Map<Integer, Integer> remainder = new HashMap<>(carried);
        List<Map<Integer, Integer>> budgets = new ArrayList<>();
        for (Map<Integer, Integer> piece : pieces) {
            piece.forEach((index, volume) -> remainder.merge(index, volume, Integer::sum));
            Map<Integer, Integer> logs = new HashMap<>();
            remainder.replaceAll((index, volume) -> {
                int whole = volume / WoodYield.FULL_LOG_VOLUME * WoodYield.FULL_LOG_VOLUME;
                if (whole > 0) logs.put(index, whole);
                return volume - whole;
            });
            remainder.values().removeIf(volume -> volume <= 0);
            budgets.add(Map.copyOf(logs));
        }
        return new Allocation(List.copyOf(budgets), Map.copyOf(remainder));
    }
}
