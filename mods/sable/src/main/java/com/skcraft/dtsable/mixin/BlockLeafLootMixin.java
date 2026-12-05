package com.skcraft.dtsable.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.skcraft.dtsable.dt.DtSableConfig;
import com.skcraft.dtsable.tree.LeafDrops;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** Ordinary leaves inherit this loot method, including player, decay, and direct loot-context calls. */
@Mixin(BlockBehaviour.class)
abstract class BlockLeafLootMixin {
    @ModifyReturnValue(method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/storage/loot/LootParams$Builder;)Ljava/util/List;", at = @At("RETURN"))
    private List<ItemStack> dtsable$replaceNativeSaplings(List<ItemStack> drops,
                                                         @Local(argsOnly = true) BlockState state) {
        if (!DtSableConfig.isEnabled() || !state.is(BlockTags.LEAVES)) return drops;
        return LeafDrops.ordinary(drops);
    }
}
