package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.simibubi.create.api.contraption.transformable.TransformableBlock;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

public final class CorrugatedIndustrialSteelBlock extends Block implements IWrenchable, TransformableBlock {
    // Local up points away from the reinforcement strip.
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty CONTINUOUS = BooleanProperty.create("continuous");

    public CorrugatedIndustrialSteelBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP).setValue(CONTINUOUS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CONTINUOUS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = switch (context.getClickedFace().getAxis()) {
            case Y -> Direction.UP;
            case X -> Direction.EAST;
            case Z -> Direction.NORTH;
        };
        var state = defaultBlockState().setValue(FACING, facing);
        var neighbour = context.getLevel().getBlockState(context.getClickedPos().relative(facing.getOpposite()));
        return state.setValue(CONTINUOUS, connects(state, neighbour));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        return direction == state.getValue(FACING).getOpposite()
                ? state.setValue(CONTINUOUS, connects(state, neighbour)) : state;
    }

    private boolean connects(BlockState state, BlockState neighbour) {
        return neighbour.is(this) && neighbour.getValue(FACING) == state.getValue(FACING);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public BlockState transform(BlockState state, StructureTransform transform) {
        if (transform.mirror != null) state = state.mirror(transform.mirror);
        return state.setValue(FACING, transform.rotateFacing(state.getValue(FACING)));
    }
}
