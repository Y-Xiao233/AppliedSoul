package net.yxiao233.appliedsoul.common.me.logic;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.yxiao233.appliedsoul.AppliedSoul;

import java.util.HashMap;
import java.util.Map;

public final class BroadcastOwners extends SavedData {
    private static final Codec<BroadcastOwners> CODEC = Codec.pair(
            BlockPos.CODEC.fieldOf("machine").codec(),
            BlockPos.CODEC.fieldOf("controller").codec()).listOf()
            .fieldOf("connections").codec().xmap(entries -> {
                var data = new BroadcastOwners();
                entries.forEach(pair -> data.owners.put(pair.getFirst(), pair.getSecond()));
                return data;
            }, data -> data.owners.entrySet().stream()
                    .map(entry -> Pair.of(entry.getKey(), entry.getValue())).toList());
    private static final SavedDataType<BroadcastOwners> TYPE = new SavedDataType<>(
            AppliedSoul.makeId("broadcast_owners"), BroadcastOwners::new, CODEC);

    private final Map<BlockPos, BlockPos> owners = new HashMap<>();

    public static BroadcastOwners get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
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
