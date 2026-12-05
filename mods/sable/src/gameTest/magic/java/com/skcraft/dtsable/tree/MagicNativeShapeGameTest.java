package com.skcraft.dtsable.tree;

import com.dtteam.dynamictrees.api.worldgen.LevelContext;
import com.dtteam.dynamictrees.block.branch.BranchBlock;
import com.dtteam.dynamictrees.block.leaves.DynamicLeavesBlock;
import com.dtteam.dynamictrees.block.soil.SoilBlock;
import com.dtteam.dynamictrees.tree.TreeHelper;
import com.dtteam.dynamictrees.tree.species.Species;
import com.dtteam.dynamictrees.worldgen.DynamicTreeGenerationContext;
import com.mojang.authlib.GameProfile;
import com.skcraft.dtsable.DtSable;
import com.skcraft.dtsable.dt.DtIntegration;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.*;

@GameTestHolder("dtsable")
@PrefixGameTestTemplate(false)
public final class MagicNativeShapeGameTest {
    @GameTest(template="stick_native", timeoutTicks=4000)
    public static void naturalMagicAndTwigChancePolicy(GameTestHelper h) {
        var level=h.getLevel(); BlockPos base=h.absolutePos(new BlockPos(20,3,12));
        var player=FakePlayerFactory.get(level,new GameProfile(UUID.fromString("58c4dd60-2515-4ef7-8879-6940f2e5d14c"),"MagicNative"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_AXE));
        Set<BlockPos> occupied=new HashSet<>();
        for(String id:List.of("dtbop:magic_poplar","dtbop:large_magic_poplar")) {
            Species species=Species.REGISTRY.get(ResourceLocation.parse(id));
            h.assertTrue(species.isValid(),"Missing species "+id);
            for(int mode=0;mode<3;mode++) {
                int samples=mode<2?32:8;
                List<Integer> leafCounts=new ArrayList<>();int seeds=0, nativeRolls=0;
                for(int sample=0;sample<samples;sample++) {
                    DtIntegration.mutateWithoutNetworkDestroy(()->occupied.forEach(p->level.setBlock(p,Blocks.AIR.defaultBlockState(),2)));
                    occupied.clear();level.setBlock(base.below(),Blocks.DIRT.defaultBlockState(),3);
                    level.random.setSeed(924700L+sample);
                    if(mode<2) {
                        boolean generated=species.generate(new DynamicTreeGenerationContext(LevelContext.create(level),species,base.below(),base.below().mutable(),level.getBiome(base),Direction.NORTH,mode==0?2:8,false));
                        h.assertTrue(generated,"No own registered JoCode "+id+" radius="+(mode==0?2:8));
                    } else {
                        h.assertTrue(species.transitionToTree(level,base),"Sapling transition failed "+id);
                        for(int pulse=0;pulse<1200;pulse++) {
                            var soil=(SoilBlock)level.getBlockState(base.below()).getBlock();soil.setFertility(level,base.below(),15);
                            species.grow(level,soil,base.below(),15,TreeHelper.getTreePart(level.getBlockState(base)),base,level.random,false);
                        }
                    }
                    int leaves=0, logs=0, twigs=0;
                    for(BlockPos p:BlockPos.betweenClosed(base.offset(-20,-1,-20),base.offset(20,45,20))) {
                        var state=level.getBlockState(p);
                        if(!state.isAir())occupied.add(p.immutable());
                        if(state.getBlock() instanceof BranchBlock){if(DtIntegration.radius(state)<4)twigs++;else logs++;}
                        if(state.getBlock() instanceof DynamicLeavesBlock leaf) {
                            leaves++;
                            for(int repetition=0;repetition<16;repetition++) {
                                nativeRolls++;
                                for(ItemStack stack:leaf.getLeavesProperties().getDrops(level,p,player.getMainHandItem(),species))
                                    if(stack.is(species.getSeedStack(1).getItem()))seeds+=stack.getCount();
                            }
                        }
                    }
                    leafCounts.add(leaves);
                    DtSable.LOGGER.info("[magic-shape] species={} mode={} sample={} leaves={} rigid={} twigs={}",id,mode,sample,leaves,logs,twigs);
                }
                double mean=leafCounts.stream().mapToInt(Integer::intValue).average().orElseThrow();
                double seedsPerCanopy=seeds/(16.0*samples);
                double measuredChance=seeds/(double)nativeRolls;
                h.assertTrue(measuredChance>.007 && measuredChance<.025,"Leaf chance differs from original1in64 species="+id+" chance="+measuredChance);
                DtSable.LOGGER.info("[magic-shape] SUMMARY species={} mode={} n={} min={} max={} meanLeaves={} expectedSeedsAtOriginal1in64={} nativeLeafRolls={} actualSeeds={} seedsPerCanopy={}",id,mode,samples,Collections.min(leafCounts),Collections.max(leafCounts),mean,mean/64,nativeRolls,seeds,seeds/(16.0*samples));
            }
        }
        DtIntegration.mutateWithoutNetworkDestroy(()->occupied.forEach(p->level.setBlock(p,Blocks.AIR.defaultBlockState(),2)));
        Species oak=Species.REGISTRY.get(ResourceLocation.parse("dynamictrees:oak"));
        var branch=oak.getFamily().getBranch().orElseThrow();
        level.setBlock(base,branch.getStateForRadius(8),2);level.setBlock(base.east(),branch.getStateForRadius(1),2);
        var sub=SubLevelAssemblyHelper.assembleBlocks(level,base,Set.of(base,base.east()),BoundingBox3i.from(Set.of(base,base.east())).expand(1,1,1));
        BlockPos core=sub.getPlot().getCenterBlock(), twig=core.east();
        FallenTreeRegistry.register(level,new FallenTreeBody(sub.getUniqueId(),level.dimension(),oak,8,true,Set.of(core,twig),Set.of(),Map.of(),Map.of(),0));
        for(var e:level.getAllEntities())if(e instanceof ItemEntity)e.discard();
        long seed=0;var random=RandomSource.create();do{random.setSeed(++seed);}while(random.nextFloat()<.02F);
        level.random.setSeed(seed);h.assertTrue(player.gameMode.destroyBlock(twig),"Native manual twig failed");
        int sticks=0, extras=0;
        for(var e:level.getAllEntities())if(e instanceof ItemEntity item){if(item.getItem().is(Items.STICK))sticks+=item.getItem().getCount();else extras+=item.getItem().getCount();item.discard();}
        SubLevelContainer.getContainer(level).removeSubLevel(sub,SubLevelRemovalReason.REMOVED);FallenTreeRegistry.forget(sub.getUniqueId());
        DtSable.LOGGER.info("[twig-policy] radius=1 route=nativeGameMode sticks={} otherItems={} expected=0-or-1-stick",sticks,extras);
        h.assertTrue(sticks>=0 && sticks<=1 && extras==0,"Manual radius1 branch must yield at most one stick only; got sticks="+sticks+" extras="+extras);
        h.succeed();
    }
}
