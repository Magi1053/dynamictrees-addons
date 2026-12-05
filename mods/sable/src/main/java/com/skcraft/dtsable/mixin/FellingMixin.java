package com.skcraft.dtsable.mixin;

import com.dtteam.dynamictrees.block.branch.BranchBlock;
import com.dtteam.dynamictrees.api.network.BranchDestructionData;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.skcraft.dtsable.dt.DtIntegration;
import com.skcraft.dtsable.tree.StandingTreeSnapshot;
import com.skcraft.dtsable.tree.StandingTreeYield;
import dev.ryanhcode.sable.Sable;
import com.dtteam.dynamictrees.systems.nodemapper.NetVolumeNode;
import com.skcraft.dtsable.dt.DtSableConfig;
import com.skcraft.dtsable.dt.FellContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BranchBlock.class, remap = false)
public abstract class FellingMixin {
    @WrapMethod(method = "destroyBranchFromNode")
    private BranchDestructionData dtsable$snapshotStandingTree(Level level, BlockPos pos, Direction direction,
                                                               boolean wholeTree, LivingEntity entity,
                                                               Operation<BranchDestructionData> original) {
        StandingTreeSnapshot snapshot = !level.isClientSide && DtSableConfig.isEnabled()
                && !DtIntegration.isMutatingBody() && Sable.HELPER.getContaining(level, pos) == null
                ? StandingTreeSnapshot.capture(level, pos) : null;
        BranchDestructionData data = original.call(level, pos, direction, wholeTree, entity);
        StandingTreeYield.remember(data, snapshot);
        return data;
    }

    @Inject(method = "futureBreak", at = @At("HEAD"))
    private void dtsable$rememberInitiator(BlockState state, Level level, BlockPos pos,
                                           LivingEntity entity, CallbackInfo ci) {
        FellContext.enter(entity);
    }

    @Inject(method = "futureBreak", at = @At("RETURN"))
    private void dtsable$forgetInitiator(BlockState state, Level level, BlockPos pos,
                                         LivingEntity entity, CallbackInfo ci) {
        FellContext.exit();
    }

    @Inject(method = "damageAxe", at = @At("HEAD"), cancellable = true)
    private void dtsable$oneDamageForConvertedFell(LivingEntity entity, ItemStack tool, int radius,
                                                   NetVolumeNode.Volume volume, boolean blockBreak, CallbackInfo ci) {
        if (DtSableConfig.isEnabled() && FellContext.converted()) ci.cancel();
    }
}
