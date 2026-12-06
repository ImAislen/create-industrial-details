package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.simibubi.create.content.equipment.extendoGrip.ExtendoGripItem;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.function.Predicate;

public final class IndustrialSteelSheetBlock extends Block implements IWrenchable {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<Position> POSITION = EnumProperty.create("position", Position.class);
    private static final int PLACEMENT_HELPER = PlacementHelpers.register(new SheetPlacementHelper());
    private static final VoxelShape[][] SHAPES = createShapes();
    private final boolean perforated;

    public IndustrialSteelSheetBlock(Properties properties, boolean perforated) {
        super(properties);
        this.perforated = perforated;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP).setValue(POSITION, Position.NEAR));
    }

    public boolean isPerforated() {
        return perforated;
    }

    public static int depth(BlockState state) {
        return state.getValue(POSITION).minimum(state.getValue(FACING));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POSITION);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).ordinal()][state.getValue(POSITION).ordinal()];
    }

    public static boolean isCoplanar(BlockState state, BlockState other) {
        if (!other.is(state.getBlock())) return false;
        Direction facing = state.getValue(FACING);
        Direction otherFacing = other.getValue(FACING);
        return facing.getAxis() == otherFacing.getAxis()
                && state.getValue(POSITION).minimum(facing) == other.getValue(POSITION).minimum(otherFacing);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction direction) {
        return (direction.getAxis() != state.getValue(FACING).getAxis() && isCoplanar(state, adjacent))
                || SteelSheetPostConnections.between(adjacent, state, direction.getOpposite()) != null;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!(oldState.getBlock() instanceof IndustrialSteelSheetBlock))
            SteelSheetPostConnections.sheetChanged(level, pos, oldState, state);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        SteelSheetPostConnections.sheetChanged(level, pos, state, newState);
        super.onRemove(state, level, pos, newState, movedByPiston);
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
    public BlockState getRotatedBlockState(BlockState state, Direction targetedFace) {
        return state.cycle(POSITION);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof IndustrialSteelRailingItem)
            return IndustrialSteelRailingBlock.tryAssistedPlacement(stack, state, level, pos, player, hand, hit);
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof IndustrialSteelPostBlock)
            return IndustrialSteelPostBlock.tryAssistedPlacement(stack, state, level, pos, player, hand, hit);
        return tryAssistedPlacement(stack, state, level, pos, player, hand, hit);
    }

    static ItemInteractionResult tryAssistedPlacement(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                      Player player, InteractionHand hand, BlockHitResult hit) {
        var helper = PlacementHelpers.get(PLACEMENT_HELPER);
        if (stack.getItem() instanceof BlockItem item && helper.matchesItem(stack)) {
            var offset = helper.getOffset(player, level, state, pos, hit, stack);
            if (offset.isSuccessful()) {
                return offset.placeInWorld(level, item, player, hand, hit);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static VoxelShape[][] createShapes() {
        var shapes = new VoxelShape[Direction.values().length][Position.values().length];
        for (Direction facing : Direction.values()) {
            for (Position position : Position.values()) {
                int min = position.minimum(facing);
                shapes[facing.ordinal()][position.ordinal()] = switch (facing.getAxis()) {
                    case X -> box(min, 0, 0, min + 1, 16, 16);
                    case Y -> box(0, min, 0, 16, min + 1, 16);
                    case Z -> box(0, 0, min, 16, 16, min + 1);
                };
            }
        }
        return shapes;
    }

    public enum Position implements StringRepresentable {
        NEAR("near"),
        PIXEL_1("1"),
        PIXEL_2("2"),
        PIXEL_3("3"),
        PIXEL_4("4"),
        PIXEL_5("5"),
        PIXEL_6("6"),
        PIXEL_7("7"),
        CENTER("center"), // Retain the saved name of the previous midpoint.
        PIXEL_9("9"),
        PIXEL_10("10"),
        PIXEL_11("11"),
        PIXEL_12("12"),
        PIXEL_13("13"),
        PIXEL_14("14"),
        FAR("far");

        private final String name;

        Position(String name) {
            this.name = name;
        }

        int minimum(Direction facing) {
            return facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? ordinal() : 15 - ordinal();
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    private static final class SheetPlacementHelper implements IPlacementHelper {
        @Override
        public Predicate<ItemStack> getItemPredicate() {
            return stack -> stack.getItem() instanceof BlockItem item && item.getBlock() instanceof IndustrialSteelSheetBlock;
        }

        @Override
        public Predicate<BlockState> getStatePredicate() {
            return state -> state.getBlock() instanceof IndustrialSteelSheetBlock
                    || state.getBlock() instanceof IndustrialSteelPostBlock;
        }

        @Override
        public PlacementOffset getOffset(Player player, Level level, BlockState state, BlockPos pos, BlockHitResult hit) {
            if (player == null) return PlacementOffset.fail();
            var stack = matchesItem(player.getMainHandItem()) ? player.getMainHandItem() : player.getOffhandItem();
            return getOffset(player, level, state, pos, hit, stack);
        }

        @Override
        public PlacementOffset getOffset(Player player, Level level, BlockState state, BlockPos pos, BlockHitResult hit,
                                         ItemStack stack) {
            if (!matchesState(state) || !(stack.getItem() instanceof BlockItem item)
                    || !(item.getBlock() instanceof IndustrialSteelSheetBlock) || player == null || player.isShiftKeyDown()
                    || !player.mayBuild() || player.isSpectator()) {
                return PlacementOffset.fail();
            }
            List<Direction> directions;
            if (state.getBlock() instanceof IndustrialSteelPostBlock post) {
                var towardSheet = post.sheetDirectionAt(state, level, pos, hit.getLocation());
                if (towardSheet == null) return PlacementOffset.fail();
                state = SteelSheetPostConnections.neighbour(level, pos.relative(towardSheet));
                if (!(state.getBlock() instanceof IndustrialSteelSheetBlock)) return PlacementOffset.fail();
                directions = List.of(towardSheet.getOpposite());
            } else {
                var normal = state.getValue(FACING).getAxis();
                directions = IPlacementHelper.orderedByDistance(pos, hit.getLocation(), edge -> edge.getAxis() != normal);
            }
            int range = AllConfigs.server().equipment.placementAssistRange.get();
            var reach = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
            if (reach != null && reach.hasModifier(ExtendoGripItem.singleRangeAttributeModifier.id())) range += 4;
            Direction facing = state.getValue(FACING);
            Position position = state.getValue(POSITION);
            for (Direction direction : directions) {
                for (int distance = 1; distance <= range; distance++) {
                    BlockPos target = pos.relative(direction, distance);
                    if (!level.isInWorldBounds(target) || !level.getWorldBorder().isWithinBounds(target) || !level.hasChunkAt(target)) break;
                    BlockState other = level.getBlockState(target);
                    // Flush posts count as aligned even if the sheet needs no visible extension on this side.
                    if (isCoplanar(state, other) || SteelSheetPostConnections.aligns(other, state, direction.getOpposite()))
                        continue;
                    if (!other.canBeReplaced() || !level.mayInteract(player, target)
                            || !player.mayUseItemAt(target, direction, stack)
                            || !level.isUnobstructed(state, target, CollisionContext.of(player))) break;
                    return PlacementOffset.success(target, placed -> placed.setValue(FACING, facing).setValue(POSITION, position))
                            .withGhostState(item.getBlock().defaultBlockState());
                }
            }
            return PlacementOffset.fail();
        }
    }
}
