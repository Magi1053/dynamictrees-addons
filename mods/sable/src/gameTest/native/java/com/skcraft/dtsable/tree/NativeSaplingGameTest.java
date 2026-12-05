package com.skcraft.dtsable.tree;

import com.dtteam.dynamictrees.block.sapling.DynamicSaplingBlock;
import com.dtteam.dynamictrees.tree.species.Species;
import com.mojang.authlib.GameProfile;
import com.skcraft.dtsable.DtSable;
import com.skcraft.dtsable.compat.CreateTreeHarvest;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.*;

@GameTestHolder("dtsable")
@PrefixGameTestTemplate(false)
public final class NativeSaplingGameTest {
    @GameTest(template="stick_native",timeoutTicks=1000)
    public static void preserveNativeRolls(GameTestHelper h) throws Exception {
        var level=h.getLevel();BlockPos at=h.absolutePos(new BlockPos(15,10,12));
        var player=FakePlayerFactory.get(level,new GameProfile(UUID.fromString("6788c8c0-f7a6-4e2f-84c7-84d9bc30c0db"),"NativeSaplings"));player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);player.moveTo(0,100,0,0,0);
        level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0,level.getServer());
        for(String name:List.of("minecraft:oak_leaves","minecraft:birch_leaves","aether:skyroot_leaves")) {
            var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse(name));h.assertTrue(block instanceof LeavesBlock,"Missing native leaves "+name);
            var sapling=BuiltInRegistries.BLOCK.get(ResourceLocation.parse(name.replace("_leaves","_sapling")));var canonical=DynamicSaplingBlock.SAPLING_REPLACERS.get(sapling);
            h.assertTrue(canonical!=null&&canonical.isValid()&&canonical.hasSeed(),"Missing canonical native sapling mapping "+name);
            DtSable.LOGGER.info("[native-saplings] native={} canonicalSpecies={} seed={}",sapling,canonical.getRegistryName(),canonical.getSeedStack(1));
            var state=block.defaultBlockState();var ench=level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            for(int toolCase=0;toolCase<4;toolCase++) {
                ItemStack tool=new ItemStack(toolCase==2?Items.SHEARS:Items.NETHERITE_AXE);
                if(toolCase==1)tool.enchant(ench.getOrThrow(Enchantments.FORTUNE),3);
                if(toolCase==3)tool.enchant(ench.getOrThrow(Enchantments.SILK_TOUCH),1);
                for(int path=0;path<4;path++) {
                    if(path==0&&toolCase!=0)continue;
                    Map<String,Integer> nativeTotal=new TreeMap<>(),actualTotal=new TreeMap<>();int trials=toolCase==0?2048:128;
                    for(int roll=0;roll<trials;roll++) {
                        level.setBlock(at,state,2);player.setItemSlot(EquipmentSlot.MAINHAND,tool.copy());clear(level);
                        reset(level,state,7000+roll);var raw=raw(level,state,at,player,tool);var expected=translate(raw);add(nativeTotal,raw);
                        reset(level,state,7000+roll);List<ItemStack> actual;
                        if(path==0)actual=Block.getDrops(state,level,at,null);
                        else if(path==1)actual=Block.getDrops(state,level,at,null,player,tool);
                        else if(path==2)actual=state.getDrops(params(level,state,at,player,tool));
                        else {player.gameMode.destroyBlock(at);actual=collect(level);}
                        h.assertTrue(counts(expected).equals(counts(actual)),"Native output changed leaf="+name+" tool="+toolCase+" path="+path+" roll="+roll+" raw="+counts(raw)+" expected="+counts(expected)+" actual="+counts(actual));add(actualTotal,actual);
                    }
                    DtSable.LOGGER.info("[native-saplings] leaf={} tool={} path={} trials={} native={} actual={}",name,toolCase,path,trials,nativeTotal,actualTotal);
                }
            }
        }
        var ordinary=LeafDrops.class.getMethod("ordinary",List.class);
        ItemStack two=new ItemStack(Items.OAK_SAPLING,2);two.set(DataComponents.CUSTOM_NAME,Component.literal("component marker"));
        ItemStack unknown=new ItemStack(Items.WHEAT_SEEDS,3);unknown.set(DataComponents.CUSTOM_NAME,Component.literal("unmapped marker"));
        @SuppressWarnings("unchecked") List<ItemStack> mapped=(List<ItemStack>)ordinary.invoke(null,List.of(two,unknown,new ItemStack(Items.STICK,2),new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("aether:skyroot_stick")),2)));
        h.assertTrue(mapped.size()==2&&mapped.get(0).getCount()==2&&mapped.get(0).is(Species.REGISTRY.get(ResourceLocation.parse("dynamictrees:oak")).getSeedStack(1).getItem())&&mapped.get(0).get(DataComponents.CUSTOM_NAME).equals(two.get(DataComponents.CUSTOM_NAME)),"Mapping lost count/components "+mapped);
        h.assertTrue(ItemStack.isSameItemSameComponents(mapped.get(1),unknown)&&mapped.get(1).getCount()==3,"Unknown item changed");
        @SuppressWarnings("unchecked") List<ItemStack> twice=(List<ItemStack>)ordinary.invoke(null,mapped);
        h.assertTrue(counts(twice).equals(counts(mapped)),"Double mapping changed seed counts");
        var unmapped=BuiltInRegistries.ITEM.stream().map(item->new ItemStack(item,2)).filter(stack->stack.is(ItemTags.SAPLINGS)&&stack.getItem() instanceof BlockItem item&&!DynamicSaplingBlock.SAPLING_REPLACERS.containsKey(item.getBlock())).findFirst();
        if(unmapped.isPresent()) {
            ItemStack nativeSapling=unmapped.get();nativeSapling.set(DataComponents.CUSTOM_NAME,Component.literal("unmapped sapling"));
            @SuppressWarnings("unchecked") List<ItemStack> preserved=(List<ItemStack>)ordinary.invoke(null,List.of(nativeSapling));
            h.assertTrue(preserved.size()==1&&preserved.get(0).getCount()==2&&ItemStack.isSameItemSameComponents(preserved.get(0),nativeSapling),"Unmapped native sapling changed "+preserved);
            DtSable.LOGGER.info("[native-saplings] preservedUnmappedSapling={}",nativeSapling);
        }
        // Deliberately mismatched body species: native skyroot saplings must not become oak seeds.
        Species oak=Species.REGISTRY.get(ResourceLocation.parse("dynamictrees:oak"));var wood=oak.getFamily().getBranch().orElseThrow();
        level.setBlock(at,wood.getStateForRadius(8),2);level.setBlock(at.east(6),Blocks.OAK_LEAVES.defaultBlockState(),2);
        var sub=SubLevelAssemblyHelper.assembleBlocks(level,at,Set.of(at,at.east(6)),BoundingBox3i.from(Set.of(at,at.east(6))).expand(1,1,1));var container=SubLevelContainer.getContainer(level);container.addForceLoadTicket(sub,SubLevelLoadingTicketType.COMMAND_FORCED,Unit.INSTANCE);
        var core=sub.getPlot().getCenterBlock();var leaf=core.east(6);
        for(String name:List.of("minecraft:oak_leaves","aether:skyroot_leaves"))for(int path=0;path<4;path++) {
            BlockState state=BuiltInRegistries.BLOCK.get(ResourceLocation.parse(name)).defaultBlockState();Map<String,Integer> total=new TreeMap<>();
            for(int roll=0;roll<512;roll++) {
                level.setBlock(leaf,state,2);FallenTreeRegistry.register(level,new FallenTreeBody(sub.getUniqueId(),level.dimension(),oak,8,true,Set.of(core),Set.of(leaf),Map.of(),Map.of(),0));player.setItemSlot(EquipmentSlot.MAINHAND,path==2?ItemStack.EMPTY:new ItemStack(Items.NETHERITE_AXE));clear(level);
                reset(level,state,10000+roll);var expected=translate(raw(level,state,leaf,path==2?null:player,player.getMainHandItem()));reset(level,state,10000+roll);
                if(path==0)player.gameMode.destroyBlock(leaf);
                else if(path==1)TreeHarvest.snapFrom(level,leaf);
                else if(path==2)state.randomTick(level,leaf,level.random);
                else CreateTreeHarvest.cut(level,leaf,player.getMainHandItem(),player,(pos,stack)->Block.popResource(level,pos,stack));
                var actual=collect(level);h.assertTrue(counts(actual).equals(counts(expected)),"Managed ordinary rerolled/native mismatch leaf="+name+" path="+path+" roll="+roll+" expected="+counts(expected)+" actual="+counts(actual));add(total,actual);
            }
            DtSable.LOGGER.info("[native-saplings] managedBody=oak leaf={} path={} trials=512 actual={}",name,path,total);
        }
        container.removeForceLoadTicket(sub,SubLevelLoadingTicketType.COMMAND_FORCED,Unit.INSTANCE);container.removeSubLevel(sub,SubLevelRemovalReason.REMOVED);FallenTreeRegistry.forget(sub.getUniqueId());
        int[] drain={20};h.onEachTick(()->{if(--drain[0]==0)h.succeed();});
    }
    private static LootParams.Builder params(ServerLevel level,BlockState state,BlockPos pos,ServerPlayer player,ItemStack tool){return new LootParams.Builder(level).withParameter(LootContextParams.BLOCK_STATE,state).withParameter(LootContextParams.ORIGIN,Vec3.atCenterOf(pos)).withParameter(LootContextParams.TOOL,tool).withOptionalParameter(LootContextParams.THIS_ENTITY,player);}
    private static List<ItemStack> raw(ServerLevel level,BlockState state,BlockPos pos,ServerPlayer player,ItemStack tool){return level.getServer().reloadableRegistries().getLootTable(state.getBlock().getLootTable()).getRandomItems(params(level,state,pos,player,tool).create(LootContextParamSets.BLOCK));}
    private static void reset(ServerLevel level,BlockState state,int seed){level.random.setSeed(seed);level.getRandomSequence(state.getBlock().getLootTable().location()).setSeed(seed);}
    private static List<ItemStack> translate(List<ItemStack> raw){List<ItemStack> result=new ArrayList<>();for(var stack:raw){if(stack.is(Items.STICK)||BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(ResourceLocation.parse("aether:skyroot_stick")))continue;var copy=stack.copy();if(stack.getItem() instanceof BlockItem blockItem){var species=DynamicSaplingBlock.SAPLING_REPLACERS.get(blockItem.getBlock());if(species!=null&&species.isValid()&&species.hasSeed()){copy=species.getSeedStack(stack.getCount());copy.applyComponents(stack.getComponentsPatch());}}result.add(copy);}return result;}
    private static Map<String,Integer> counts(List<ItemStack> stacks){Map<String,Integer> result=new TreeMap<>();add(result,stacks);return result;}
    private static void add(Map<String,Integer> target,List<ItemStack> stacks){for(var s:stacks)if(!s.isEmpty())target.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),s.getCount(),Integer::sum);}
    private static List<ItemStack> collect(ServerLevel level){List<ItemEntity> entities=new ArrayList<>();for(var e:level.getAllEntities())if(e instanceof ItemEntity item&&item.isAlive())entities.add(item);List<ItemStack> result=new ArrayList<>();for(var item:entities){result.add(item.getItem().copy());item.discard();}return result;}
    private static void clear(ServerLevel level){collect(level);}
}
