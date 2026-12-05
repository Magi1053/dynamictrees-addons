package com.skcraft.dtsable.tree;

import com.dtteam.dynamictrees.api.network.BranchConnectionData;
import com.dtteam.dynamictrees.api.network.BranchDestructionData;
import com.dtteam.dynamictrees.api.network.Connections;
import com.dtteam.dynamictrees.systems.nodemapper.NetVolumeNode;
import com.dtteam.dynamictrees.tree.species.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Exercises DT's encoded destruction data through the real plan and body-budget allocation. */
class FelledTreePlanTest {
    private static final BlockPos CUT = new BlockPos(10, 80, 10);

    @Test
    void isolatedTwigCutDoesNotDropAGuaranteedLog() {
        var plan = plan("oak", 8, 1);
        assertEquals(1, plan.cutBranch().radius());
        assertTrue(plan.branches().isEmpty());
        var budget = TreeAssembler.allocate(null, plan, List.of());
        assertEquals(Map.of(), budget.pieces().getFirst());
        assertEquals(Map.of(), budget.remainder(), "Twig sticks never create saved log credit");
    }

    @Test
    void smallCoreUsesTheFullStandingBirchUnitInsteadOfTheCutPosition() {
        var plan = plan("birch", 6, 4, 2, 1);
        assertEquals(6, plan.baseRadius());
        assertEquals(2, plan.branches().size());
        var components = TreeAssemblyPartition.partition(
                plan.branches().stream().map(FelledTreePlan.Node::pos).collect(java.util.stream.Collectors.toSet()),
                java.util.Set.of(), pos -> List.of(pos.above(), pos.below()));
        var budget = TreeAssembler.allocate(null, plan, components);
        assertTrue(budget.pieces().stream().allMatch(Map::isEmpty));
        int expected = WoodYield.volumeForRadius(4, 6);
        assertEquals(expected, budget.remainder().values().stream().mapToInt(Integer::intValue).sum());
    }

    @Test
    void aMegaCutPaysFourLogsWithoutAlsoPuttingTheCutInTheBody() {
        var plan = plan("spruce", 16, 16, 8);
        assertEquals(1, plan.branches().size());
        assertNotEquals(plan.cutPos(), plan.branches().getFirst().pos());
        var components = TreeAssemblyPartition.partition(java.util.Set.of(plan.branches().getFirst().pos()),
                java.util.Set.of(), pos -> List.of(pos.above(), pos.below()));
        var budget = TreeAssembler.allocate(null, plan, components);
        assertEquals(4 * 4_096, budget.pieces().getFirst().values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(4_096, budget.pieces().get(1).values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(Map.of(), budget.remainder());
    }

    private static FelledTreePlan plan(String tree, int standingBase, int... radii) {
        Species species = Species.findSpecies(ResourceLocation.fromNamespaceAndPath("dynamictrees", tree));
        assertNotEquals(Species.NULL_SPECIES, species);
        var branch = species.getFamily().getBranch().orElseThrow();
        Map<BlockPos, BranchConnectionData> destroyed = new LinkedHashMap<>();
        for (int i = 0; i < radii.length; i++) {
            BlockState state = branch.getStateForRadius(radii[i]);
            destroyed.put(new BlockPos(0, i, 0), new BranchConnectionData(state, new Connections()));
        }
        var data = new BranchDestructionData(species, destroyed, Map.of(), List.of(), List.of(),
                new NetVolumeNode.Volume(), CUT, CUT, Direction.DOWN, Direction.DOWN, radii.length, null);
        var snapshot = new StandingTreeSnapshot(null, null, standingBase,
                Map.of(CUT, branch.getStateForRadius(radii[0])), Map.of());
        StandingTreeYield.remember(data, snapshot);
        // No live world is needed: all radii/states must come from the pre-destruction snapshot and DT data.
        return FelledTreePlan.create(null, data);
    }
}
