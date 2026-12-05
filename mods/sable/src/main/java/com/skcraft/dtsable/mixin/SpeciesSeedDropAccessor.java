package com.skcraft.dtsable.mixin;

import com.dtteam.dynamictrees.tree.species.Species;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = Species.class, remap = false)
public interface SpeciesSeedDropAccessor {
    @Accessor("dropSeeds")
    Boolean dtsable$getSeedDropOverride();
}
