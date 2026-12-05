package com.skcraft.dtsable.tree;

import com.dtteam.dynamictrees.block.branch.BranchBlock;
import com.dtteam.dynamictrees.entity.FallingTreeEntity;
import com.dtteam.dynamictrees.tree.TreeHelper;
import com.dtteam.dynamictrees.tree.species.Species;
import com.mojang.authlib.GameProfile;
import com.skcraft.dtsable.DtSable;
import com.skcraft.dtsable.compat.StandingTreeVolume;
import com.skcraft.dtsable.dt.DtIntegration;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelObserver;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Real world blocks, server game-mode chopping, Sable physics, and collected ItemEntities. */
@GameTestHolder("dtsable")
@PrefixGameTestTemplate(false)
public final class WoodYieldGameTest {
    @GameTest(template = "wood_yield", timeoutTicks = 16_000)
    public static void branchesInwardMatchBaseFelling(GameTestHelper helper) {
        new Trial(helper).start();
    }

    private static final class Trial {
        private static final String CODE = "JOJOOOJx+XfbPyy9xPvj+b0np9uZ9p+beePz98MP0yOJXU8xOPnkj9WJvWWJXWXvtv";
        private final GameTestHelper helper;
        private final ServerLevel level;
        private final ServerSubLevelContainer container;
        private final ServerPlayer player;
        private final BlockPos origin;
        private final BlockPos base;
        private final Set<UUID> bodies = new HashSet<>();
        private final Map<BlockPos, BlockState> fixture = new LinkedHashMap<>();
        private final Map<BlockPos, CompoundTag> tiles = new HashMap<>();
        private final String[] speciesNames = {"oak", "birch", "birch", "mega_spruce"};
        private final String[] fixtureNames = {"oak", "birch", "birch-radius6", "mega_spruce"};
        private final String[] orderNames = {"base", "tips-forward", "tips-reverse", "limbs", "limbs-reload"};
        private final int[] results = new int[orderNames.length];
        private final Set<UUID> recovered = new HashSet<>();
        private int specimen;
        private int order;
        private int logs;
        private int standingCuts;
        private int fallenCuts;
        private int conversions;
        private int expected;
        private int originalNodes;
        private int originalRadius;
        private int delay;
        private int drain;
        private int beforeCut;
        private int preview;
        private int previewChecks;
        private int firstRadius;
        private int reloads;
        private int savedRandomTicks;
        private BlockPos pending;
        private boolean active = true;

        Trial(GameTestHelper helper) {
            this.helper = helper;
            level = helper.getLevel();
            container = SubLevelContainer.getContainer(level);
            origin = helper.absolutePos(BlockPos.ZERO);
            base = helper.absolutePos(new BlockPos(20, 3, 12));
            player = FakePlayerFactory.get(level,
                    new GameProfile(UUID.fromString("c49dcda2-98bd-4dcf-aea6-2c96f429ae87"), "WoodYieldTest"));
            player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        }

        void start() {
            helper.assertTrue(container != null, "Sable container missing; this test requires real physics");
            savedRandomTicks = level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING);
            level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(0, level.getServer());
            container.addObserver(new SubLevelObserver() {
                @Override public void onSubLevelAdded(SubLevel added) {
                    if (!active || !(added instanceof ServerSubLevel server)) return;
                    bodies.add(server.getUniqueId());
                    container.addForceLoadTicket(server, SubLevelLoadingTicketType.COMMAND_FORCED, Unit.INSTANCE);
                    conversions++;
                }
            });
            generate();
            begin();
            helper.onEachTick(this::tick);
        }

        void generate() {
            clear();
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(1, 1, 1), origin.offset(38, 1, 23)))
                level.setBlock(pos, Blocks.BEDROCK.defaultBlockState(), 2);
            level.setBlock(base.below(), Blocks.DIRT.defaultBlockState(), 3);
            String command = "dt settree " + base.getX() + " " + (base.getY() - 1) + " " + base.getZ()
                    + " dynamictrees:" + speciesNames[specimen] + " " + CODE + " 0 15";
            level.getServer().getCommands().performPrefixedCommand(
                    level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(), command);
            var snapshot = StandingTreeSnapshot.capture(level, base);
            helper.assertTrue(snapshot != null && snapshot.root() != null, "Generated tree has no rooted network");
            if (specimen == 2) {
                // A controlled thin-species fixture, with the same topology and a radius-6 trunk.
                var originalWood = snapshot.wood();
                DtIntegration.mutateWithoutNetworkDestroy(() -> {
                    for (var entry : originalWood.entrySet()) {
                        BranchBlock branch = (BranchBlock) entry.getValue().getBlock();
                        level.setBlock(entry.getKey(), branch.getStateForRadius(Math.min(6, branch.getRadius(entry.getValue()))), 2);
                    }
                });
                snapshot = StandingTreeSnapshot.capture(level, base);
            }
            originalNodes = snapshot.wood().size();
            originalRadius = snapshot.baseRadius();
            helper.assertTrue(originalNodes > 32, "Fixture lacks enough branches: " + originalNodes);
            if (specimen == 2) helper.assertTrue(originalRadius == 6, "Thin birch fixture has wrong base radius");
            if (specimen == 3) helper.assertTrue(originalRadius > 8, "Mega fixture has no thick trunk");
            Map<Integer, Integer> volume = new HashMap<>();
            Species species = TreeHelper.getExactSpecies(level, base);
            int unit = Math.clamp(originalRadius, 4, 8);
            for (var state : snapshot.wood().values()) {
                int radius = DtIntegration.yieldRadius(state, DtIntegration.radius(state));
                if (radius < WoodThickness.THRESHOLD) continue; // Twigs yield sticks, never log credit.
                int raw = (int) Math.round(4_096.0 * radius * radius / (unit * unit));
                int scaled = (int) Math.round(raw * DtIntegration.lootVolumeScale(species));
                volume.merge(DtIntegration.branchIndex(state), scaled, Integer::sum);
            }
            expected = volume.values().stream().mapToInt(v -> v / 4_096).sum();
            fixture.clear();
            tiles.clear();
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(1, 2, 1), origin.offset(38, 24, 23))) {
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) continue;
                fixture.put(pos.immutable(), state);
                var tile = level.getBlockEntity(pos);
                if (tile != null) tiles.put(pos.immutable(), tile.saveWithFullMetadata(level.registryAccess()));
            }
        }

        void clear() {
            DtIntegration.mutateWithoutNetworkDestroy(() -> {
                for (BlockPos pos : BlockPos.betweenClosed(origin.offset(1, 2, 1), origin.offset(38, 24, 23)))
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            });
        }

        void begin() {
            bodies.clear();
            logs = standingCuts = fallenCuts = conversions = previewChecks = reloads = 0;
            recovered.clear();
            pending = null;
            drain = 0;
            delay = 4;
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_AXE));
            if (order > 0) {
                clear();
                DtIntegration.mutateWithoutNetworkDestroy(() -> fixture.forEach((pos, state) -> level.setBlock(pos, state, 2)));
                tiles.forEach((pos, nbt) -> {
                    var tile = level.getBlockEntity(pos);
                    if (tile != null) tile.loadWithComponents(nbt, level.registryAccess());
                });
                var restored = StandingTreeSnapshot.capture(level, base);
                helper.assertTrue(restored != null && restored.wood().size() == originalNodes
                        && restored.baseRadius() == originalRadius, "Restored tree differs from the base-cut control");
                for (var entry : fixture.entrySet()) helper.assertTrue(level.getBlockState(entry.getKey()) == entry.getValue(),
                        "Restored fixture differs at " + entry.getKey());
            }
        }

        void tick() {
            if (!active) return;
            try {
                collect();
                for (var entity : level.getAllEntities()) helper.assertTrue(!(entity instanceof FallingTreeEntity),
                        "Unexpected native DT falling entity; conversion was bypassed");
                if (delay-- > 0) return;
                if (pending != null && level.getBlockState(pending).getBlock() instanceof BranchBlock)
                    helper.fail("Completed standing chop left its block in place: " + pending);
                List<FallenTreeBody> live = FallenTreeRegistry.all().stream()
                        .filter(body -> bodies.contains(body.id()) && !body.wood().isEmpty()).toList();
                if (!live.isEmpty()) {
                    FallenTreeBody body = live.getFirst();
                    if (order == 4 && recovered.add(body.id())) {
                        // Force recovery from actual Sable user data rather than retaining the runtime cache.
                        BlockPos owned = body.wood().iterator().next();
                        FallenTreeRegistry.forget(body.id());
                        body = FallenTreeRegistry.find(level, owned).orElseThrow();
                        reloads++;
                    }
                    BlockPos pos = chooseFallen(body);
                    helper.assertTrue(player.gameMode.destroyBlock(pos), "Game-mode chop failed on fallen wood " + pos);
                    fallenCuts++;
                    delay = 2;
                    return;
                }
                if (pending != null) {
                    helper.assertTrue(logs - beforeCut == preview, "Standing Jade volume disagrees with actual drops: preview="
                            + preview + " actual=" + (logs - beforeCut) + " cut=" + pending);
                    if (standingCuts == 1 && (order == 1 || order == 2)) {
                        helper.assertTrue(firstRadius == 1, "Tip control did not start with a radius-1 twig");
                        helper.assertTrue(logs == 0, "The first tiny twig created " + logs + " logs");
                        DtSable.LOGGER.info("[wood-yield] first-tip fixture={} order={} radius={} collectedLogs={}",
                                fixtureNames[specimen], orderNames[order], firstRadius, logs);
                    }
                    previewChecks++;
                    pending = null;
                    if (order == 4) reloadStandingCredit();
                }
                var standing = StandingTreeSnapshot.capture(level, base);
                if (standing == null) {
                    if (drain++ < 5) return;
                    finish();
                    return;
                }
                pending = order == 0 ? base : chooseStanding(standing);
                beforeCut = logs;
                Species species = TreeHelper.getExactSpecies(level, pending);
                var hint = StandingTreeVolume.cascade(level, pending, species);
                helper.assertTrue(hint != null, "Missing standing Jade volume");
                preview = java.util.Arrays.stream(hint.getRawVolumesArray()).map(v -> v / 4_096).sum();
                if (standingCuts == 0) firstRadius = DtIntegration.radius(level.getBlockState(pending));
                player.moveTo(pending.getX() + 3.5, pending.getY() + 1.5, pending.getZ() + 3.5, 0, 0);
                // The normal DT player break schedules FutureBreak and intentionally returns false.
                player.gameMode.destroyBlock(pending);
                standingCuts++;
                delay = order == 0 ? 80 : 4;
            } catch (RuntimeException | AssertionError failure) {
                cleanup();
                throw failure;
            }
        }

        void reloadStandingCredit() {
            var storage = level.getDataStorage();
            var factory = new SavedData.Factory<>(StandingTreeYield::new, StandingTreeYield::load, null);
            var saved = storage.computeIfAbsent(factory, "dtsable_standing_wood");
            CompoundTag tag = saved.save(new CompoundTag(), level.registryAccess());
            var loaded = StandingTreeYield.load(tag, level.registryAccess());
            helper.assertTrue(tag.equals(loaded.save(new CompoundTag(), level.registryAccess())), "Root credit changed after save/load");
            storage.set("dtsable_standing_wood", loaded);
            reloads++;
        }

        BlockPos chooseFallen(FallenTreeBody body) {
            // Cut junctions early to exercise real body splitting, then finish every resulting piece.
            return body.wood().stream().max(Comparator.comparingInt(pos -> {
                int neighbors = 0;
                for (Direction direction : Direction.values()) if (body.wood().contains(pos.relative(direction))) neighbors++;
                return neighbors * 32 + DtIntegration.radius(level.getBlockState(pos));
            })).orElseThrow();
        }

        BlockPos chooseStanding(StandingTreeSnapshot tree) {
            Map<BlockPos, Integer> distances = new HashMap<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            distances.put(base, 0);
            queue.add(base);
            while (!queue.isEmpty()) {
                BlockPos pos = queue.removeFirst();
                for (BlockPos next : tree.links().getOrDefault(pos, List.of()))
                    if (distances.putIfAbsent(next, distances.get(pos) + 1) == null) queue.add(next);
            }
            // The second inward run reverses tie order, exercising a different order among equal-depth tips.
            Comparator<BlockPos> tie = Comparator.comparingLong(BlockPos::asLong);
            if (order == 2) tie = tie.reversed();
            // Limb runs leave several distal blocks attached to each cut, exercising conversion
            // and harvested body budgets while the rest of the original tree stays rooted.
            var choices = distances.keySet().stream();
            if (order >= 3) {
                var limbs = distances.keySet().stream().filter(pos -> !pos.equals(base)
                        && tree.cascade(pos).size() >= 4).toList();
                if (!limbs.isEmpty()) choices = limbs.stream();
            }
            return choices.max(Comparator.<BlockPos>comparingInt(distances::get).thenComparing(tie))
                    .orElseThrow();
        }

        void collect() {
            List<ItemEntity> items = new ArrayList<>();
            for (var entity : level.getAllEntities()) if (entity instanceof ItemEntity item && item.isAlive()) items.add(item);
            for (ItemEntity item : items) {
                if (item.getItem().is(ItemTags.LOGS)) logs += item.getItem().getCount();
                item.discard(); // Collect real spawned items once, before merging or despawning.
            }
        }

        void finish() {
            results[order] = logs;
            DtSable.LOGGER.info("[wood-yield] fixture={} order={} nodes={} baseRadius={} expected={} collectedLogs={} standingCuts={} fallenCuts={} bodies={} jadeChecks={} reloads={}",
                    fixtureNames[specimen], orderNames[order], originalNodes, originalRadius,
                    expected, logs, standingCuts, fallenCuts, conversions, previewChecks, reloads);
            helper.assertTrue(logs == expected, "Wrong total for " + speciesNames[specimen] + " order=" + order
                    + ": expected " + expected + " logs, collected " + logs);
            if (order == 0) helper.assertTrue(conversions > 0 && fallenCuts > 0, "Base control did not harvest a real Sable body");
            if (order >= 3) helper.assertTrue(conversions > 0 && fallenCuts > 0, "Limb run did not harvest detached wood");
            if (order == 4) helper.assertTrue(reloads > 0, "No saved state was reloaded");
            if (order == orderNames.length - 1) {
                for (int result : results) helper.assertTrue(result == results[0], "Chopping order changed total logs");
                DtSable.LOGGER.info("[wood-yield] PASS fixture={} base={} tipsForward={} tipsReverse={} limbs={} limbsReload={}",
                        fixtureNames[specimen], results[0], results[1], results[2], results[3], results[4]);
                order = 0;
                if (++specimen == speciesNames.length) {
                    cleanup();
                    helper.runAfterDelay(10, helper::succeed); // Drain physical removals before server shutdown.
                    return;
                }
                generate();
            } else order++;
            begin();
        }

        void cleanup() {
            active = false;
            for (UUID id : bodies) {
                ServerSubLevel sub = FallenTreeRegistry.subLevel(level, id);
                if (sub != null) container.removeForceLoadTicket(sub, SubLevelLoadingTicketType.COMMAND_FORCED, Unit.INSTANCE);
            }
            level.getGameRules().getRule(GameRules.RULE_RANDOMTICKING).set(savedRandomTicks, level.getServer());
        }
    }
}
