package com.skcraft.dtsable.tree;

import com.dtteam.dynamictrees.tree.species.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Authoritative ownership metadata for one managed Sable tree body.
 *
 * {@code unpaidVolume} is the scaled DT branch volume still owed per branch-block index.
 * New bodies receive whole-log shares of the standing tree's volume; fractional credit stays
 * rooted. The debt shrinks as logs are paid and is conserved when bodies split.
 * {@code pendingSeeds} is a retired quota retained for constructor/save compatibility; it is never paid.
 */
public record FallenTreeBody(
        UUID id,
        ResourceKey<Level> dimension,
        Species species,
        int baseRadius,
        boolean establishedTree,
        Set<BlockPos> wood,
        Set<BlockPos> leaves,
        Map<BlockPos, BlockPos> shellOwners,
        Map<Integer, Integer> unpaidVolume,
        int pendingSeeds) {
    public FallenTreeBody {
        baseRadius = Math.max(0, baseRadius);
        pendingSeeds = Math.max(0, pendingSeeds);
        wood = Set.copyOf(wood);
        leaves = Set.copyOf(leaves);
        shellOwners = Map.copyOf(shellOwners);
        unpaidVolume = Map.copyOf(unpaidVolume);
    }

    public boolean owns(BlockPos pos) {
        return wood.contains(pos) || leaves.contains(pos) || shellOwners.containsKey(pos);
    }

    public FallenTreeBody withBlocks(Set<BlockPos> wood, Set<BlockPos> leaves, Map<BlockPos, BlockPos> shellOwners,
                                     Map<Integer, Integer> unpaidVolume) {
        return new FallenTreeBody(id, dimension, species, baseRadius, establishedTree, wood, leaves, shellOwners,
                unpaidVolume, pendingSeeds);
    }

    public FallenTreeBody withLeaves(Set<BlockPos> leaves) {
        return withBlocks(wood, leaves, shellOwners, unpaidVolume);
    }

    public FallenTreeBody withPendingSeeds(int pendingSeeds) {
        return new FallenTreeBody(id, dimension, species, baseRadius, establishedTree, wood, leaves, shellOwners,
                unpaidVolume, pendingSeeds);
    }

    /** A new body that inherits this body's standing-tree metadata. */
    public FallenTreeBody child(UUID childId, Set<BlockPos> wood, Set<BlockPos> leaves,
                                Map<BlockPos, BlockPos> shellOwners, Map<Integer, Integer> unpaidVolume,
                                int pendingSeeds) {
        return new FallenTreeBody(childId, dimension, species, baseRadius, establishedTree, wood, leaves,
                shellOwners, unpaidVolume, pendingSeeds);
    }
}
