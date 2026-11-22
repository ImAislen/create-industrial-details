package com.aislen.createindustrialdetails.content.block.pneumatic;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public final class PneumaticSupportBlock extends PneumaticStationBlock {
    public enum Mount implements StringRepresentable {
        FREE(null), DOWN(Direction.DOWN), UP(Direction.UP), NORTH(Direction.NORTH), SOUTH(Direction.SOUTH),
        WEST(Direction.WEST), EAST(Direction.EAST);

        private final Direction backing;

        Mount(Direction backing) { this.backing = backing; }

        static Mount against(Direction direction) {
            return valueOf(direction.name());
        }

        @Override
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    public static final EnumProperty<Mount> MOUNT = EnumProperty.create("mount", Mount.class);

    public PneumaticSupportBlock(Properties properties) {
        super(properties, Kind.SUPPORT);
        registerDefaultState(defaultBlockState().setValue(MOUNT, Mount.FREE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MOUNT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction outward = context.getClickedFace();
        Direction backing = outward.getOpposite();
        var pos = context.getClickedPos().relative(backing);
        var level = context.getLevel();
        if (!level.getBlockState(pos).isFaceSturdy(level, pos, outward)) return super.getStateForPlacement(context);
        var axis = outward.getAxis().isVertical() ? context.getHorizontalDirection().getAxis() : Direction.Axis.Y;
        return defaultBlockState().setValue(MOUNT, Mount.against(backing)).setValue(AXIS, axis);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState rotated = super.rotate(state, rotation);
        Direction backing = state.getValue(MOUNT).backing;
        return backing == null ? rotated : rotated.setValue(MOUNT, Mount.against(rotation.rotate(backing)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction backing = state.getValue(MOUNT).backing;
        return backing == null ? state : state.setValue(MOUNT, Mount.against(mirror.mirror(backing)));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (context.getLevel() instanceof ServerLevel level) {
            var pos = context.getClickedPos();
            var axis = state.getValue(AXIS);
            var positive = Direction.get(Direction.AxisDirection.POSITIVE, axis);
            var network = PneumaticNetwork.get(level);
            if (network.occupied(new PneumaticSpline.Port(pos, positive, Kind.SUPPORT))
                    || network.occupied(new PneumaticSpline.Port(pos, positive.getOpposite(), Kind.SUPPORT))) {
                if (context.getPlayer() != null) context.getPlayer().displayClientMessage(
                        Component.translatable("message.create_industrial_details.pneumatic.support_connected"), true);
                return InteractionResult.SUCCESS;
            }
            Direction backing = state.getValue(MOUNT).backing;
            Direction.Axis next = nextAxis(axis);
            if (backing != null && next == backing.getAxis()) next = nextAxis(next);
            if (level.setBlock(pos, state.setValue(AXIS, next), UPDATE_ALL)) com.simibubi.create.content.equipment.wrench.IWrenchable.playRotateSound(level, pos);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    private static Direction.Axis nextAxis(Direction.Axis axis) {
        return switch (axis) {
            case X -> Direction.Axis.Y;
            case Y -> Direction.Axis.Z;
            case Z -> Direction.Axis.X;
        };
    }
}
