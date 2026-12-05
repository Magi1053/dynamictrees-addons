package com.skcraft.dtsable.mixin;

import com.dtteam.dynamictrees.loot.entry.SeedItemLootPoolEntry;
import com.dtteam.dynamictrees.tree.species.Species;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.skcraft.dtsable.dt.DtSableConfig;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fruiting trees keep their native leaf-table rolls without inheriting the default fruit-only seed veto. */
@Mixin(value = SeedItemLootPoolEntry.class, remap = false)
abstract class SeedItemLootMixin {
    @WrapOperation(method = "createItemStack", at = @At(value = "INVOKE",
            target = "Lcom/dtteam/dynamictrees/tree/species/Species;shouldDropSeeds()Z"))
    private boolean dtsable$allowDefaultFruitLeafSeeds(Species species, Operation<Boolean> original,
                                                       @Local(argsOnly = true) LootContext context) {
        boolean allowed = original.call(species);
        if (allowed || !DtSableConfig.isEnabled()) return allowed;
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        return state != null && state.is(BlockTags.LEAVES) && species.isValid() && species.hasSeed()
                && species.hasFruits() && ((SpeciesSeedDropAccessor) species).dtsable$getSeedDropOverride() == null;
    }
}
