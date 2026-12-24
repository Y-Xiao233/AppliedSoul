package net.yxiao233.appliedsoul.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

public class CompoundTagHelper {
    public static void writePosListToTag(List<BlockPos> positions, ValueOutput tag, String key) {
        ValueOutput list = tag.child(key);
        list.putInt("pos_list_size", positions.size());
        for (int i = 0; i < positions.size(); i++) {
            BlockPos pos = positions.get(i);
            ValueOutput entry = list.child("pos" + i);
            entry.putInt("x", pos.getX());
            entry.putInt("y", pos.getY());
            entry.putInt("z", pos.getZ());
        }
    }

    public static ArrayList<BlockPos> readPosListFromTag(ValueInput tag, String key) {
        var positions = new ArrayList<BlockPos>();
        ValueInput list = tag.childOrEmpty(key);
        int size = list.getIntOr("pos_list_size", 0);
        for (int i = 0; i < size; i++) {
            var entry = list.child("pos" + i);
            if (entry.isEmpty()) break;
            ValueInput xyz = entry.get();
            positions.add(new BlockPos(xyz.getIntOr("x", 0), xyz.getIntOr("y", 0), xyz.getIntOr("z", 0)));
        }
        return positions;
    }
}
