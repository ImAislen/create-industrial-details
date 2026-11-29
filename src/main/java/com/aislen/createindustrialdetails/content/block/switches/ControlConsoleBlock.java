package com.aislen.createindustrialdetails.content.block.switches;

import com.aislen.createindustrialdetails.content.block.cable.CableNetworks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.block.state.properties.EnumProperty;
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
    public static final EnumProperty<StairsShape> SHAPE = BlockStateProperties.STAIRS_SHAPE;

    public ControlConsoleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)
                .setValue(JOIN_LEFT, false).setValue(JOIN_RIGHT, false).setValue(SHAPE, StairsShape.STRAIGHT));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, JOIN_LEFT, JOIN_RIGHT, SHAPE);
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
        StairsShape shape = switch (state.getValue(SHAPE)) {
            case INNER_LEFT -> StairsShape.INNER_RIGHT;
            case INNER_RIGHT -> StairsShape.INNER_LEFT;
            case OUTER_LEFT -> StairsShape.OUTER_RIGHT;
            case OUTER_RIGHT -> StairsShape.OUTER_LEFT;
            case STRAIGHT -> StairsShape.STRAIGHT;
        };
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
                .setValue(SHAPE, shape)
                .setValue(JOIN_LEFT, shape == StairsShape.STRAIGHT ? state.getValue(JOIN_RIGHT) : state.getValue(JOIN_LEFT))
                .setValue(JOIN_RIGHT, shape == StairsShape.STRAIGHT ? state.getValue(JOIN_LEFT) : state.getValue(JOIN_RIGHT));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        return side.getAxis().isHorizontal() ? withJoins(state, level, pos) : state;
    }

    private static BlockState withJoins(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        StairsShape shape = cornerShape(state, level, pos);
        state = state.setValue(SHAPE, shape);
        if (shape != StairsShape.STRAIGHT) {
            // For a corner the flags track the primary and perpendicular arms, respectively.
            Direction other = cornerFacing(state);
            boolean inner = innerCorner(state);
            return withJoin(withJoin(state, level, pos, JOIN_LEFT, inner ? other : other.getOpposite()),
                    level, pos, JOIN_RIGHT, inner ? facing : facing.getOpposite());
        }
        Direction left = facing.getCounterClockWise();
        Direction right = facing.getClockWise();
        return withJoin(withJoin(state, level, pos, JOIN_LEFT, left), level, pos, JOIN_RIGHT, right);
    }

    private static BlockState withJoin(BlockState state, LevelReader level, BlockPos pos,
                                      BooleanProperty property, Direction side) {
        BlockPos adjacent = pos.relative(side);
        return level.hasChunkAt(adjacent) ? state.setValue(property, links(state, level.getBlockState(adjacent), side)) : state;
    }

    private static StairsShape cornerShape(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        for (Direction end : new Direction[]{facing, facing.getOpposite()}) {
            BlockPos endPos = pos.relative(end);
            if (!level.hasChunkAt(endPos)) continue;
            BlockState across = level.getBlockState(endPos);
            if (!across.is(state.getBlock())) continue;
            Direction other = across.getValue(FACING);
            if (other.getAxis() == facing.getAxis()) continue;
            boolean inner = end == facing;
            BlockPos arm = pos.relative(inner ? other : other.getOpposite());
            if (!level.hasChunkAt(arm)) continue;
            BlockState along = level.getBlockState(arm);
            if (!along.is(state.getBlock()) || along.getValue(FACING) != facing) continue;
            boolean left = other == facing.getCounterClockWise();
            if (inner) return left ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
            return left ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
        }
        return StairsShape.STRAIGHT;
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
        var corner = corner(state);
        return corner == null ? geometry(state).mount : corner.mount;
    }

    @Override
    int placementSlot(BlockState state, Vec3 point, Vec3 eye) {
        var corner = corner(state);
        return corner == null ? geometry(state).placementSlot(point, eye) : corner.placementSlot(point, eye);
    }

    @Override
    VoxelShape bodyShape(BlockState state) {
        var corner = corner(state);
        return corner == null ? geometry(state).body(state.getValue(JOIN_LEFT), state.getValue(JOIN_RIGHT)) : corner.body;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return bodyShape(state);
    }

    private ControlConsoleGeometry geometry(BlockState state) {
        return ControlConsoleGeometry.of(state.getValue(FACING));
    }

    private ControlConsoleCorner corner(BlockState state) {
        return ControlConsoleCorner.of(state.getValue(FACING), state.getValue(SHAPE));
    }

    public static Direction cornerFacing(BlockState state) {
        return ControlConsoleCorner.otherFacing(state.getValue(FACING), state.getValue(SHAPE));
    }

    public static boolean innerCorner(BlockState state) {
        return ControlConsoleCorner.isInner(state.getValue(SHAPE));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        var player = context.getPlayer();
        if (player == null || !player.mayBuild()) return InteractionResult.PASS;
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (level.getBlockEntity(pos) instanceof SwitchContainerBlockEntity container
                && container.instance(container.target(hit(context), player)) != null) return InteractionResult.PASS;
        Direction edge = isolationEdge(state, level, pos, context.getClickLocation().subtract(Vec3.atLowerCornerOf(pos)));
        if (edge != null) {
            if (level instanceof ServerLevel server && level.mayInteract(player, pos)
                    && level.mayInteract(player, pos.relative(edge))) {
                boolean isolated = CableNetworks.get(server).toggleConsoleIsolation(pos, edge);
                player.displayClientMessage(Component.translatable(isolated
                        ? "create_industrial_details.control_console.connection.isolated"
                        : "create_industrial_details.control_console.connection.connected"), true);
                IWrenchable.playRotateSound(level, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        BlockState rotated = withJoins(rotate(state, Rotation.CLOCKWISE_90)
                .setValue(JOIN_LEFT, false).setValue(JOIN_RIGHT, false), level, pos);
        if (!level.isUnobstructed(rotated, pos, CollisionContext.empty())) return InteractionResult.PASS;
        if (!level.isClientSide && level.setBlockAndUpdate(pos, rotated)) IWrenchable.playRotateSound(level, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static @org.jetbrains.annotations.Nullable Direction isolationEdge(BlockState state, Level level,
                                                                                BlockPos pos, Vec3 hit) {
        if (hit.y < 0 || hit.y > 7.0 / 16 + 1e-5) return null;
        Direction edge = null;
        double best = 2.0 / 16;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            double distance = switch (side) {
                case NORTH -> hit.z;
                case SOUTH -> 1 - hit.z;
                case WEST -> hit.x;
                case EAST -> 1 - hit.x;
                default -> throw new IllegalStateException("Expected a horizontal console edge");
            };
            if (distance > best || distance < -1e-5) continue;
            BlockPos neighbor = pos.relative(side);
            if (level.hasChunkAt(neighbor) && links(state, level.getBlockState(neighbor), side)) {
                edge = side;
                best = distance;
            }
        }
        return edge;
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
                && (!previous.is(this) || previous.getValue(FACING) != state.getValue(FACING)
                || previous.getValue(SHAPE) != state.getValue(SHAPE))) {
            var cables = CableNetworks.get(server);
            if (previous.is(this) && previous.getValue(FACING) != state.getValue(FACING)) {
                cables.clearConsoleIsolation(pos);
            }
            cables.topologyChanged(pos, previous);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        super.onRemove(state, level, pos, replacement, moving);
        if (!replacement.is(this) && level instanceof ServerLevel server) {
            var cables = CableNetworks.get(server);
            cables.clearConsoleIsolation(pos);
            cables.topologyChanged(pos, state);
        }
    }

    public static boolean links(BlockState state, BlockState adjacent, Direction side) {
        if (!adjacent.is(state.getBlock()) || !side.getAxis().isHorizontal()) return false;
        Direction panel = portFacing(state, side);
        return panel != null && panel == portFacing(adjacent, side.getOpposite());
    }

    private static @org.jetbrains.annotations.Nullable Direction portFacing(BlockState state, Direction side) {
        Direction facing = state.getValue(FACING);
        if (state.getValue(SHAPE) == StairsShape.STRAIGHT) {
            return side.getAxis() == facing.getAxis() ? null : facing;
        }
        Direction other = cornerFacing(state);
        Direction toward = innerCorner(state) ? side : side.getOpposite();
        if (toward == other) return facing;
        return toward == facing ? other : null;
    }
}
