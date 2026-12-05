package com.skcraft.dtsable.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class StandingTreeYieldTest {
    @Test
    void reloadPreservesRootUnitAndFractionalWoodBetweenCuts() {
        CompoundTag entry = new CompoundTag();
        entry.putLong("root", new BlockPos(-10, 64, 20).asLong());
        entry.putInt("radius", 6);
        entry.putString("family", "dynamictrees:birch");
        entry.putIntArray("credit", new int[]{0, 3_072});
        ListTag roots = new ListTag();
        roots.add(entry);
        CompoundTag original = new CompoundTag();
        original.put("roots", roots);

        var saved = StandingTreeYield.load(original, null);
        CompoundTag roundTrip = saved.save(new CompoundTag(), null);
        assertEquals(original, roundTrip);
        CompoundTag reloaded = roundTrip.getList("roots", Tag.TAG_COMPOUND).getCompound(0);
        assertEquals(6, reloaded.getInt("radius"));
        int[] credit = reloaded.getIntArray("credit");
        var nextCut = FellingBudget.allocate(java.util.Map.of(credit[0], credit[1]),
                java.util.List.of(java.util.Map.of(0, 1_024)));
        assertEquals(java.util.Map.of(0, 4_096), nextCut.pieces().getFirst());
        assertEquals(java.util.Map.of(), nextCut.remainder());
    }

    @Test
    void reloadRejectsInvalidCreditThatCouldMintLogs() {
        CompoundTag entry = new CompoundTag();
        entry.putIntArray("credit", new int[]{0, -1, 1, 4_096, -1, 500, 2, 600});
        ListTag roots = new ListTag();
        roots.add(entry);
        CompoundTag input = new CompoundTag();
        input.put("roots", roots);
        CompoundTag output = StandingTreeYield.load(input, null).save(new CompoundTag(), null);
        assertArrayEquals(new int[]{2, 600}, output.getList("roots", Tag.TAG_COMPOUND)
                .getCompound(0).getIntArray("credit"));
    }
}
