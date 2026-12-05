package com.skcraft.dtsable.mixin;

import com.dtteam.dynamictrees.block.leaves.DynamicLeavesBlock;
import com.dtteam.dynamictrees.loot.DTLootContextParams;
import com.dtteam.dynamictrees.tree.species.Species;
import com.llamalad7.mixinextras.sugar.Local;
import com.skcraft.dtsable.dt.DtSableConfig;
import com.skcraft.dtsable.tree.FallenTreeRegistry;
import com.skcraft.dtsable.tree.LeafDrops;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = DynamicLeavesBlock.class, remap = false)
public abstract class DynamicLeavesLootMixin {
    @ModifyVariable(method = "getDrops", at = @At("STORE"), ordinal = 0)
    private Species dtsable$resolveLootSpecies(Species species,
                                               @Local(argsOnly = true) LootParams.Builder builder) {
        if (!DtSableConfig.isEnabled() || species.isValid()) return species;
        var family = ((DynamicLeavesBlock) (Object) this).getLeavesProperties().getFamily();
        Vec3 origin = builder.getOptionalParameter(LootContextParams.ORIGIN);
        BlockPos pos = origin == null ? BlockPos.ZERO : BlockPos.containing(origin);
        return FallenTreeRegistry.find(builder.getLevel(), pos)
                .map(body -> body.species()).filter(candidate -> candidate.getFamily() == family)
                .orElse(family.getCommonSpecies());
    }

    @Inject(method = "getDrops", at = @At("RETURN"), cancellable = true)
    private void dtsable$filterLeafSticks(BlockState state, LootParams.Builder builder,
                                       CallbackInfoReturnable<List<ItemStack>> cir) {
        if (!DtSableConfig.isEnabled()) return;
        Species species = builder.getOptionalParameter(DTLootContextParams.SPECIES);
        if (species != null && !species.isValid())
            species = ((DynamicLeavesBlock) (Object) this).getLeavesProperties().getFamily().getCommonSpecies();
        if (species == null) species = Species.NULL_SPECIES;
        cir.setReturnValue(LeafDrops.dynamic(cir.getReturnValue(), species));
    }
}
