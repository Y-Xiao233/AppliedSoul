package net.yxiao233.appliedsoul.common.me.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

public final class BroadcastOwners extends SavedData {
    private final Map<BlockPos, BlockPos> owners = new HashMap<>();

    public static BroadcastOwners get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new Factory<>(BroadcastOwners::new, BroadcastOwners::load), "appliedsoul_broadcast_owners");
    }

    private static BroadcastOwners load(CompoundTag tag, HolderLookup.Provider registries) {
        var result = new BroadcastOwners();
        long[] pairs = tag.getLongArray("connections");
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            result.owners.put(BlockPos.of(pairs[i]), BlockPos.of(pairs[i + 1]));
        }
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        long[] pairs = new long[owners.size() * 2];
        int i = 0;
        for (var entry : owners.entrySet()) {
            pairs[i++] = entry.getKey().asLong();
            pairs[i++] = entry.getValue().asLong();
        }
        tag.putLongArray("connections", pairs);
        return tag;
    }

    public boolean contains(BlockPos machine) {
        return owners.containsKey(machine);
    }

    public boolean claim(BlockPos machine, BlockPos controller) {
        BlockPos previous = owners.putIfAbsent(machine, controller);
        if (previous == null) setDirty();
        return previous == null || previous.equals(controller);
    }

    public void release(BlockPos machine, BlockPos controller) {
        if (owners.remove(machine, controller)) setDirty();
    }
}
