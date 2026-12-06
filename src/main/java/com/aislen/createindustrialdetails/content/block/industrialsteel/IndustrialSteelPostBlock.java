package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.aislen.createindustrialdetails.content.block.woodenpost.WoodenPostPosition;
import com.simibubi.create.content.equipment.extendoGrip.ExtendoGripItem;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

public final class IndustrialSteelPostBlock extends Block implements SimpleWaterloggedBlock, IWrenchable {
    public static final EnumProperty<WoodenPostPosition> POSITION = EnumProperty.create("position", WoodenPostPosition.class);
    public static final BooleanProperty CONNECTED_ABOVE = BooleanProperty.create("connected_above");
    public static final BooleanProperty CONNECTED_BELOW = BooleanProperty.create("connected_below");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape[][] SHAPES = createShapes();
    private static final int PLACEMENT_HELPER = PlacementHelpers.register(new PostPlacementHelper());

    public IndustrialSteelPostBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(POSITION, WoodenPostPosition.CENTER)
                .setValue(CONNECTED_ABOVE, false).setValue(CONNECTED_BELOW, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POSITION, CONNECTED_ABOVE, CONNECTED_BELOW, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var pos = context.getClickedPos();
        var hit = context.getClickLocation();
        var snap = WoodenPostPosition.nearest(hit.x - pos.getX(), hit.z - pos.getZ());
        return placementState(context.getLevel(), pos, snap);
    }

    private BlockState placementState(Level level, BlockPos pos, WoodenPostPosition snap) {
        return defaultBlockState().setValue(POSITION, snap)
                .setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER)
                .setValue(CONNECTED_ABOVE, aligns(snap, level.getBlockState(pos.above())))
                .setValue(CONNECTED_BELOW, aligns(snap, level.getBlockState(pos.below())));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof IndustrialSteelPostBlock)
            return tryAssistedPlacement(stack, state, level, pos, player, hand, hit);
        return IndustrialSteelSheetBlock.tryAssistedPlacement(stack, state, level, pos, player, hand, hit);
    }

    static ItemInteractionResult tryAssistedPlacement(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                      Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof IndustrialSteelPostBlock) {
            var offset = assistedPlacement(player, level, state, pos, hit, stack);
            if (offset.isSuccessful()) return offset.placeInWorld(level, item, player, hand, hit);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    public static PlacementOffset assistedPlacement(Player player, Level level, BlockState state, BlockPos pos,
                                                     BlockHitResult hit, ItemStack stack) {
        return PlacementHelpers.get(PLACEMENT_HELPER).getOffset(player, level, state, pos, hit, stack);
    }

    private static final class PostPlacementHelper implements IPlacementHelper {
        @Override
        public Predicate<ItemStack> getItemPredicate() {
            return stack -> stack.getItem() instanceof BlockItem item && item.getBlock() instanceof IndustrialSteelPostBlock;
        }

        @Override
        public Predicate<BlockState> getStatePredicate() {
            return state -> state.getBlock() instanceof IndustrialSteelPostBlock
                    || state.getBlock() instanceof IndustrialSteelSheetBlock
                    && state.getValue(IndustrialSteelSheetBlock.FACING).getAxis().isHorizontal();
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
                    || !(item.getBlock() instanceof IndustrialSteelPostBlock post)
                    || player == null || player.isSecondaryUseActive() || !player.mayBuild() || player.isSpectator()) {
                return PlacementOffset.fail();
            }
            boolean fromSheet = state.getBlock() instanceof IndustrialSteelSheetBlock;

            int range = AllConfigs.server().equipment.placementAssistRange.get();
            var reach = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
            if (reach != null && reach.hasModifier(ExtendoGripItem.singleRangeAttributeModifier.id())) range += 4;
            var face = hit.getDirection();
            var runAxis = fromSheet
                    ? state.getValue(IndustrialSteelSheetBlock.FACING).getClockWise().getAxis() : Direction.Axis.Y;
            var directions = face.getAxis() == runAxis ? List.of(face)
                    : IPlacementHelper.orderedByDistanceOnlyAxis(pos, hit.getLocation(), runAxis);
            for (var direction : directions) {
                var snap = fromSheet ? sheetSnap(post, state, direction) : state.getValue(POSITION);
                if (snap == null) continue;
                for (int distance = 1; distance <= range; distance++) {
                    var target = pos.relative(direction, distance);
                    if (!level.isInWorldBounds(target) || !level.getWorldBorder().isWithinBounds(target)
                            || !level.hasChunkAt(target)) break;
                    var other = level.getBlockState(target);
                    if (fromSheet ? IndustrialSteelSheetBlock.isCoplanar(state, other) : aligns(snap, other)) continue;
                    if (!other.canBeReplaced() || !level.mayInteract(player, target)
                            || !player.mayUseItemAt(target, direction, stack)) break;
                    var placed = post.placementState(level, target, snap);
                    if (!level.isUnobstructed(placed, target, CollisionContext.of(player))) break;
                    return PlacementOffset.success(target, ignored -> post.placementState(level, target, snap))
                            .withGhostState(post.defaultBlockState());
                }
            }
            return PlacementOffset.fail();
        }

        @Nullable
        private static WoodenPostPosition sheetSnap(IndustrialSteelPostBlock post, BlockState sheet, Direction along) {
            var towardSheet = along.getOpposite();
            int edge = towardSheet.getAxisDirection().getStep();
            for (var snap : WoodenPostPosition.values()) {
                int lateral = along.getAxis() == Direction.Axis.X ? snap.gridX() : snap.gridZ();
                if (lateral == edge && SteelSheetPostConnections.aligns(post.defaultBlockState().setValue(POSITION, snap),
                        sheet, towardSheet)) return snap;
            }
            return null;
        }
    }

    private static boolean aligns(WoodenPostPosition position, BlockState neighbour) {
        return neighbour.getBlock() instanceof IndustrialSteelPostBlock && neighbour.getValue(POSITION) == position;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                    BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return switch (direction) {
            case UP -> state.setValue(CONNECTED_ABOVE, aligns(state.getValue(POSITION), neighbour));
            case DOWN -> state.setValue(CONNECTED_BELOW, aligns(state.getValue(POSITION), neighbour));
            default -> super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
        };
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SteelSheetPostConnections.postShapes(level, pos, state, baseShape(state)).outline();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SteelSheetPostConnections.postShapes(level, pos, state, baseShape(state)).collision();
    }

    private VoxelShape baseShape(BlockState state) {
        return SHAPES[state.getValue(POSITION).ordinal()][state.getValue(CONNECTED_BELOW) ? 1 : 0];
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return wrenchExtension(state, context, false);
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        var extension = wrenchExtension(state, context, true);
        return extension == InteractionResult.PASS ? IWrenchable.super.onSneakWrenched(state, context) : extension;
    }

    private InteractionResult wrenchExtension(BlockState state, UseOnContext context, boolean remove) {
        var pos = context.getClickedPos();
        var hit = context.getClickLocation();
        var level = context.getLevel();
        var toward = sheetDirectionAt(state, level, pos, hit);
        if (toward == null) {
            var local = hit.add(-pos.getX(), -pos.getY(), -pos.getZ());
            for (var box : baseShape(state).toAabbs()) {
                if (box.inflate(1e-5).contains(local)) return InteractionResult.PASS;
            }
            for (var extension : SteelRailingGeometry.atPost(level, pos, state)) {
                for (var box : extension.run().outline().toAabbs()) {
                    if (box.inflate(1e-5).contains(local)) {
                        toward = extension.towardRailing();
                        break;
                    }
                }
                if (toward != null) break;
            }
        }
        if (toward == null) return InteractionResult.PASS;
        var player = context.getPlayer();
        var owner = pos.relative(toward);
        if (player == null || !level.mayInteract(player, owner)
                || !player.mayUseItemAt(owner, context.getClickedFace(), context.getItemInHand())) return InteractionResult.FAIL;
        var ownerState = SteelSheetPostConnections.neighbour(level, owner);
        if (!(ownerState.getBlock() instanceof IWrenchable attached)) return InteractionResult.FAIL;
        var redirected = new UseOnContext(player, context.getHand(), new BlockHitResult(
                hit.relative(toward, 1), context.getClickedFace(), owner, context.isInside()));
        return remove ? attached.onSneakWrenched(ownerState, redirected) : attached.onWrenched(ownerState, redirected);
    }

    @Nullable
    Direction sheetDirectionAt(BlockState state, Level level, BlockPos pos, Vec3 hit) {
        var local = hit.add(-pos.getX(), -pos.getY(), -pos.getZ());
        // The shaft and mounting foot always take precedence at the shared boundary.
        for (var box : baseShape(state).toAabbs()) {
            if (box.inflate(1e-5).contains(local)) return null;
        }
        for (var extension : SteelSheetPostConnections.extensions(level, pos, state)) {
            if (extension.collision().bounds().inflate(1e-5).contains(local)) return extension.towardSheet();
        }
        return null;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        SteelRailingGeometry.changed(level, pos, state, newState);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean moving) {
        super.onPlace(state, level, pos, before, moving);
        if (!(before.getBlock() instanceof IndustrialSteelPostBlock || before.getBlock() instanceof IndustrialSteelRailingBlock))
            SteelRailingGeometry.changed(level, pos, before, state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return transformPosition(state, Mirror.NONE, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return transformPosition(state, mirror, Rotation.NONE);
    }

    private static BlockState transformPosition(BlockState state, Mirror mirror, Rotation rotation) {
        var snap = state.getValue(POSITION);
        var transformed = StructureTemplate.transform(new BlockPos(snap.gridX(), 0, snap.gridZ()), mirror, rotation, BlockPos.ZERO);
        return state.setValue(POSITION, WoodenPostPosition.fromIndices(transformed.getX(), transformed.getZ()));
    }

    private static VoxelShape[][] createShapes() {
        var positions = WoodenPostPosition.values();
        var shapes = new VoxelShape[positions.length][2];
        for (var snap : positions) {
            // The shaft reaches the block edge beside a flush sheet. The wider foot stays within the cell.
            int x = shaftCenter(snap.gridX());
            int z = shaftCenter(snap.gridZ());
            int footX = footCenter(snap.gridX());
            int footZ = footCenter(snap.gridZ());
            var foot = box(footX - 2, 0, footZ - 2, footX + 2, 1, footZ + 2);
            shapes[snap.ordinal()][0] = Shapes.or(foot, box(x - 1, 1, z - 1, x + 1, 16, z + 1));
            shapes[snap.ordinal()][1] = box(x - 1, 0, z - 1, x + 1, 16, z + 1);
        }
        return shapes;
    }

    static int shaftCenter(int gridIndex) {
        return 8 + 7 * gridIndex;
    }

    static int footCenter(int gridIndex) {
        return 8 + 6 * gridIndex;
    }
}
