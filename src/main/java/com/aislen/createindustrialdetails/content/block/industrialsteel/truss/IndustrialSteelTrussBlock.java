package com.aislen.createindustrialdetails.content.block.industrialsteel.truss;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

public final class IndustrialSteelTrussBlock extends Block implements TrussHousing {
    private static final Direction[] FACES = Direction.values();
    private final TrussMaterial material;

    public IndustrialSteelTrussBlock(Properties properties, TrussMaterial material) {
        super(properties);
        this.material = material;
        registerDefaultState(TrussHousing.defaults(defaultBlockState()));
    }

    @Override
    public TrussMaterial material() {
        return material;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        TrussHousing.addProperties(builder);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WATERLOGGED,
                context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return TrussHousing.water(state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        super.onPlace(state, level, pos, previous, moved);
        if (!previous.is(this)) TrussHousing.scheduleWater(state, level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction face, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        TrussHousing.scheduleWater(state, level, pos);
        return super.updateShape(state, face, neighbour, level, pos, neighbourPos);
    }

    // The full collision box is for movement and targeting. Light can pass through the open steelwork.
    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return TrussHousing.transformBraces(state, state, rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return TrussHousing.transformBraces(state, state, mirror::mirror);
    }

    public static int connectedFaces(BlockGetter level, BlockPos pos) {
        int mask = 0;
        BlockPos.MutableBlockPos neighbour = new BlockPos.MutableBlockPos();
        for (Direction face : FACES) {
            if (TrussHousing.isTruss(level.getBlockState(neighbour.setWithOffset(pos, face)))) mask |= TrussHousing.faceBit(face);
        }
        return mask;
    }

    public static int visibleBraces(int manual, int connected, int infrastructure) {
        return manual & ~connected & ~infrastructure;
    }
}
