package com.aislen.createindustrialdetails.content.block.conveyor;

import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

public final class DiagonalHoodSpaces {
    private static final Map<Direction, List<Set<BlockPos>>> LAYOUTS = layouts();

    private DiagonalHoodSpaces() {}

    public static boolean diagonal(BlockState state) {
        return BeltHoods.supported(state) && state.getValue(BeltBlock.SLOPE) != BeltSlope.HORIZONTAL;
    }

    public static Direction downhill(BlockState state) {
        Direction facing = state.getValue(BeltBlock.HORIZONTAL_FACING);
        return state.getValue(BeltBlock.SLOPE) == BeltSlope.UPWARD ? facing.getOpposite() : facing;
    }

    static boolean available(Level level, Player player, BlockPos parent, BlockState state, int height) {
        Direction downhill = downhill(state);
        for (BlockPos offset : layout(downhill, height)) {
            BlockPos pos = parent.offset(offset);
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.mayInteract(player, pos)) return false;
            var existing = level.getBlockState(pos);
            if (existing.is(ModBlocks.DIAGONAL_HOOD_SPACE.get())) {
                if (existing.getValue(BlockStateProperties.HORIZONTAL_FACING) != downhill) return false;
                for (BlockPos owner : owners(level, pos, parent, downhill)) {
                    int vertical = owner.getY() - parent.getY();
                    if (!owner.equals(parent.relative(downhill, -vertical).above(vertical))) return false;
                }
            } else if (!existing.isAir()) return false;
        }
        return true;
    }

    static boolean reserve(Level level, Player player, BlockPos parent, BlockState state, int height) {
        var original = level.getBlockEntity(parent);
        var marker = ModBlocks.DIAGONAL_HOOD_SPACE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, downhill(state));
        var added = new ArrayList<BlockPos>();
        for (BlockPos offset : layout(downhill(state), height)) {
            BlockPos pos = parent.offset(offset);
            if (level.getBlockState(pos).is(marker.getBlock())) continue;
            if (!level.isEmptyBlock(pos) || CatnipServices.HOOKS.playerPlaceSingleBlock(player, level, pos, marker)
                    || !level.getBlockState(pos).is(marker.getBlock()) || level.getBlockEntity(parent) != original
                    || !level.getBlockState(parent).is(state.getBlock()) || !diagonal(level.getBlockState(parent))
                    || downhill(level.getBlockState(parent)) != downhill(state)) {
                if (level.getBlockState(pos).is(marker.getBlock())) added.add(pos);
                for (BlockPos rollback : added) removeUnused(level, rollback, null);
                return false;
            }
            added.add(pos);
        }
        return true;
    }

    static void release(Level level, BlockPos parent, BlockState state, int previous, int remaining) {
        var kept = remaining == 0 ? Set.<BlockPos>of() : layout(downhill(state), remaining);
        for (BlockPos offset : layout(downhill(state), previous)) {
            if (kept.contains(offset)) continue;
            removeUnused(level, parent.offset(offset), parent);
        }
    }

    private static void removeUnused(Level level, BlockPos pos, BlockPos excluded) {
        var state = level.getBlockState(pos);
        if (state.is(ModBlocks.DIAGONAL_HOOD_SPACE.get())
                && owners(level, pos, excluded, state.getValue(BlockStateProperties.HORIZONTAL_FACING)).isEmpty())
            level.removeBlock(pos, false);
    }

    private static List<BlockPos> owners(BlockGetter level, BlockPos pos, BlockPos excluded, Direction downhill) {
        var result = new ArrayList<BlockPos>();
        for (BlockPos offset : layout(downhill, 2)) {
            BlockPos parent = pos.subtract(offset);
            if (parent.equals(excluded)) continue;
            BlockState state = level.getBlockState(parent);
            if (!diagonal(state) || downhill(state) != downhill) continue;
            int height = BeltHoods.height(level, parent);
            if (height == 0) continue;
            if (layout(downhill, height).contains(offset)) result.add(parent);
        }
        return result;
    }

    private static Set<BlockPos> layout(Direction downhill, int height) {
        return LAYOUTS.get(downhill).get(height - 1);
    }

    private static Map<Direction, List<Set<BlockPos>>> layouts() {
        var layouts = new EnumMap<Direction, List<Set<BlockPos>>>(Direction.class);
        for (Direction downhill : Direction.Plane.HORIZONTAL)
            layouts.put(downhill, List.of(slice(downhill, 16), slice(downhill, 32)));
        return Map.copyOf(layouts);
    }

    // After the supplied 45-degree X rotation, local height is proportional to y + z
    // and the two ends lie at z - y = +/-16. Keep only the cells intersected by the wall footprint.
    private static Set<BlockPos> slice(Direction downhill, int roof) {
        var cells = new HashSet<BlockPos>();
        double bottom = 16 + Math.sqrt(2) * (11 - 8);
        double top = 16 + Math.sqrt(2) * (roof - 8);
        for (int z = 0; z < 34; z++) {
            for (int cellY = 0; cellY < 3; cellY++) {
                if (z < 16 && cellY == 0) continue;
                double minY = Math.max(cellY * 16, Math.max(bottom - z - 1, z - 16));
                double maxY = Math.min(cellY * 16 + 16, Math.min(top - z, z + 17));
                if (minY < maxY) cells.add(BlockPos.ZERO.relative(downhill, z / 16).above(cellY));
            }
        }
        return Set.copyOf(cells);
    }
}
