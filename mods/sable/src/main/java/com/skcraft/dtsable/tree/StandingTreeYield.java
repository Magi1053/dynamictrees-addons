package com.skcraft.dtsable.tree;

import com.dtteam.dynamictrees.api.network.BranchDestructionData;
import com.dtteam.dynamictrees.block.branch.BranchBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Sub-log credit stays with a standing tree across limb cuts and server reloads. */
public final class StandingTreeYield extends SavedData {
    private static final Factory<StandingTreeYield> FACTORY =
            new Factory<>(StandingTreeYield::new, StandingTreeYield::load, null);
    private static final Map<BranchDestructionData, StandingTreeSnapshot> SNAPSHOTS = new WeakHashMap<>();
    private record Credit(int baseRadius, String family, Map<Integer, Integer> remainder) {}
    private final Map<BlockPos, Credit> roots = new HashMap<>();

    private static StandingTreeYield get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "dtsable_standing_wood");
    }

    public static void remember(BranchDestructionData data, StandingTreeSnapshot snapshot) {
        if (data != null && snapshot != null) SNAPSHOTS.put(data, snapshot);
    }

    public static StandingTreeSnapshot snapshot(BranchDestructionData data) { return SNAPSHOTS.get(data); }

    private static String family(StandingTreeSnapshot snapshot) {
        var state = snapshot.wood().values().iterator().next();
        return ((BranchBlock) state.getBlock())
                .getFamily().getRegistryName().toString();
    }

    private static Credit credit(ServerLevel level, StandingTreeSnapshot snapshot) {
        if (snapshot == null || snapshot.root() == null) return null;
        Credit credit = get(level).roots.get(snapshot.root());
        return credit != null && credit.family().equals(family(snapshot)) ? credit : null;
    }

    public static int baseRadius(ServerLevel level, StandingTreeSnapshot snapshot) {
        Credit credit = credit(level, snapshot);
        return credit == null ? snapshot.baseRadius() : Math.max(credit.baseRadius(), snapshot.baseRadius());
    }

    public static Map<Integer, Integer> remainder(ServerLevel level, StandingTreeSnapshot snapshot) {
        Credit credit = credit(level, snapshot);
        return credit == null ? Map.of() : credit.remainder();
    }

    /** Only called after the cut/body conversion has succeeded. No credit is spent on failed assembly. */
    public static void commit(ServerLevel level, StandingTreeSnapshot snapshot, Map<Integer, Integer> remainder) {
        if (snapshot == null || snapshot.root() == null) return;
        StandingTreeYield saved = get(level);
        if (level.getBlockState(snapshot.base()).getBlock()
                instanceof BranchBlock) {
            saved.roots.put(snapshot.root(), new Credit(baseRadius(level, snapshot), family(snapshot), Map.copyOf(remainder)));
        } else {
            saved.roots.remove(snapshot.root());
        }
        saved.setDirty();
    }

    static StandingTreeYield load(CompoundTag tag, HolderLookup.Provider registries) {
        StandingTreeYield saved = new StandingTreeYield();
        for (Tag element : tag.getList("roots", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            Map<Integer, Integer> remainder = new HashMap<>();
            int[] pairs = entry.getIntArray("credit");
            for (int i = 0; i + 1 < pairs.length; i += 2) {
                if (pairs[i] >= 0 && pairs[i + 1] > 0 && pairs[i + 1] < WoodYield.FULL_LOG_VOLUME)
                    remainder.put(pairs[i], pairs[i + 1]);
            }
            saved.roots.put(BlockPos.of(entry.getLong("root")),
                    new Credit(entry.getInt("radius"), entry.getString("family"), Map.copyOf(remainder)));
        }
        return saved;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        roots.forEach((root, credit) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("root", root.asLong());
            entry.putInt("radius", credit.baseRadius());
            entry.putString("family", credit.family());
            int[] pairs = new int[credit.remainder().size() * 2];
            int i = 0;
            for (var volume : credit.remainder().entrySet()) {
                pairs[i++] = volume.getKey();
                pairs[i++] = volume.getValue();
            }
            entry.putIntArray("credit", pairs);
            entries.add(entry);
        });
        tag.put("roots", entries);
        return tag;
    }
}
