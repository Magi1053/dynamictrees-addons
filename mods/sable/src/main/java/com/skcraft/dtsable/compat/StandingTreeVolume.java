package com.skcraft.dtsable.compat;

import com.dtteam.dynamictrees.systems.nodemapper.NetVolumeNode;
import com.dtteam.dynamictrees.tree.TreeHelper;
import com.dtteam.dynamictrees.tree.species.Species;
import com.skcraft.dtsable.dt.DtIntegration;
import com.skcraft.dtsable.tree.StandingTreeSnapshot;
import com.skcraft.dtsable.tree.StandingTreeYield;
import com.skcraft.dtsable.tree.WoodBudget;
import com.skcraft.dtsable.tree.WoodThickness;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;

/** Volume beyond the looked-at cut, measured against the full standing tree. */
public final class StandingTreeVolume {
    private StandingTreeVolume() {}

    public static NetVolumeNode.Volume cascade(Level level, BlockPos lookedAt, Species species) {
        BlockPos core = TreeHelper.dereferenceTrunkShell(level, lookedAt);
        StandingTreeSnapshot snapshot = StandingTreeSnapshot.capture(level, core);
        if (snapshot == null) return null;
        int baseRadius = level instanceof ServerLevel server
                ? StandingTreeYield.baseRadius(server, snapshot) : snapshot.baseRadius();
        Map<Integer, Integer> budget = new HashMap<>();
        if (level instanceof ServerLevel server) budget.putAll(StandingTreeYield.remainder(server, snapshot));
        double scale = species == null ? 1.0 : DtIntegration.lootVolumeScale(species);
        for (BlockPos pos : snapshot.cascade(core)) {
            var state = snapshot.wood().get(pos);
            WoodBudget.add(budget, state, WoodThickness.radius(state), baseRadius, scale);
        }
        NetVolumeNode.Volume volume = new NetVolumeNode.Volume();
        budget.forEach((index, amount) -> volume.addVolume(amount, index));
        return volume;
    }
}
