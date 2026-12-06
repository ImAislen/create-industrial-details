package com.aislen.createindustrialdetails.content.block.industrialsteel.truss;

import com.simibubi.create.api.contraption.transformable.TransformableBlock;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import java.util.function.UnaryOperator;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

/** Shared frame state for the empty block and Create's distinct kinetic and fluid hosts. */
public interface TrussHousing extends SimpleWaterloggedBlock, IWrenchable, TransformableBlock {
    int ALL_FACES = 0b111111;

    TrussMaterial material();

    static boolean isTruss(BlockState state) {
        return state.getBlock() instanceof TrussHousing;
    }

    static void addProperties(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(Braces.PROPERTIES).add(WATERLOGGED);
    }

    static BlockState defaults(BlockState state) {
        for (BooleanProperty brace : Braces.PROPERTIES) state = state.setValue(brace, true);
        return state.setValue(WATERLOGGED, false);
    }

    static BlockState copyFrame(BlockState source, BlockState target) {
        for (BooleanProperty brace : Braces.PROPERTIES) target = target.setValue(brace, source.getValue(brace));
        return target.setValue(WATERLOGGED, source.getValue(WATERLOGGED));
    }

    static BlockState transformBraces(BlockState source, BlockState target, UnaryOperator<Direction> transform) {
        for (Direction face : Braces.FACES) {
            target = target.setValue(Braces.PROPERTIES[transform.apply(face).ordinal()],
                    source.getValue(Braces.PROPERTIES[face.ordinal()]));
        }
        return target;
    }

    static int manualBraces(BlockState state) {
        int mask = 0;
        for (Direction face : Braces.FACES) {
            if (state.getValue(Braces.PROPERTIES[face.ordinal()])) mask |= faceBit(face);
        }
        return mask;
    }

    static int faceBit(Direction face) {
        return 1 << face.ordinal();
    }

    static int infrastructureFaces(BlockState state) {
        if (!state.hasProperty(AXIS)) return 0;
        Direction face = Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS));
        return faceBit(face) | faceBit(face.getOpposite());
    }

    static FluidState water(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : Fluids.EMPTY.defaultFluidState();
    }

    static void scheduleWater(BlockState state, LevelAccessor level, BlockPos pos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
    }

    @Override
    default BlockState transform(BlockState state, StructureTransform transform) {
        BlockState target = state.hasProperty(AXIS) ? state.setValue(AXIS, transform.rotateAxis(state.getValue(AXIS))) : state;
        return transformBraces(state, target, face ->
                transform.rotateFacing(transform.mirror == null ? face : transform.mirror.mirror(face)));
    }

    @Override
    default InteractionResult onWrenched(BlockState state, UseOnContext context) {
        var level = context.getLevel();
        if (!level.isClientSide) {
            BlockPos pos = context.getClickedPos();
            level.setBlock(pos, state.cycle(Braces.PROPERTIES[context.getClickedFace().ordinal()]), Block.UPDATE_CLIENTS);
            IWrenchable.playRotateSound(level, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    default InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        return IWrenchable.super.onSneakWrenched(state, context);
    }

    final class Braces {
        private static final Direction[] FACES = Direction.values();
        private static final BooleanProperty[] PROPERTIES = new BooleanProperty[FACES.length];

        static {
            for (Direction face : FACES) PROPERTIES[face.ordinal()] = BooleanProperty.create("brace_" + face.getName());
        }

        private Braces() {}
    }
}
