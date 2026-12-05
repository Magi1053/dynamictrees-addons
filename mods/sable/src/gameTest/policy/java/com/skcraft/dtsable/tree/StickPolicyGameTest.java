package com.skcraft.dtsable.tree;

import com.dtteam.dynamictrees.block.branch.BranchBlock;
import com.dtteam.dynamictrees.block.leaves.DynamicLeavesBlock;
import com.dtteam.dynamictrees.tree.species.Species;
import com.dtteam.dynamictrees.api.worldgen.LevelContext;
import com.dtteam.dynamictrees.loot.DTLootContextParams;
import com.dtteam.dynamictrees.loot.DTLootParameterSets;
import com.mojang.authlib.GameProfile;
import com.skcraft.dtsable.DtSable;
import com.skcraft.dtsable.compat.CreateTreeHarvest;
import com.skcraft.dtsable.dt.DtIntegration;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.*;

/** Policy acceptance through native game mode / DT leaf removal and actual ItemEntities. */
@GameTestHolder("dtsable")
@PrefixGameTestTemplate(false)
public final class StickPolicyGameTest {
    @GameTest(template="stick_native",timeoutTicks=5000)
    public static void nativeTwigRigidAndLeafPolicy(GameTestHelper h) {
        var level=h.getLevel();var container=(ServerSubLevelContainer)SubLevelContainer.getContainer(level);
        var player=FakePlayerFactory.get(level,new GameProfile(UUID.fromString("af816f5c-0beb-48ec-88b5-790ed528da99"),"StickPolicy"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0,level.getServer());
        BlockPos at=h.absolutePos(new BlockPos(18,8,12));
        Species oak=Species.REGISTRY.get(ResourceLocation.parse("dynamictrees:oak"));
        BranchBlock branch=oak.getFamily().getBranch().orElseThrow();
        level.setBlock(at,branch.getStateForRadius(8),2);level.setBlock(at.east(),branch.getStateForRadius(1),2);
        var sub=SubLevelAssemblyHelper.assembleBlocks(level,at,Set.of(at,at.east()),BoundingBox3i.from(Set.of(at,at.east())).expand(1,1,1));
        container.addForceLoadTicket(sub,SubLevelLoadingTicketType.COMMAND_FORCED,Unit.INSTANCE);
        BlockPos core=sub.getPlot().getCenterBlock(), selected=core.east(), leafPos=core.offset(6,-80,0);
        List<String> failures=new ArrayList<>();
        for(int radius=1;radius<=3;radius++)for(boolean manual:List.of(true,false)) {
            int sticks=0;
            for(int trial=0;trial<64;trial++) {
                player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_AXE));
                level.setBlock(selected,branch.getStateForRadius(radius),2);
                FallenTreeRegistry.register(level,new FallenTreeBody(sub.getUniqueId(),level.dimension(),oak,8,true,Set.of(core,selected),Set.of(),Map.of(),Map.of(),0));
                clear(level);level.random.setSeed(18300+trial);
                boolean removed=manual?player.gameMode.destroyBlock(selected):TreeHarvest.snapFrom(level,selected);
                Map<String,Integer> drops=collect(level);int actual=drops.getOrDefault("minecraft:stick",0);sticks+=actual;
                if(!removed || actual<0 || actual>1 || drops.keySet().stream().anyMatch(id->!id.equals("minecraft:stick")))failures.add("twig radius="+radius+" manual="+manual+" trial="+trial+" removed="+removed+" drops="+drops);
            }
            if(sticks<1||sticks>15)failures.add("Twig chance differs from one-in-ten radius="+radius+" manual="+manual+" sticks="+sticks+" trials=64");
            DtSable.LOGGER.info("[stick-policy] twig radius={} manual={} blocks=64 sticks={}",radius,manual,sticks);
        }
        for(int radius=1;radius<=3;radius++) {
            int sticks=0;
            for(int trial=0;trial<64;trial++) {
                player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_AXE));
                level.setBlock(selected,branch.getStateForRadius(radius),2);
                FallenTreeRegistry.register(level,new FallenTreeBody(sub.getUniqueId(),level.dimension(),oak,8,true,Set.of(core,selected),Set.of(),Map.of(),Map.of(),0));
                clear(level);level.random.setSeed(18300+trial);CreateTreeHarvest.cut(level,selected,player.getMainHandItem(),player,(p,stack)->Block.popResource(level,p,stack));
                var drops=collect(level);int actual=drops.getOrDefault("minecraft:stick",0);sticks+=actual;
                if(actual<0||actual>1||drops.keySet().stream().anyMatch(id->!id.equals("minecraft:stick"))||!level.getBlockState(selected).isAir())failures.add("Create twig radius="+radius+" drops="+drops);
            }
            if(sticks<1||sticks>15)failures.add("Create twig chance differs from one-in-ten radius="+radius+" sticks="+sticks+" trials=64");
            DtSable.LOGGER.info("[stick-policy] twig radius={} route=Create blocks=64 sticks={}",radius,sticks);
        }
        for(boolean manual:List.of(true,false)) {
            for(int trial=0;trial<64;trial++) {
                level.setBlock(selected,branch.getStateForRadius(8),2);
                Map<Integer,Integer> budget=Map.of(DtIntegration.branchIndex(level.getBlockState(core)),8192);
                FallenTreeRegistry.register(level,new FallenTreeBody(sub.getUniqueId(),level.dimension(),oak,8,true,Set.of(core,selected),Set.of(),Map.of(),budget,0));
                clear(level);level.random.setSeed(trial);
                if(manual)player.gameMode.destroyBlock(selected);else TreeHarvest.breakAt(level,selected,null,true);
                Map<String,Integer> drops=collect(level);
                if(drops.containsKey("minecraft:stick") || drops.keySet().stream().anyMatch(id->id.contains("seed")||id.contains("sapling")))failures.add("rigid manual="+manual+" drops="+drops);
                if(drops.getOrDefault("minecraft:oak_log",0)!=1)failures.add("rigid full-log entitlement missing manual="+manual+" drops="+drops);
            }
        }
        var stripped=oak.getFamily().getStrippedBranch().orElseThrow().getStateForRadius(3);
        level.setBlock(selected,stripped,2);
        FallenTreeRegistry.register(level,new FallenTreeBody(sub.getUniqueId(),level.dimension(),oak,4,true,Set.of(core,selected),Set.of(),Map.of(),Map.of(DtIntegration.branchIndex(stripped),4096),0));
        clear(level);player.gameMode.destroyBlock(selected);
        var strippedDrops=collect(level);
        if(!strippedDrops.equals(Map.of("minecraft:stripped_oak_log",1)))failures.add("Stripped grown radius4→3 lost log entitlement "+strippedDrops);
        int migrationZeroSeeds=0;
        for(int trial=0;trial<64;trial++) {
            level.setBlock(leafPos,oak.getLeavesProperties().getDynamicLeavesState(),2);
            FallenTreeRegistry.register(level,new FallenTreeBody(sub.getUniqueId(),level.dimension(),oak,8,true,Set.of(core),Set.of(leafPos),Map.of(),Map.of(),5));
            if(trial==0) {
                FallenTreeRegistry.forget(sub.getUniqueId());
                var recovered=FallenTreeRegistry.find(level,leafPos).orElseThrow();
                if(recovered.pendingSeeds()!=0)failures.add("Legacy quota persisted after metadata recovery "+recovered.pendingSeeds());
            }
            clear(level);level.random.setSeed(10000L+trial);player.gameMode.destroyBlock(leafPos);
            var drops=collect(level);int seeds=drops.getOrDefault("dynamictrees:oak_seed",0);
            if(seeds==0)migrationZeroSeeds++;
            if(seeds>1)failures.add("Legacy pending5 forced seed payout "+drops);
        }
        if(migrationZeroSeeds<48)failures.add("Legacy pending5 prevents ordinary zero-seed leaf rolls zeros="+migrationZeroSeeds);
        DtSable.LOGGER.info("[stick-policy] legacy pending5 leaves=64 zeroSeedRolls={}",migrationZeroSeeds);
        var enchantments=level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for(int toolCase=0;toolCase<3;toolCase++) {
            ItemStack tool=new ItemStack(toolCase==0?Items.SHEARS:Items.NETHERITE_AXE);
            if(toolCase==1)tool.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH),1);
            if(toolCase==2)tool.enchant(enchantments.getOrThrow(Enchantments.FORTUNE),3);
            int trials=toolCase==2?2048:128;Map<String,Integer> toolDrops=new TreeMap<>();
            for(int trial=0;trial<trials;trial++) {
                player.setItemSlot(EquipmentSlot.MAINHAND,tool.copy());
                level.setBlock(leafPos,oak.getLeavesProperties().getDynamicLeavesState(),2);
                FallenTreeRegistry.register(level,new FallenTreeBody(sub.getUniqueId(),level.dimension(),oak,8,true,Set.of(core),Set.of(leafPos),Map.of(),Map.of(),0));
                var state=level.getBlockState(leafPos);var nativeTable=oak.getLeavesProperties().getLootTable(level.getServer().reloadableRegistries(),oak);
                resetNativeRandom(level,nativeTable,31000+trial);
                var nativeParams=new LootParams.Builder(level).withParameter(LootContextParams.BLOCK_STATE,state).withParameter(DTLootContextParams.SPECIES,oak).withParameter(DTLootContextParams.SEASONAL_SEED_DROP_FACTOR,oak.seasonalSeedDropFactor(LevelContext.create(level),leafPos)).withParameter(LootContextParams.TOOL,tool).create(DTLootParameterSets.LEAVES);
                Map<String,Integer> expected=new TreeMap<>();for(ItemStack stack:nativeTable.getRandomItems(nativeParams))if(!stack.is(Items.STICK)&&!stack.is(Tags.Items.RODS_WOODEN))expected.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),stack.getCount(),Integer::sum);
                resetNativeRandom(level,nativeTable,31000+trial);clear(level);player.gameMode.destroyBlock(leafPos);
                var actual=collect(level);if(!actual.equals(expected))failures.add("Dynamic leaf native roll changed tool="+toolCase+" trial="+trial+" native="+expected+" actual="+actual);
                actual.forEach((id,n)->toolDrops.merge(id,n,Integer::sum));
            }
            int seeds=toolDrops.getOrDefault("dynamictrees:oak_seed",0);
            if(toolDrops.containsKey("minecraft:stick"))failures.add("Leaf stick leakage withtool case="+toolCase+" "+toolDrops);
            DtSable.LOGGER.info("[stick-policy] leaf toolCase={} trials={} items={}",toolCase,trials,toolDrops);
        }
        for(String speciesId:List.of("dynamictrees:oak","dtspectrum:red")) {
            Species species=Species.REGISTRY.get(ResourceLocation.parse(speciesId));h.assertTrue(species.isValid(),"Missing species "+speciesId);
            var leafState=species.getLeavesProperties().getDynamicLeavesState();
            var leaf=(DynamicLeavesBlock)leafState.getBlock();
            for(int route=0;route<6;route++) {
                Map<String,Integer> totals=new TreeMap<>();
                for(int trial=0;trial<2048;trial++) {
                    player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_AXE));
                    level.setBlock(leafPos,leafState,2);
                    Set<BlockPos> wood=Set.of(core);
                    if(route==4){level.setBlock(selected,branch.getStateForRadius(3),2);wood=Set.of(core,selected);}
                    FallenTreeRegistry.register(level,new FallenTreeBody(sub.getUniqueId(),level.dimension(),species,8,true,wood,Set.of(leafPos),Map.of(),Map.of(),0));
                    clear(level);boolean removed;
                    if(route==0)removed=player.gameMode.destroyBlock(leafPos);
                    else if(route==1)removed=TreeHarvest.snapFrom(level,leafPos);
                    else if(route==2){leaf.updateHydro(level,leafPos,leafState,false);removed=level.getBlockState(leafPos).isAir();}
                    else if(route==3){
                        level.setBlock(leafPos.above(),Blocks.STONE.defaultBlockState(),2);
                        var properties=leaf.getLeavesProperties();int old=properties.getLightRequirement();properties.setLightRequirement(18);
                        removed=leaf.removeIfInvalid(leafState,level,leafPos,level.random);properties.setLightRequirement(old);
                    }else if(route==4)removed=TreeHarvest.snapFrom(level,selected);
                    else {CreateTreeHarvest.cut(level,leafPos,player.getMainHandItem(),player,(p,stack)->Block.popResource(level,p,stack));removed=level.getBlockState(leafPos).isAir();}
                    Map<String,Integer> drops=collect(level);drops.forEach((id,n)->totals.merge(id,n,Integer::sum));
                    if(!removed || !level.getBlockState(leafPos).isAir())failures.add("leaf not removed "+speciesId+" route="+route+" trial="+trial);
                    // Unsupported removal includes one independent twig stick roll.
                    int stickCount=drops.getOrDefault("minecraft:stick",0);
                    if((route!=4 && stickCount!=0)||(route==4 && (stickCount<0||stickCount>1)))failures.add("leaf stick leakage "+speciesId+" route="+route+" drops="+drops);
                }
                if(route==4 && (totals.getOrDefault("minecraft:stick",0)<140||totals.getOrDefault("minecraft:stick",0)>280))failures.add("Unsupported twig chance differs from one-in-ten "+speciesId+" totals="+totals);
                if(speciesId.equals("dtspectrum:red") && totals.keySet().stream().noneMatch(id->id.contains("pigment")))failures.add("Spectrum pigment lost route="+route+" totals="+totals);
                DtSable.LOGGER.info("[stick-policy] leaf species={} route={} blocks=2048 items={}",speciesId,route,totals);
            }
        }
        Species red=Species.REGISTRY.get(ResourceLocation.parse("dtspectrum:red"));
        BlockPos isolated=at.offset(8,0,0);Map<String,Integer> isolatedDrops=new TreeMap<>();
        for(int trial=0;trial<2048;trial++) {
            player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_AXE));
            level.setBlock(isolated,red.getLeavesProperties().getDynamicLeavesState(),2);clear(level);
            h.assertTrue(player.gameMode.destroyBlock(isolated),"Unowned Spectrum leaf mining failed");
            collect(level).forEach((id,n)->isolatedDrops.merge(id,n,Integer::sum));
        }
        if(isolatedDrops.getOrDefault("dtspectrum:red_seed",0)<20 || isolatedDrops.containsKey("minecraft:stick"))failures.add("Isolated native Spectrum leaf seed pool lost or stick leakage "+isolatedDrops);
        if(isolatedDrops.keySet().stream().noneMatch(id->id.contains("pigment")))failures.add("Isolated Spectrum pigment lost "+isolatedDrops);
        DtSable.LOGGER.info("[stick-policy] unowned-isolated-red-leaf nativeGameMode blocks=2048 items={}",isolatedDrops);
        var orphanState=oak.getLeavesProperties().getDynamicLeavesState();var orphanTable=oak.getLeavesProperties().getBlockLootTable(level.getServer().reloadableRegistries(),oak);int orphanSeeds=0;
        for(int roll=0;roll<2048;roll++) {
            level.setBlock(isolated,orphanState,2);
            var nativeParams=new LootParams.Builder(level).withParameter(LootContextParams.BLOCK_STATE,orphanState).withParameter(LootContextParams.ORIGIN,Vec3.atCenterOf(isolated)).withParameter(LootContextParams.TOOL,ItemStack.EMPTY).withParameter(DTLootContextParams.SPECIES,oak).withParameter(DTLootContextParams.SEASONAL_SEED_DROP_FACTOR,oak.seasonalSeedDropFactor(LevelContext.create(level),isolated)).create(DTLootParameterSets.LEAVES_BLOCK);
            resetNativeRandom(level,orphanTable,81000+roll);Map<String,Integer> expected=new TreeMap<>();for(ItemStack stack:orphanTable.getRandomItems(nativeParams))if(!stack.isEmpty()&&!stack.is(Items.STICK)&&!stack.is(Tags.Items.RODS_WOODEN))expected.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),stack.getCount(),Integer::sum);
            resetNativeRandom(level,orphanTable,81000+roll);Map<String,Integer> actual=new TreeMap<>();for(ItemStack stack:Block.getDrops(orphanState,level,isolated,null,player,ItemStack.EMPTY))if(!stack.isEmpty())actual.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),stack.getCount(),Integer::sum);
            if(!actual.equals(expected))failures.add("Orphan oak species/native-table mismatch roll="+roll+" native="+expected+" actual="+actual);orphanSeeds+=actual.getOrDefault("dynamictrees:oak_seed",0);
        }
        if(orphanSeeds==0)failures.add("Orphan oak never resolved native seed species");
        DtSable.LOGGER.info("[stick-policy] orphanOak exactNativeBlockTable rolls=2048 seeds={}",orphanSeeds);
        for(var primitive:List.of(Blocks.OAK_LEAVES,Blocks.BIRCH_LEAVES)) {
            clear(level);player.getInventory().clearContent();
            for(int trial=0;trial<2048;trial++) {
                player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_AXE));
                level.setBlock(isolated,primitive.defaultBlockState(),2);
                h.assertTrue(player.gameMode.destroyBlock(isolated),"Primitive leaf mining rejected");
            }
            List<ItemEntity> physical=new ArrayList<>();Map<String,Integer> primitiveDrops=new TreeMap<>();
            for(var entity:level.getAllEntities())if(entity instanceof ItemEntity item&&item.isAlive()){physical.add(item);primitiveDrops.merge(BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString(),item.getItem().getCount(),Integer::sum);}
            for(ItemEntity item:physical){item.setNoPickUpDelay();item.playerTouch(player);}
            Map<String,Integer> pickedUp=new TreeMap<>();
            for(int slot=0;slot<player.getInventory().getContainerSize();slot++){var stack=player.getInventory().getItem(slot);if(!stack.isEmpty()&&!stack.is(Items.NETHERITE_AXE))pickedUp.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),stack.getCount(),Integer::sum);}
            collect(level).forEach((id,n)->pickedUp.merge(id,n,Integer::sum));
            if(!primitiveDrops.equals(pickedUp))failures.add("Primitive leaf inventory/entity mismatch "+primitiveDrops+" ->"+pickedUp);
            String seed=primitive==Blocks.OAK_LEAVES?"dynamictrees:oak_seed":"dynamictrees:birch_seed";
            String sapling=primitive==Blocks.OAK_LEAVES?"minecraft:oak_sapling":"minecraft:birch_sapling";
            if(primitiveDrops.containsKey("minecraft:stick")||primitiveDrops.containsKey(sapling)||primitiveDrops.getOrDefault(seed,0)<20)failures.add("Primitive leaf sticks, native saplings or lost DT seeds "+primitive+" drops="+primitiveDrops);
            if(primitive==Blocks.OAK_LEAVES&&primitiveDrops.getOrDefault("minecraft:apple",0)==0)failures.add("Primitive oak apples lost "+primitiveDrops);
            DtSable.LOGGER.info("[stick-policy] primitiveLeaf={} nativeGameMode blocks=2048 physicalItems={} inventoryItems={}",primitive,primitiveDrops,pickedUp);
            player.getInventory().clearContent();
            var state=primitive.defaultBlockState();level.setBlock(isolated,state,2);h.assertTrue(state.is(BlockTags.LEAVES),"Primitive fixture lost leaves tag");
            for(int path=0;path<3;path++) {
                int sticks=0;
                for(int roll=0;roll<2048;roll++) {
                    var drops=switch(path) {
                        case 0 -> Block.getDrops(state,level,isolated,null);
                        case 1 -> Block.getDrops(state,level,isolated,null,player,new ItemStack(Items.NETHERITE_AXE));
                        default -> state.getDrops(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,Vec3.atCenterOf(isolated)).withParameter(LootContextParams.TOOL,new ItemStack(Items.NETHERITE_AXE)));
                    };
                    for(ItemStack stack:drops)if(stack.is(Items.STICK))sticks+=stack.getCount();
                }
                if(sticks!=0)failures.add("Primitive leaf filter bypass path="+path+" block="+primitive+" sticks="+sticks);
                DtSable.LOGGER.info("[stick-policy] primitiveLeaf={} getDropsPath={} rolls=2048 sticks={}",primitive,path,sticks);
            }
            for(int toolCase=0;toolCase<2;toolCase++) {
                ItemStack tool=new ItemStack(toolCase==0?Items.SHEARS:Items.NETHERITE_AXE);
                if(toolCase==1)tool.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH),1);
                Map<String,Integer> leafItems=new TreeMap<>();
                for(int trial=0;trial<32;trial++) {
                    player.setItemSlot(EquipmentSlot.MAINHAND,tool.copy());level.setBlock(isolated,primitive.defaultBlockState(),2);clear(level);player.gameMode.destroyBlock(isolated);
                    collect(level).forEach((id,n)->leafItems.merge(id,n,Integer::sum));
                }
                String item=BuiltInRegistries.BLOCK.getKey(primitive).toString();
                if(!leafItems.equals(Map.of(item,32)))failures.add("Primitive shears/SilkTouch leaf items lost "+primitive+" tool="+toolCase+" "+leafItems);
            }
        }
        Map<String,Integer> bushDrops=new TreeMap<>();
        for(int trial=0;trial<128;trial++) {player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_AXE));level.setBlock(isolated,Blocks.DEAD_BUSH.defaultBlockState(),2);clear(level);player.gameMode.destroyBlock(isolated);collect(level).forEach((id,n)->bushDrops.merge(id,n,Integer::sum));}
        if(bushDrops.getOrDefault("minecraft:stick",0)<40)failures.add("Non-leaf dead bush stick drops lost "+bushDrops);
        DtSable.LOGGER.info("[stick-policy] deadBush nativeGameMode blocks=128 items={}",bushDrops);
        container.removeForceLoadTicket(sub,SubLevelLoadingTicketType.COMMAND_FORCED,Unit.INSTANCE);
        container.removeSubLevel(sub,SubLevelRemovalReason.REMOVED);FallenTreeRegistry.forget(sub.getUniqueId());
        class StandingTrial implements Runnable {
            int trial, delay=30, totalSticks;
            boolean finishing, finished;
            @Override public void run() {
                if(finished || delay-->0)return;
                if(finishing){finished=true;h.assertTrue(failures.isEmpty(),"Policy failures="+failures.size()+" examples="+failures.stream().limit(12).toList());h.succeed();return;}
                if(trial>0) {
                    var drops=collect(level);int sticks=drops.getOrDefault("minecraft:stick",0);
                    totalSticks+=sticks;
                    if(sticks<0 || sticks>1 || drops.keySet().stream().anyMatch(id->!id.equals("minecraft:stick")))failures.add("standing twig radius="+(((trial-1)%96)/32+1)+" Create="+(trial>96 && trial<=192)+" bareHand="+(trial>192)+" drops="+drops);
                    if(!level.getBlockState(at.above()).isAir())failures.add("Standing twig yielded loot without actual removal trial="+trial);
                }
                if(trial==288) {
                    if(totalSticks<12||totalSticks>50)failures.add("Standing twig chance differs from one-in-ten sticks="+totalSticks+" trials=288");
                    DtIntegration.mutateWithoutNetworkDestroy(()->{level.setBlock(at,Blocks.AIR.defaultBlockState(),2);level.setBlock(at.above(),Blocks.AIR.defaultBlockState(),2);});
                    DtSable.LOGGER.info("[stick-policy] standing nativeGameMode+Create+bareHand radius1..3 blocks=288 sticks={} failures={}",totalSticks,failures.size());
                    finishing=true;delay=30;return;
                }
                DtIntegration.mutateWithoutNetworkDestroy(()->{
                    level.setBlock(at.below(),Blocks.DIRT.defaultBlockState(),2);oak.placeRootyDirtBlock(level,at.below(),15);
                    level.setBlock(at,branch.getStateForRadius(8),2);level.setBlock(at.above(),branch.getStateForRadius((trial%96)/32+1),2);
                });
                player.setItemSlot(EquipmentSlot.MAINHAND,trial<192?new ItemStack(Items.NETHERITE_AXE):ItemStack.EMPTY);clear(level);
                if(trial<96)h.assertTrue(player.gameMode.destroyBlock(at.above()),"Standing native twig mining rejected");
                else if(trial<192)CreateTreeHarvest.cut(level,at.above(),player.getMainHandItem(),player,(p,stack)->Block.popResource(level,p,stack));
                else player.gameMode.destroyBlock(at.above());
                trial++;delay=3;
            }
        }
        h.onEachTick(new StandingTrial());
    }
    private static Map<String,Integer> collect(net.minecraft.server.level.ServerLevel level) {
        Map<String,Integer> drops=new TreeMap<>();
        List<ItemEntity> snapshot=new ArrayList<>();
        for(var entity:level.getAllEntities())if(entity instanceof ItemEntity item && item.isAlive())snapshot.add(item);
        for(ItemEntity item:snapshot) {
            drops.merge(BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString(),item.getItem().getCount(),Integer::sum);item.discard();
        }
        return drops;
    }
    private static void clear(net.minecraft.server.level.ServerLevel level) { collect(level); }
    private static void resetNativeRandom(net.minecraft.server.level.ServerLevel level,LootTable table,long seed) {
        level.random.setSeed(seed);
        try {
            var field=LootTable.class.getDeclaredField("randomSequence");field.setAccessible(true);
            if(field.get(table) instanceof Optional<?> sequence && sequence.orElse(null) instanceof ResourceLocation id)level.getRandomSequence(id).setSeed(seed);
        }catch(ReflectiveOperationException error){throw new AssertionError("Cannot reset native loot RNG",error);}
    }
}
