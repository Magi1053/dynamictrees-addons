package com.skcraft.dtsable.tree;

import com.dtteam.dynamictrees.block.sapling.DynamicSaplingBlock;
import com.dtteam.dynamictrees.item.Seed;
import com.dtteam.dynamictrees.tree.species.Species;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.List;

/** Preserve native leaf loot and sapling quantities without branch sticks or additional seed rolls. */
public final class LeafDrops {
    private LeafDrops() {}

    public static boolean isSeed(ItemStack stack) {
        return stack.getItem() instanceof Seed || stack.is(ItemTags.SAPLINGS);
    }

    public static boolean isStick(ItemStack stack) {
        return stack.is(Items.STICK) || stack.is(Tags.Items.RODS_WOODEN);
    }

    public static boolean isStick(ItemStack stack, Species species) {
        if (isStick(stack)) return true;
        ItemStack stick = species.getFamily().getStick(1);
        return !stick.isEmpty() && stack.is(stick.getItem());
    }

    /** Keep ordinary leaves' native rolls and extras; only replace registered sapling items. */
    public static List<ItemStack> ordinary(List<ItemStack> nativeDrops) {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : nativeDrops) {
            if (isStick(stack)) continue;
            ItemStack drop = stack;
            if (stack.getItem() instanceof BlockItem item) {
                Species species = DynamicSaplingBlock.SAPLING_REPLACERS.get(item.getBlock());
                if (species != null && species.isValid() && species.hasSeed()) {
                    drop = species.getSeedStack(stack.getCount());
                    drop.applyComponents(stack.getComponentsPatch());
                }
            }
            result.add(drop);
        }
        return result;
    }

    public static List<ItemStack> dynamic(List<ItemStack> nativeDrops, Species species) {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : ordinary(nativeDrops)) {
            if (!isStick(stack, species)) result.add(stack);
        }
        return result;
    }
}
