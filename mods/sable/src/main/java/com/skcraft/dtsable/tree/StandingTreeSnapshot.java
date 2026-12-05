package com.skcraft.dtsable.tree;

import com.dtteam.dynamictrees.block.branch.BranchBlock;
import com.dtteam.dynamictrees.tree.TreeHelper;
import com.skcraft.dtsable.dt.DtIntegration;
import com.skcraft.dtsable.dt.DtSableConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The rooted network before DT removes the cut, shared by felling and the standing Jade hint. */
public record StandingTreeSnapshot(BlockPos root, BlockPos base, int baseRadius,
                                   Map<BlockPos, BlockState> wood, Map<BlockPos, List<BlockPos>> links) {
    public static StandingTreeSnapshot capture(Level level, BlockPos cut) {
        BlockState selected = level.getBlockState(cut);
        if (!(selected.getBlock() instanceof BranchBlock selectedBranch)) return null;
        Map<BlockPos, BlockState> wood = new HashMap<>();
        Map<BlockPos, List<BlockPos>> links = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        wood.put(cut.immutable(), selected);
        queue.add(cut);
        int radius = 0;
        while (!queue.isEmpty()) {
            BlockPos pos = queue.removeFirst();
            BlockState state = wood.get(pos);
            BranchBlock branch = (BranchBlock) state.getBlock();
            radius = Math.max(radius, DtIntegration.yieldRadius(state, WoodThickness.radius(state)));
            int[] radii = branch.getConnectionData(level, pos, state).getAllRadii();
            List<BlockPos> neighbors = new ArrayList<>();
            for (Direction direction : Direction.values()) {
                int index = direction.get3DDataValue();
                if (index >= radii.length || radii[index] <= 0) continue;
                BlockPos next = pos.relative(direction);
                if (!level.getChunkSource().hasChunk(next.getX() >> 4, next.getZ() >> 4)) return null;
                BlockState nextState = level.getBlockState(next);
                if (!(nextState.getBlock() instanceof BranchBlock other)
                        || other.getFamily() != selectedBranch.getFamily()) continue;
                neighbors.add(next);
                if (wood.putIfAbsent(next, nextState) == null) queue.add(next);
            }
            links.put(pos, List.copyOf(neighbors));
            if (wood.size() > DtSableConfig.maxBlocks()) return null;
        }
        BlockPos root = TreeHelper.findRootNode(level, cut);
        BlockPos base = null;
        if (root != null && !BlockPos.ZERO.equals(root)) {
            for (Direction direction : Direction.values()) {
                BlockPos next = root.relative(direction);
                if (wood.containsKey(next)) { base = next; break; }
            }
        }
        return new StandingTreeSnapshot(base == null ? null : root.immutable(), base, radius,
                Map.copyOf(wood), Map.copyOf(links));
    }

    public Set<BlockPos> cascade(BlockPos cut) {
        return base == null
                ? TreeTopology.cascade(wood.keySet(), cut, pos -> WoodThickness.radius(wood.get(pos)),
                        pos -> links.getOrDefault(pos, List.of()))
                : TreeTopology.awayFrom(wood.keySet(), cut, base, pos -> links.getOrDefault(pos, List.of()));
    }
}
