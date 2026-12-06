package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.simibubi.create.content.equipment.extendoGrip.ExtendoGripItem;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.sounds.SoundSource;
import java.util.Comparator;
import static com.aislen.createindustrialdetails.content.block.industrialsteel.SteelRailingBundleBlockEntity.Layer;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

import java.util.List;
import java.util.function.Predicate;

public class IndustrialSteelRailingBlock extends Block implements SimpleWaterloggedBlock, IWrenchable {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty TOE_PLATE = BooleanProperty.create("toe_plate");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final int PLACEMENT_HELPER = PlacementHelpers.register(new RailingPlacementHelper());

    public IndustrialSteelRailingBlock(Properties properties) {
        super(properties);
        var state = defaultBlockState().setValue(WATERLOGGED, false);
        if (state.hasProperty(FACING))
            state = state.setValue(FACING, Direction.SOUTH)
                    .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.NEAR)
                    .setValue(TOE_PLATE, false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, IndustrialSteelSheetBlock.POSITION, TOE_PLATE, WATERLOGGED);
    }

    public static int depth(BlockState state) {
        return state.getValue(IndustrialSteelSheetBlock.POSITION).minimum(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var pos = context.getClickedPos();
        var facing = context.getClickedFace();
        if (!facing.getAxis().isHorizontal()) facing = context.getHorizontalDirection().getOpposite();
        var local = context.getClickLocation().add(-pos.getX(), -pos.getY(), -pos.getZ());
        int depth = Mth.clamp(Mth.floor(16 * (facing.getAxis() == Direction.Axis.X ? local.x : local.z)), 0, 15);
        if (facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE) depth = 15 - depth;
        return defaultBlockState().setValue(FACING, facing)
                .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.values()[depth])
                .setValue(TOE_PLATE, IndustrialSteelRailingItem.hasToePlate(context.getItemInHand()))
                .setValue(WATERLOGGED, context.getLevel().getFluidState(pos).getType() == Fluids.WATER);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                    BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean moving) {
        super.onPlace(state, level, pos, before, moving);
        if (!(before.getBlock() instanceof IndustrialSteelRailingBlock || before.getBlock() instanceof IndustrialSteelPostBlock))
            SteelRailingGeometry.changed(level, pos, before, state);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState after, boolean moving) {
        SteelRailingGeometry.changed(level, pos, state, after);
        super.onRemove(state, level, pos, after, moving);
    }

    private static SteelSheetPostConnections.ShapePair shapes(BlockState state, BlockGetter level, BlockPos pos) {
        return SteelSheetPostConnections.shapes(level, pos, state, () -> state.getBlock() instanceof SteelRailingBundleBlock
                ? SteelRailingBundleBlock.shapes(level, pos) : SteelRailingGeometry.layout(level, pos, state).shapes());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes(state, level, pos).outline();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes(state, level, pos).collision();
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
    public BlockState getRotatedBlockState(BlockState state, Direction face) {
        return state.cycle(IndustrialSteelSheetBlock.POSITION);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult hit, LevelReader level, BlockPos pos, Player player) {
        return railingStack(state);
    }

    static ItemStack railingStack(BlockState state) {
        var stack = new ItemStack(state.getBlock());
        if (state.getValue(TOE_PLATE) && stack.getItem() instanceof IndustrialSteelRailingItem item)
            item.selectVariant(stack, IndustrialSteelRailingItem.TOE_PLATE);
        return stack;
    }

    public static PlacementOffset assistedPlacement(Player player, Level level, BlockState state, BlockPos pos,
                                                      BlockHitResult hit, ItemStack stack) {
        return PlacementHelpers.get(PLACEMENT_HELPER).getOffset(player, level, state, pos, hit, stack);
    }

    public static Placement preview(Player player, Level level, BlockState state, BlockPos pos,
                                    BlockHitResult hit, ItemStack stack) {
        return assistedTarget(player, level, state, pos, hit, stack);
    }

    static Layer targetedLayer(BlockGetter level, BlockPos pos, BlockState state, Vec3 hit) {
        var layers = SteelRailingGeometry.layers(level, pos, state);
        if (layers.size() == 1) return layers.getFirst();
        var local = hit.subtract(Vec3.atLowerCornerOf(pos));
        for (var layer : layers) {
            for (var box : SteelRailingGeometry.shapes(level, pos, layer).outline().toAabbs()) {
                if (box.inflate(1e-5).contains(local)) return layer;
            }
        }
        return null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit) {
        return tryAssistedPlacement(stack, state, level, pos, player, hand, hit);
    }

    static ItemInteractionResult tryAssistedPlacement(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                       Player player, InteractionHand hand, BlockHitResult hit) {
        var placement = assistedTarget(player, level, state, pos, hit, stack);
        if (placement == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (placement.lowered() == 0 && level.getBlockState(placement.pos()).canBeReplaced())
            return placement.offset().placeInWorld(level, (IndustrialSteelRailingItem) stack.getItem(), player, hand, hit);
        return install(player, level, placement, stack, hit.getDirection())
                ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.FAIL;
    }

    static boolean install(Player player, Level level, Placement placement, ItemStack stack, Direction clickedFace) {
        var target = placement.pos();
        if (!canInstall(player, level, placement, stack, clickedFace)) return false;
        if (level.isClientSide) return true;
        var state = placement.state();
        var snapshot = BlockSnapshot.create(level.dimension(), level, target);
        if (EventHooks.onBlockPlace(player, snapshot, clickedFace)) return false;
        if (!SteelRailingBundleBlock.store(level, target, level.getBlockState(target), placement.layer())) return false;
        var sound = state.getSoundType(level, target, player);
        level.playSound(null, target, sound.getPlaceSound(), SoundSource.BLOCKS,
                (sound.getVolume() + 1) / 2, sound.getPitch() * .8f);
        level.gameEvent(GameEvent.BLOCK_PLACE, target, GameEvent.Context.of(player, state));
        player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        if (player instanceof ServerPlayer serverPlayer)
            CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, target, stack);
        stack.consume(1, player);
        return true;
    }

    public static Placement directAddition(BlockPlaceContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof IndustrialSteelRailingBlock)
                || !(context.getItemInHand().getItem() instanceof IndustrialSteelRailingItem item)) return null;
        var player = context.getPlayer();
        if (player == null || !player.mayBuild()) return null;
        // Clicking the supporting surface still uses the exact pixel hit even if another rail occupies the cell.
        var placement = new Placement(pos, item.getBlock().getStateForPlacement(context), 0);
        return canInstall(player, level, placement, context.getItemInHand(), context.getClickedFace()) ? placement : null;
    }

    private static boolean canInstall(Player player, Level level, Placement placement, ItemStack stack, Direction direction) {
        var pos = placement.pos();
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !level.mayInteract(player, pos) || !player.mayUseItemAt(pos, direction, stack)) return false;
        var current = level.getBlockState(pos);
        var layers = SteelRailingGeometry.layers(level, pos, current);
        var added = placement.layer();
        if ((!current.canBeReplaced() && !(current.getBlock() instanceof IndustrialSteelRailingBlock)) || layers.size() >= 4
                || layers.stream().anyMatch(layer -> layer.lowered() != added.lowered() || added.samePlane(layer))) return false;
        var collision = SteelRailingGeometry.shapes(level, pos, placement.layer()).collision();
        return level.isUnobstructed(null, collision.move(pos.getX(), pos.getY(), pos.getZ()));
    }

    private static boolean isFloorSheet(BlockState state) {
        return state.getBlock() instanceof IndustrialSteelSheetBlock sheet && sheet.isPerforated()
                && state.getValue(IndustrialSteelSheetBlock.FACING).getAxis() == Direction.Axis.Y;
    }

    private static Placement assistedTarget(Player player, Level level, BlockState source, BlockPos pos,
                                             BlockHitResult hit, ItemStack stack) {
        if (!(stack.getItem() instanceof IndustrialSteelRailingItem item) || player == null
                || player.isSecondaryUseActive() || !player.mayBuild() || player.isSpectator()) return null;
        var placed = item.getBlock().defaultBlockState().setValue(TOE_PLATE, IndustrialSteelRailingItem.hasToePlate(stack));
        if (isFloorSheet(source)) {
            var face = hit.getDirection();
            if (face == Direction.DOWN) return null;
            var local = hit.getLocation().subtract(Vec3.atLowerCornerOf(pos));
            var edge = face.getAxis().isHorizontal() ? face : Direction.Plane.HORIZONTAL.stream()
                    .min(Comparator.comparingDouble(direction -> switch (direction) {
                        case WEST -> local.x;
                        case EAST -> 1 - local.x;
                        case NORTH -> local.z;
                        default -> 1 - local.z;
                    })).orElseThrow();
            // The railing is stored above the sheet, with its base lowered to the sheet's top surface.
            var floorPlacement = new Placement(pos.above(), placed.setValue(FACING, edge.getOpposite()),
                    15 - IndustrialSteelSheetBlock.depth(source));
            return canInstall(player, level, floorPlacement, stack, edge) ? floorPlacement : null;
        }
        var layer = targetedLayer(level, pos, source, hit.getLocation());
        if (layer == null) return null;
        var state = layer.state();
        int range = AllConfigs.server().equipment.placementAssistRange.get();
        var reach = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        if (reach != null && reach.hasModifier(ExtendoGripItem.singleRangeAttributeModifier.id())) range += 4;
        var axis = SteelRailingGeometry.axis(state);
        var face = hit.getDirection();
        var directions = face.getAxis() == axis ? List.of(face)
                : IPlacementHelper.orderedByDistanceOnlyAxis(pos, hit.getLocation(), axis);
        placed = placed.setValue(FACING, state.getValue(FACING))
                .setValue(IndustrialSteelSheetBlock.POSITION, state.getValue(IndustrialSteelSheetBlock.POSITION));
        for (var direction : directions) {
            for (int distance = 1; distance <= range; distance++) {
                var target = pos.relative(direction, distance);
                if (!level.isInWorldBounds(target) || !level.hasChunkAt(target)) break;
                if (SteelRailingGeometry.layers(level, target).stream().anyMatch(peer -> peer.samePlane(layer)
                        && peer.lowered() == layer.lowered())) continue;
                if (layer.lowered() != 0) {
                    var floor = SteelSheetPostConnections.neighbour(level, target.below());
                    if (!isFloorSheet(floor) || 15 - IndustrialSteelSheetBlock.depth(floor) != layer.lowered()) break;
                }
                var placement = new Placement(target, placed, layer.lowered());
                if (!canInstall(player, level, placement, stack, direction)) break;
                return placement;
            }
        }
        return null;
    }

    public record Placement(BlockPos pos, BlockState state, int lowered) {
        Layer layer() {
            return new Layer(state, lowered);
        }

        PlacementOffset offset() {
            return PlacementOffset.success(pos, ignored -> state);
        }

        public AABB outline() {
            double across = depth(state) / 16.0;
            double shift = lowered / 16.0;
            return (SteelRailingGeometry.axis(state) == Direction.Axis.X
                    ? new AABB(0, -shift, across, 1, 1 - shift, across + 1 / 16.0)
                    : new AABB(across, -shift, 0, across + 1 / 16.0, 1 - shift, 1)).move(pos);
        }
    }

    private static final class RailingPlacementHelper implements IPlacementHelper {
        @Override
        public Predicate<ItemStack> getItemPredicate() {
            return stack -> stack.getItem() instanceof IndustrialSteelRailingItem;
        }

        @Override
        public Predicate<BlockState> getStatePredicate() {
            return state -> state.getBlock() instanceof IndustrialSteelRailingBlock || isFloorSheet(state);
        }

        @Override
        public PlacementOffset getOffset(Player player, Level level, BlockState state, BlockPos pos, BlockHitResult hit) {
            if (player == null) return PlacementOffset.fail();
            var stack = matchesItem(player.getMainHandItem()) ? player.getMainHandItem() : player.getOffhandItem();
            return getOffset(player, level, state, pos, hit, stack);
        }

        @Override
        public PlacementOffset getOffset(Player player, Level level, BlockState state, BlockPos pos, BlockHitResult hit, ItemStack stack) {
            var placement = assistedTarget(player, level, state, pos, hit, stack);
            return placement == null ? PlacementOffset.fail() : placement.offset();
        }
    }
}
