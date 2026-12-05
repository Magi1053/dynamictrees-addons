package com.skcraft.dtsable.mixin;

import com.dtteam.dynamictrees.block.leaves.LeavesProperties;
import com.dtteam.dynamictrees.tree.species.Species;
import com.skcraft.dtsable.dt.DtSableConfig;
import com.skcraft.dtsable.tree.LeafDrops;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = LeavesProperties.class, remap = false)
public abstract class LeavesPropertiesLootMixin {
    @Inject(method = "getDrops", at = @At("RETURN"), cancellable = true)
    private void dtsable$filterLeafSticks(Level level, BlockPos pos, ItemStack tool, Species species,
                                       CallbackInfoReturnable<List<ItemStack>> cir) {
        if (DtSableConfig.isEnabled() && level instanceof ServerLevel)
            cir.setReturnValue(LeafDrops.dynamic(cir.getReturnValue(), species));
    }
}
