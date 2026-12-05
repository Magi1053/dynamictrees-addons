package com.skcraft.dtsable.tree;

import com.dtteam.dynamictrees.api.worldgen.LevelContext;
import com.dtteam.dynamictrees.block.leaves.DynamicLeavesBlock;
import com.dtteam.dynamictrees.loot.DTLootContextParams;
import com.dtteam.dynamictrees.loot.DTLootParameterSets;
import com.dtteam.dynamictrees.tree.TreeHelper;
import com.dtteam.dynamictrees.tree.species.Species;
import com.dtteam.dynamictrees.worldgen.DynamicTreeGenerationContext;
import com.mojang.authlib.GameProfile;
import com.skcraft.dtsable.DtSable;
import com.skcraft.dtsable.compat.CreateTreeHarvest;
import com.skcraft.dtsable.dt.DtIntegration;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelObserver;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.*;

@GameTestHolder("dtsable")
@PrefixGameTestTemplate(false)
public final class WholeCanopyYieldGameTest {
    @GameTest(template="stick_native",timeoutTicks=12000)
    public static void actualWholeCanopies(GameTestHelper h){new Trial(h).start();}
    private static final class Trial {
        final GameTestHelper h;final ServerLevel level;final ServerPlayer player;final ServerSubLevelContainer container;
        final BlockPos base;final Set<UUID> bodies=new HashSet<>();final List<BlockPos> standingLeaves=new ArrayList<>();
        Species species;int trial,phase,delay,initialLeaves,initialBranches;boolean active=true;
        Trial(GameTestHelper h){this.h=h;level=h.getLevel();container=SubLevelContainer.getContainer(level);base=h.absolutePos(new BlockPos(22,3,12));player=FakePlayerFactory.get(level,new GameProfile(UUID.fromString("80e309cb-f13b-499d-9269-14c0cabf064f"),"WholeCanopy"));player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);player.moveTo(0,100,0,0,0);}
        void start(){level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0,level.getServer());container.addObserver(new SubLevelObserver(){@Override public void onSubLevelAdded(SubLevel sub){if(active&&sub instanceof ServerSubLevel server){bodies.add(server.getUniqueId());container.addForceLoadTicket(server,SubLevelLoadingTicketType.COMMAND_FORCED,Unit.INSTANCE);}}});h.onEachTick(this::tick);}
        String name(){return trial<5?"dynamictrees:oak":"dtbwg:baobab";}
        String path(){return new String[]{"standing-manual","fallen-manual","fallen-impact","fallen-support-decay","fallen-Create"}[trial%5];}
        void prepare(){cleanup();species=Species.REGISTRY.get(ResourceLocation.parse(name()));h.assertTrue(species.isValid(),"Missing species "+name());level.setBlock(base.below(),Blocks.DIRT.defaultBlockState(),3);level.random.setSeed(71234);
            h.assertTrue(species.generate(new DynamicTreeGenerationContext(LevelContext.create(level),species,base.below(),base.below().mutable(),level.getBiome(base),Direction.NORTH,8,false)),"Native generation failed "+name());
            var tree=StandingTreeSnapshot.capture(level,base);h.assertTrue(tree!=null,"No generated branch network "+name());initialBranches=tree.wood().size();standingLeaves.clear();
            for(BlockPos p:BlockPos.betweenClosed(base.offset(-32,0,-32),base.offset(32,65,32)))if(DtIntegration.isLeaves(level.getBlockState(p)))standingLeaves.add(p.immutable());initialLeaves=standingLeaves.size();
            DtSable.LOGGER.info("[whole-yield] START species={} path={} branches={} leaves={} exactRootSpecies={} hasSeed={} hasFruits={} shouldDropSeeds={} seed={} leafType={} leafProperties={} seasonFactor={}",name(),path(),initialBranches,initialLeaves,TreeHelper.getExactSpecies(level,base).getRegistryName(),species.hasSeed(),species.hasFruits(),species.shouldDropSeeds(),species.getSeedStack(1),species.getLeavesProperties().getClass().getName(),species.getLeavesProperties().getRegistryName(),species.seasonalSeedDropFactor(LevelContext.create(level),base));
            if(trial%5==0)rawRate();
            clearItems();if(trial%5!=0){player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_AXE));player.gameMode.destroyBlock(base);delay=4;}phase=1;
        }
        LootParams params(BlockState state,BlockPos pos,Species contextSpecies){return new LootParams.Builder(level).withParameter(LootContextParams.BLOCK_STATE,state).withParameter(DTLootContextParams.SPECIES,contextSpecies).withParameter(DTLootContextParams.SEASONAL_SEED_DROP_FACTOR,contextSpecies.seasonalSeedDropFactor(LevelContext.create(level),pos)).withParameter(LootContextParams.TOOL,ItemStack.EMPTY).create(DTLootParameterSets.LEAVES);}
        void resetNative(LootTable table,long seed){level.random.setSeed(seed);try{var field=LootTable.class.getDeclaredField("randomSequence");field.setAccessible(true);if(field.get(table) instanceof Optional<?> seq&&seq.orElse(null) instanceof ResourceLocation id)level.getRandomSequence(id).setSeed(seed);}catch(ReflectiveOperationException error){throw new AssertionError(error);}}
        Map<String,Integer> nativeCounts(List<ItemStack> stacks){Map<String,Integer> result=new TreeMap<>();for(var stack:stacks)if(!stack.isEmpty()&&!stack.is(Items.STICK)&&!stack.is(Tags.Items.RODS_WOODEN))result.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),stack.getCount(),Integer::sum);return result;}
        void rawRate(){BlockPos pos=standingLeaves.getFirst();BlockState state=level.getBlockState(pos);var table=species.getLeavesProperties().getLootTable(level.getServer().reloadableRegistries(),species);var params=params(state,pos,species);Map<String,Integer> items=new TreeMap<>();for(int i=0;i<32768;i++)for(ItemStack stack:table.getRandomItems(params))if(!stack.isEmpty())items.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),stack.getCount(),Integer::sum);DtSable.LOGGER.info("[whole-yield] RAW_NATIVE_TABLE species={} rolls=32768 items={}",name(),items);
            for(int i=0;i<2048;i++){resetNative(table,42000+i);var expected=nativeCounts(table.getRandomItems(params));resetNative(table,42000+i);var actual=nativeCounts(species.getLeavesProperties().getDrops(level,pos,ItemStack.EMPTY,species));h.assertTrue(expected.equals(actual),"Dynamic drops changed original native table species="+name()+" roll="+i+" native="+expected+" actual="+actual);}
            DtSable.LOGGER.info("[whole-yield] EXACT_NATIVE_MATCH species={} rolls=2048",name());
            try{var field=Species.class.getDeclaredField("dropSeeds");field.setAccessible(true);Object original=field.get(species);try{field.set(species,Boolean.FALSE);int seeds=0;for(int i=0;i<2048;i++)for(var stack:table.getRandomItems(params))if(stack.is(species.getSeedStack(1).getItem()))seeds+=stack.getCount();h.assertTrue(seeds==0,"Explicit drop_seeds=false was ignored "+name());}finally{field.set(species,original);}}catch(ReflectiveOperationException error){throw new AssertionError(error);}
            int seedsWithoutSpecies=0;for(int i=0;i<256;i++)for(var stack:table.getRandomItems(params(state,pos,Species.NULL_SPECIES)))if(!stack.isEmpty()&&stack.is(species.getSeedStack(1).getItem()))seedsWithoutSpecies+=stack.getCount();h.assertTrue(seedsWithoutSpecies==0,"No-seed/null species gained seeds");
        }
        List<FallenTreeBody> live(){return FallenTreeRegistry.all().stream().filter(body->bodies.contains(body.id())).toList();}
        int bodyLeaves(){return live().stream().mapToInt(body->(int)body.leaves().stream().filter(p->DtIntegration.isLeaves(level.getBlockState(p))).count()).sum();}
        void harvest(){Map<String,Integer> before=census();int directRemoved=0,remainingBefore=bodyLeaves();
            for(var body:live())DtSable.LOGGER.info("[whole-yield] BODY wanted={} actual={} leaves={} hasSeed={} shouldDropSeeds={} seed={} seasonAtPlot={}",name(),body.species().getRegistryName(),body.leaves().size(),body.species().hasSeed(),body.species().shouldDropSeeds(),body.species().getSeedStack(1),body.species().seasonalSeedDropFactor(LevelContext.create(level),body.leaves().isEmpty()?body.wood().iterator().next():body.leaves().iterator().next()));
            if(trial%5==0){for(BlockPos pos:standingLeaves){if(!DtIntegration.isLeaves(level.getBlockState(pos)))continue;player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_AXE));player.gameMode.destroyBlock(pos);if(level.getBlockState(pos).isAir())directRemoved++;}}
            else if(trial%5==3){
                DtIntegration.mutateWithoutNetworkDestroy(()->{for(var body:live())for(BlockPos p:body.wood())level.setBlock(p,Blocks.AIR.defaultBlockState(),2);});
                for(int pass=0;pass<12&&bodyLeaves()>0;pass++)for(var body:live())for(BlockPos pos:List.copyOf(body.leaves())){var state=level.getBlockState(pos);if(state.getBlock() instanceof DynamicLeavesBlock leaf){leaf.updateHydro(level,pos,state,false);if(level.getBlockState(pos).isAir())directRemoved++;}}
                int deferred=bodyLeaves();for(var body:live())for(BlockPos pos:List.copyOf(body.leaves()))if(DtIntegration.isLeaves(level.getBlockState(pos))&&TreeHarvest.snapFrom(level,pos))directRemoved++;
                DtSable.LOGGER.info("[whole-yield] nativeDecayDeferred={} completedByImpact={} species={}",deferred,deferred,name());
            }else for(var body:live())for(BlockPos pos:List.copyOf(body.leaves())){
                if(!DtIntegration.isLeaves(level.getBlockState(pos)))continue;player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_AXE));
                if(trial%5==1)player.gameMode.destroyBlock(pos);else if(trial%5==2)TreeHarvest.snapFrom(level,pos);else CreateTreeHarvest.cut(level,pos,player.getMainHandItem(),player,(p,stack)->Block.popResource(level,p,stack));if(level.getBlockState(pos).isAir())directRemoved++;
            }
            var after=census();var physical=items();for(var item:physical){item.setNoPickUpDelay();item.playerTouch(player);}var picked=census();h.assertTrue(after.equals(picked),"Pickup changed seed/item totals");
            DtSable.LOGGER.info("[whole-yield] RESULT species={} path={} initialLeaves={} initialBranches={} remainingBefore={} directRemoved={} remainingAfter={} preHarvest={} wholeCanopyItems={} inventory={}",name(),path(),initialLeaves,initialBranches,remainingBefore,directRemoved,bodyLeaves(),before,after,inventory());
            int seedCount=after.getOrDefault(BuiltInRegistries.ITEM.getKey(species.getSeedStack(1).getItem()).toString(),0);h.assertTrue(seedCount>0,"Whole-canopy harvest yielded no seeds "+name()+" "+path());
            phase=2;delay=10;
        }
        List<ItemEntity> items(){List<ItemEntity> result=new ArrayList<>();for(var e:level.getAllEntities())if(e instanceof ItemEntity item&&item.isAlive())result.add(item);return result;}
        Map<String,Integer> inventory(){Map<String,Integer> result=new TreeMap<>();for(int slot=0;slot<player.getInventory().getContainerSize();slot++){var s=player.getInventory().getItem(slot);if(!s.isEmpty()&&!s.is(Items.NETHERITE_AXE))result.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),s.getCount(),Integer::sum);}return result;}
        Map<String,Integer> census(){Map<String,Integer> result=inventory();for(var item:items())result.merge(BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).toString(),item.getItem().getCount(),Integer::sum);return result;}
        void clearItems(){for(var item:items())item.discard();player.getInventory().clearContent();player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.NETHERITE_AXE));}
        void cleanup(){for(var body:live()){var sub=FallenTreeRegistry.subLevel(level,body.id());if(sub!=null&&!sub.isRemoved()){container.removeForceLoadTicket(sub,SubLevelLoadingTicketType.COMMAND_FORCED,Unit.INSTANCE);container.removeSubLevel(sub,SubLevelRemovalReason.REMOVED);}FallenTreeRegistry.forget(body.id());}DtIntegration.mutateWithoutNetworkDestroy(()->{for(BlockPos p:BlockPos.betweenClosed(base.offset(-32,-1,-32),base.offset(32,65,32)))if(!level.getBlockState(p).isAir())level.setBlock(p,Blocks.AIR.defaultBlockState(),2);});clearItems();}
        void tick(){if(!active||delay-->0)return;try{if(phase==0)prepare();else if(phase==1)harvest();else {cleanup();trial++;if(trial==10){active=false;h.succeed();return;}phase=0;delay=10;}}catch(RuntimeException|AssertionError e){active=false;cleanup();throw e;}}
    }
}
