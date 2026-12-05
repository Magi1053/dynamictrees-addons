package com.skcraft.dtsable.tree;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FellingBudgetTest {
    @Test
    void choppingASingleTwigDoesNotCreateALog() {
        var result = FellingBudget.allocate(Map.of(), List.of(Map.of(0, WoodYield.volumeForRadius(1, 8))));
        assertEquals(Map.of(), result.pieces().getFirst());
        assertEquals(Map.of(0, 64), result.remainder());
    }

    @Test
    void manyTwigCutsOnlyPayForTheirCombinedWood() {
        Map<Integer, Integer> credit = Map.of();
        int paid = 0;
        for (int twig = 0; twig < 64; twig++) {
            var result = FellingBudget.allocate(credit, List.of(Map.of(0, 64)));
            paid += result.pieces().getFirst().getOrDefault(0, 0);
            credit = result.remainder();
            assertEquals(twig == 63 ? 4_096 : 0, paid);
        }
        assertEquals(Map.of(), credit);
    }

    @Test
    void cutAndCrownShareFractionalVolumeInsteadOfGettingIndependentMinimums() {
        var result = FellingBudget.allocate(Map.of(), List.of(Map.of(0, 1_536), Map.of(0, 3_072)));
        assertEquals(List.of(Map.of(), Map.of(0, 4_096)), result.pieces());
        assertEquals(Map.of(0, 512), result.remainder());
    }

    @Test
    void aThickCutPaysItsWholeCrossSectionAndHonorsLootScale() {
        int core = WoodYield.scaledVolume(WoodYield.volumeForRadius(24, 24), 2.0);
        var result = FellingBudget.allocate(Map.of(), List.of(Map.of(0, core)));
        assertEquals(Map.of(0, 18 * 4_096), result.pieces().getFirst());
        assertEquals(Map.of(), result.remainder());
    }

    @Test
    void twigFirstTrunkFirstAndWholeTreeGiveTheSameLogs() {
        List<Map<Integer, Integer>> tree = new ArrayList<>();
        for (int radius : new int[]{8, 7, 6, 5}) tree.add(Map.of(0, WoodYield.volumeForRadius(radius, 8)));
        for (int i = 0; i < 32; i++) tree.add(Map.of(0, WoodYield.volumeForRadius(1, 8)));
        assertEquals(Map.of(0, 3 * 4_096), harvest(tree));
        Collections.reverse(tree);
        assertEquals(Map.of(0, 3 * 4_096), harvest(tree));
        assertEquals(Map.of(0, 3 * 4_096), harvest(List.of(sum(tree))));
    }

    @Test
    void randomCutOrdersAndBodySplitsConserveWholeTreeYield() {
        Random random = new Random(0xD75AB1E);
        for (int sample = 0; sample < 1_000; sample++) {
            int base = 4 + random.nextInt(21);
            double scale = new double[]{0, 0.5, 1, 1.75, 2}[random.nextInt(5)];
            List<Map<Integer, Integer>> tree = new ArrayList<>();
            // Use one fixed tree unit for every cut, including pieces without the base.
            for (int i = 0, n = 5 + random.nextInt(100); i < n; i++) {
                int radius = 1 + random.nextInt(base);
                int volume = WoodYield.scaledVolume(WoodYield.volumeForRadius(radius, base), scale);
                tree.add(Map.of(random.nextInt(2), volume));
            }
            Map<Integer, Integer> expected = harvest(List.of(sum(tree)));
            Collections.shuffle(tree, random);
            assertEquals(expected, harvest(tree), "cut order for sample " + sample);

            // One cut followed by any number of independent bodies, fully mined after arbitrary splits.
            var allocation = FellingBudget.allocate(Map.of(), tree);
            Map<Integer, Integer> actual = new HashMap<>();
            for (var piece : allocation.pieces()) {
                Map<Integer, Integer> parent = new HashMap<>(piece);
                Map<Integer, Integer> child = WoodBudget.takeSplitShare(parent, Map.of(0, 1, 1, 1), Map.of(0, 2, 1, 2));
                sumInto(actual, WoodBudget.pay(parent, Map.of(), new HashMap<>()));
                sumInto(actual, WoodBudget.pay(child, Map.of(), new HashMap<>()));
            }
            assertEquals(expected, actual, "body splits for sample " + sample);
            allocation.remainder().values().forEach(value -> assertTrue(value > 0 && value < 4_096));
            Map<Integer, Integer> accounted = new HashMap<>(actual);
            sumInto(accounted, allocation.remainder());
            Map<Integer, Integer> raw = sum(tree);
            raw.values().removeIf(value -> value == 0);
            assertEquals(raw, accounted, "no volume created or counted twice");
        }
    }

    private static Map<Integer, Integer> harvest(List<Map<Integer, Integer>> cuts) {
        Map<Integer, Integer> paid = new HashMap<>();
        Map<Integer, Integer> carried = Map.of();
        for (var cut : cuts) {
            var allocation = FellingBudget.allocate(carried, List.of(cut));
            sumInto(paid, allocation.pieces().getFirst());
            carried = allocation.remainder();
        }
        return paid;
    }

    private static Map<Integer, Integer> sum(List<Map<Integer, Integer>> pieces) {
        Map<Integer, Integer> result = new HashMap<>();
        pieces.forEach(piece -> sumInto(result, piece));
        return result;
    }

    private static void sumInto(Map<Integer, Integer> result, Map<Integer, Integer> volume) {
        volume.forEach((index, amount) -> result.merge(index, amount, Integer::sum));
    }
}
