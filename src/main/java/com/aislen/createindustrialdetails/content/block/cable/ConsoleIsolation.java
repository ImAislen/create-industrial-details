package com.aislen.createindustrialdetails.content.block.cable;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

public final class ConsoleIsolation extends SavedData {
    // Store each edge once, at its west or north endpoint. Either endpoint can address it.
    private final LongSet east = new LongOpenHashSet();
    private final LongSet south = new LongOpenHashSet();

    public static ConsoleIsolation get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(ConsoleIsolation::new, ConsoleIsolation::load),
                "cid_console_isolation");
    }

    public static ConsoleIsolation load(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new ConsoleIsolation();
        for (long pos : tag.getLongArray("East")) data.east.add(pos);
        for (long pos : tag.getLongArray("South")) data.south.add(pos);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("East", east.toLongArray());
        tag.putLongArray("South", south.toLongArray());
        return tag;
    }

    public boolean isIsolated(BlockPos pos, Direction side) {
        return side.getAxis().isHorizontal() && edges(side).contains(origin(pos, side));
    }

    boolean toggle(BlockPos pos, Direction side) {
        long origin = origin(pos, side);
        LongSet edges = edges(side);
        boolean isolated = edges.add(origin);
        if (!isolated) edges.remove(origin);
        setDirty();
        return isolated;
    }

    int clear(BlockPos pos) {
        int changed = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (edges(side).remove(origin(pos, side))) changed |= bit(side);
        }
        if (changed != 0) setDirty();
        return changed;
    }

    public static int bit(Direction side) {
        return 1 << side.get2DDataValue();
    }

    private LongSet edges(Direction side) {
        return side.getAxis() == Direction.Axis.X ? east : south;
    }

    private static long origin(BlockPos pos, Direction side) {
        return side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? pos.asLong() : pos.relative(side).asLong();
    }
}
