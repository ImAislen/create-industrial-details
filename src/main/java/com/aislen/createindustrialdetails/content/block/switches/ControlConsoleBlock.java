package com.aislen.createindustrialdetails.content.block.switches;

import com.aislen.createindustrialdetails.content.block.cable.CableNetworks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

public final class ControlConsoleBlock extends SwitchContainerBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty JOIN_LEFT = BooleanProperty.create("join_left");
    public static final BooleanProperty JOIN_RIGHT = BooleanProperty.create("join_right");

    public ControlConsoleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)
                .setValue(JOIN_LEFT, false).setValue(JOIN_RIGHT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, JOIN_LEFT, JOIN_RIGHT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withJoins(defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()),
                context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) return state;
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
                .setValue(JOIN_LEFT, state.getValue(JOIN_RIGHT))
                .setValue(JOIN_RIGHT, state.getValue(JOIN_LEFT));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        Direction facing = state.getValue(FACING);
        if (side == facing.getCounterClockWise()) return state.setValue(JOIN_LEFT, links(state, neighbor, side));
        if (side == facing.getClockWise()) return state.setValue(JOIN_RIGHT, links(state, neighbor, side));
        return state;
    }

    private static BlockState withJoins(BlockState state, Level level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        Direction left = facing.getCounterClockWise();
        Direction right = facing.getClockWise();
        BlockPos leftPos = pos.relative(left);
        BlockPos rightPos = pos.relative(right);
        if (level.hasChunkAt(leftPos)) state = state.setValue(JOIN_LEFT, links(state, level.getBlockState(leftPos), left));
        if (level.hasChunkAt(rightPos)) state = state.setValue(JOIN_RIGHT, links(state, level.getBlockState(rightPos), right));
        return state;
    }

    static void refreshJoins(ServerLevel level, BlockPos pos, BlockState state) {
        BlockState joined = withJoins(state, level, pos);
        if (joined != state) level.setBlockAndUpdate(pos, joined);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return true;
    }

    @Override
    protected boolean isConsoleMounted() {
        return true;
    }

    @Override
    public SwitchMount mount(BlockState state) {
        return geometry(state).mount;
    }

    @Override
    int placementSlot(BlockState state, Vec3 point, Vec3 eye) {
        return geometry(state).placementSlot(point, eye);
    }

    @Override
    VoxelShape bodyShape(BlockState state) {
        return geometry(state).body(state.getValue(JOIN_LEFT), state.getValue(JOIN_RIGHT));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return bodyShape(state);
    }

    private ControlConsoleGeometry geometry(BlockState state) {
        return ControlConsoleGeometry.of(state.getValue(FACING));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        InteractionResult result = super.onWrenched(state, context);
        if (result.consumesAction() || context.getPlayer() == null || !context.getPlayer().mayBuild()) return result;
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState rotated = withJoins(rotate(state, Rotation.CLOCKWISE_90)
                .setValue(JOIN_LEFT, false).setValue(JOIN_RIGHT, false), level, pos);
        if (!level.isUnobstructed(rotated, pos, CollisionContext.empty())) return InteractionResult.PASS;
        if (!level.isClientSide && level.setBlockAndUpdate(pos, rotated)) IWrenchable.playRotateSound(level, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        var drops = new ArrayList<>(super.getDrops(state, params));
        drops.add(new ItemStack(this));
        return drops;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving) {
        super.onPlace(state, level, pos, previous, moving);
        if (level instanceof ServerLevel server
                && (!previous.is(this) || previous.getValue(FACING) != state.getValue(FACING))) {
            CableNetworks.get(server).topologyChanged(pos, previous);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        super.onRemove(state, level, pos, replacement, moving);
        if (!replacement.is(this) && level instanceof ServerLevel server) {
            CableNetworks.get(server).topologyChanged(pos, state);
        }
    }

    public static boolean links(BlockState state, BlockState adjacent, Direction side) {
        return adjacent.is(state.getBlock()) && side.getAxis().isHorizontal()
                && side.getAxis() != state.getValue(FACING).getAxis()
                && state.getValue(FACING) == adjacent.getValue(FACING);
    }
}
