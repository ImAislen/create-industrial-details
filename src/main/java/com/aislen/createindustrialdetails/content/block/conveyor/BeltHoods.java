package com.aislen.createindustrialdetails.content.block.conveyor;

import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class BeltHoods {
    private static final VoxelShape STANDARD_Z = hood(11, 16, true);
    private static final VoxelShape STANDARD_X = rotate(11, 16, true);
    private static final VoxelShape LOWER_Z = hood(11, 16, false);
    private static final VoxelShape LOWER_X = rotate(11, 16, false);
    private static final VoxelShape UPPER_Z = hood(0, 16, true);
    private static final VoxelShape UPPER_X = rotate(0, 16, true);
    private static final Map<ShapeKey, VoxelShape> SHAPES = new ConcurrentHashMap<>();
    private static final ThreadLocal<Boolean> NO_RECOVERY = new ThreadLocal<>();

    private BeltHoods() {}

    public static void registerMovementCheck() {
        BlockMovementChecks.registerMovementAllowedCheck((state, level, pos) ->
                state.is(ModBlocks.CONVEYOR_HOOD_EXTENSION.get()) || state.is(ModBlocks.DIAGONAL_HOOD_SPACE.get()) || supported(state) && height(level, pos) != 0
                        ? BlockMovementChecks.CheckResult.FAIL : BlockMovementChecks.CheckResult.PASS);
    }

    public static boolean supported(BlockState state) {
        if (!AllBlocks.BELT.has(state)) return false;
        var slope = state.getValue(BeltBlock.SLOPE);
        return slope == BeltSlope.HORIZONTAL || (slope == BeltSlope.UPWARD || slope == BeltSlope.DOWNWARD)
                && state.getValue(BeltBlock.PART) == BeltPart.MIDDLE;
    }

    public static int height(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BeltHoodAccess hood ? hood.cidHoodHeight() : 0;
    }

    public static void sync(BeltBlockEntity belt, HoodMaterial material, int height) {
        ((BeltHoodAccess) belt).cidSetHood(material, height);
        belt.setChanged();
        belt.sendData();
        refresh(belt);
    }

    public static void refresh(BeltBlockEntity belt) {
        belt.requestModelDataUpdate();
        Level level = belt.getLevel();
        if (level != null) {
            BlockState state = belt.getBlockState();
            level.sendBlockUpdated(belt.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }
    }

    public static Direction.Axis axis(BlockState state) {
        return state.getValue(BeltBlock.HORIZONTAL_FACING).getAxis();
    }

    public static VoxelShape lowerShape(BlockState state, int height) {
        var axis = axis(state);
        return height == 1 ? (axis == Direction.Axis.X ? STANDARD_X : STANDARD_Z)
                : (axis == Direction.Axis.X ? LOWER_X : LOWER_Z);
    }

    static VoxelShape upperShape(Direction.Axis axis) {
        return axis == Direction.Axis.X ? UPPER_X : UPPER_Z;
    }

    public static VoxelShape addShape(VoxelShape base, BlockGetter level, BlockPos pos, BlockState state) {
        int height = supported(state) && !DiagonalHoodSpaces.diagonal(state) ? height(level, pos) : 0;
        if (height == 0) return base;
        return join(base, lowerShape(state, height));
    }

    static VoxelShape join(VoxelShape base, VoxelShape shape) {
        if (base.isEmpty()) return shape;
        if (shape.isEmpty() || base == shape) return base;
        return SHAPES.computeIfAbsent(new ShapeKey(base, shape), key -> Shapes.or(key.base, key.hood));
    }

    public static ItemStack stack(HoodMaterial material, int count) {
        return material == null || count < 1 ? ItemStack.EMPTY : new ItemStack(material.item(), count);
    }

    public static void discard(Level level, BlockPos pos, BlockState state, boolean recover) {
        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof BeltHoodAccess hood)) return;
        int height = hood.cidHoodHeight();
        if (height == 0) return;
        var stack = stack(hood.cidHoodMaterial(), height);
        // Keep the data on the detached BE for the native loot call, which can happen after onRemove.
        if (DiagonalHoodSpaces.diagonal(state)) DiagonalHoodSpaces.release(level, pos, state, height, 0);
        else if (level.getBlockState(pos.above()).is(ModBlocks.CONVEYOR_HOOD_EXTENSION.get())) level.removeBlock(pos.above(), false);
        if (recover && !Boolean.TRUE.equals(NO_RECOVERY.get())) Block.popResource(level, pos, stack);
    }

    public static <T> T withoutRecovery(boolean suppress, Supplier<T> action) {
        if (!suppress) return action.get();
        var previous = NO_RECOVERY.get();
        NO_RECOVERY.set(true);
        try {
            return action.get();
        } finally {
            if (previous == null) NO_RECOVERY.remove();
            else NO_RECOVERY.set(previous);
        }
    }

    private static VoxelShape hood(int bottom, int top, boolean roof) {
        var walls = Shapes.or(Block.box(0, bottom, 0, 1, top, 16), Block.box(15, bottom, 0, 16, top, 16));
        return roof ? Shapes.or(walls, Block.box(1, top - 1, 0, 15, top, 16)) : walls;
    }

    private static VoxelShape rotate(int bottom, int top, boolean roof) {
        var walls = Shapes.or(Block.box(0, bottom, 0, 16, top, 1), Block.box(0, bottom, 15, 16, top, 16));
        return roof ? Shapes.or(walls, Block.box(0, top - 1, 1, 16, top, 15)) : walls;
    }

    private record ShapeKey(VoxelShape base, VoxelShape hood) {}
}
