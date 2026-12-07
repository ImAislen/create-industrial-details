package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.AllItems;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class IndustrialStripCurtainBlock extends Block implements EntityBlock, SimpleWaterloggedBlock, IWrenchable {
    public static final EnumProperty<CurtainFlapStyle> FLAP_STYLE = EnumProperty.create("translucent", CurtainFlapStyle.class);
    // Preserve the previous boolean's serialized names for both decorative rails.
    public static final EnumProperty<CurtainRailStyle> RAIL_STYLE = EnumProperty.create("galvanized", CurtainRailStyle.class);
    private static final int PLACEMENT_HELPER = PlacementHelpers.register(new StripCurtainPlacementHelper());
    public static final int STRIPS = 4;
    public static final int MAX_HEIGHT = 6;
    public static final int ALL_STRIPS = (1 << STRIPS) - 1;
    private static final EnumProperty<Section> SECTION = EnumProperty.create("half", Section.class);
    private static final Section[] TOPS = {Section.SINGLE, Section.TWO, Section.THREE, Section.FOUR, Section.FIVE, Section.SIX};
    private static final int FLAP_EVENT = 1;
    private static final int ITEM_FLAP_EVENT = 2;
    private static final ThreadLocal<PasteColumn> CLIPBOARD_EDIT = new ThreadLocal<>();

    private record PasteColumn(Level level, BlockPos top, int length) {
        static boolean contains(Level level, BlockPos pos) {
            var edit = CLIPBOARD_EDIT.get();
            return edit != null && edit.level == level && edit.top.getX() == pos.getX() && edit.top.getZ() == pos.getZ()
                    && pos.getY() <= edit.top.getY() && pos.getY() > edit.top.getY() - edit.length;
        }
    }
    private static final VoxelShape[][] RAILS = new VoxelShape[2][16];
    private static final int ARRANGEMENTS = CurtainArrangement.values().length;
    private static final VoxelShape[][][][] LOWER_OUTLINES = new VoxelShape[ARRANGEMENTS][2][16][ALL_STRIPS + 1];
    private static final VoxelShape[][][][] UPPER_OUTLINES = new VoxelShape[ARRANGEMENTS][2][16][ALL_STRIPS + 1];

    static {
        for (int axis = 0; axis < 2; axis++) {
            for (int pixel = 0; pixel < 16; pixel++) {
                int railMin = Math.min(pixel, 14);
                double plane = pixel + .5;
                var rail = shaped(axis, railMin, 15, railMin + 2, 16);
                RAILS[axis][pixel] = rail;
                for (int layout = 0; layout < ARRANGEMENTS; layout++) {
                    var lowerStrips = new VoxelShape[STRIPS];
                    var upperStrips = new VoxelShape[STRIPS];
                    for (int strip = 0; strip < STRIPS; strip++) {
                        var span = CurtainStripGeometry.closed(CurtainArrangement.values()[layout], strip);
                        lowerStrips[strip] = stripShape(axis, span, plane, 16);
                        upperStrips[strip] = stripShape(axis, span, plane, 15);
                    }
                    var lower = LOWER_OUTLINES[layout][axis][pixel];
                    var upper = UPPER_OUTLINES[layout][axis][pixel];
                    lower[0] = Shapes.empty();
                    upper[0] = rail;
                    for (int mask = 1; mask <= ALL_STRIPS; mask++) {
                        int strip = Integer.numberOfTrailingZeros(mask);
                        int rest = mask & (mask - 1);
                        lower[mask] = Shapes.or(lower[rest], lowerStrips[strip]);
                        upper[mask] = Shapes.or(upper[rest], upperStrips[strip]);
                    }
                }
            }
        }
    }

    public IndustrialStripCurtainBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z)
                .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.CENTER)
                .setValue(SECTION, Section.SINGLE)
                .setValue(FLAP_STYLE, CurtainFlapStyle.OPAQUE)
                .setValue(RAIL_STYLE, CurtainRailStyle.INDUSTRIAL)
                .setValue(BlockStateProperties.WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_AXIS, IndustrialSteelSheetBlock.POSITION, SECTION,
                FLAP_STYLE, RAIL_STYLE, BlockStateProperties.WATERLOGGED);
    }

    public static boolean isUpper(BlockState state) {
        return height(state) != 0;
    }

    public static int height(BlockState state) {
        return state.getValue(SECTION).height;
    }

    public static Direction.Axis axis(BlockState state) {
        return state.getValue(BlockStateProperties.HORIZONTAL_AXIS);
    }

    public static int offset(BlockState state) {
        return state.getValue(IndustrialSteelSheetBlock.POSITION).ordinal();
    }

    public static double plane(BlockState state) {
        return (offset(state) + .5) / 16;
    }

    static boolean aligns(BlockState first, BlockState second) {
        return second.is(first.getBlock()) && axis(first) == axis(second) && offset(first) == offset(second);
    }

    static boolean matchesLayout(BlockState first, BlockState second) {
        return aligns(first, second) && first.getValue(FLAP_STYLE) == second.getValue(FLAP_STYLE)
                && first.getValue(RAIL_STYLE) == second.getValue(RAIL_STYLE);
    }

    private static boolean free(BlockState state) {
        return state.getValue(SECTION) == Section.EXTENSION;
    }

    public static StripCurtainBlockEntity owner(BlockGetter level, BlockPos pos, BlockState state) {
        var top = pos;
        var section = state;
        for (int i = 0; i < MAX_HEIGHT; i++) {
            if (isUpper(section))
                return height(section) > i && level.getBlockEntity(top) instanceof StripCurtainBlockEntity owner ? owner : null;
            top = top.above();
            section = level.getBlockState(top);
            if (!matchesLayout(state, section)) return null;
        }
        return null;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var face = context.getClickedFace();
        var clicked = level.getBlockState(pos.relative(face.getOpposite()));
        BlockState state;
        if (face.getAxis() == Direction.Axis.Y && clicked.is(this)) {
            state = defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, axis(clicked))
                    .setValue(IndustrialSteelSheetBlock.POSITION, clicked.getValue(IndustrialSteelSheetBlock.POSITION));
        } else {
            var normal = face.getAxis().isHorizontal() ? face.getAxis() : context.getHorizontalDirection().getAxis();
            var hit = context.getClickLocation();
            double depth = normal == Direction.Axis.X ? hit.x - pos.getX() : hit.z - pos.getZ();
            state = defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, normal)
                    .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.values()[Mth.clamp(Mth.floor(depth * 16), 0, 15)]);
        }
        return placementState(level, pos, state, context.getItemInHand());
    }

    BlockState placementState(Level level, BlockPos pos, BlockState aligned, ItemStack stack) {
        var state = aligned.setValue(FLAP_STYLE, StripCurtainItem.flap(stack))
                .setValue(RAIL_STYLE, StripCurtainItem.rail(stack));
        var column = columnAt(level, pos, state);
        if (column == null) return null;
        var arrangement = StripCurtainItem.arrangement(stack);
        for (var direction : List.of(Direction.UP, Direction.DOWN)) {
            var neighbourPos = pos.relative(direction);
            var neighbour = level.getBlockState(neighbourPos);
            if (matchesLayout(state, neighbour)) {
                var curtain = owner(level, neighbourPos, neighbour);
                if (curtain != null && (curtain.arrangement() != arrangement || curtain.weighted() != StripCurtainItem.weighted(stack))) return null;
            }
        }
        return waterAt(level, pos, state.setValue(SECTION, column.top.equals(pos) ? TOPS[column.height - 1] : Section.COVERED));
    }

    public static PlacementOffset assistedPlacement(Player player, Level level, BlockState state, BlockPos pos,
                                                      BlockHitResult hit, ItemStack stack) {
        return PlacementHelpers.get(PLACEMENT_HELPER).getOffset(player, level, state, pos, hit, stack);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof StripCurtainItem item) {
            if (hand == InteractionHand.OFF_HAND) {
                var flap = materialTarget(level, state, pos, player, hit);
                if (flap != null) {
                    if (!level.isClientSide && flap.curtain().selectMaterial(flap.strip(), StripCurtainItem.flap(stack))) {
                        var effective = flap.curtain().flapStyle(flap.strip());
                        player.displayClientMessage(Component.translatable(
                                "block.create_industrial_details.industrial_strip_curtain.strip_material", flap.strip() + 1,
                                Component.translatable("variant.create_industrial_details.strip_curtain." + effective.itemName())), true);
                    }
                    return ItemInteractionResult.sidedSuccess(level.isClientSide);
                }
            }
            if (isRailHit(state, pos, hit.getLocation()) && level.getBlockEntity(pos) instanceof StripCurtainBlockEntity curtain) {
                int strip = stripAt(state, pos, hit);
                if (!curtain.hasStrip(strip) && player.mayBuild() && level.mayInteract(player, pos)) {
                    if (!level.isClientSide) curtain.setStrips(curtain.strips() | 1 << strip);
                    return ItemInteractionResult.sidedSuccess(level.isClientSide);
                }
            }
            var offset = assistedPlacement(player, level, state, pos, hit, stack);
            if (offset.isSuccessful()) return offset.placeInWorld(level, item, player, hand, hit);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult hit, LevelReader level, BlockPos pos, Player player) {
        return curtainItem(state, owner(level, pos, state));
    }

    private ItemStack curtainItem(BlockState state, StripCurtainBlockEntity curtain) {
        return ((StripCurtainItem) asItem()).configuredStack(state.getValue(FLAP_STYLE), state.getValue(RAIL_STYLE),
                curtain == null ? CurtainArrangement.STANDARD : curtain.arrangement(), curtain != null && curtain.weighted());
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (free(state)) return List.of();
        var blockEntity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        var origin = params.getOptionalParameter(LootContextParams.ORIGIN);
        var curtain = blockEntity instanceof StripCurtainBlockEntity top ? top
                : origin == null ? null : owner(params.getLevel(), BlockPos.containing(origin), state);
        return super.getDrops(state, params).stream().map(drop -> drop.is(asItem()) ? curtainItem(state, curtain) : drop).toList();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) refreshColumn(level, pos, null, pos, new StripCurtainBlockEntity.Settings(
                ALL_STRIPS, 0, StripCurtainItem.arrangement(stack), null, 0, StripCurtainItem.weighted(stack)));
    }

    private static Column columnAt(LevelReader level, BlockPos pos, BlockState state) {
        int above = countAligned(level, pos, state, Direction.UP);
        int below = countAligned(level, pos, state, Direction.DOWN);
        int height = above + below + 1;
        return height <= MAX_HEIGHT ? new Column(pos.above(above), height) : null;
    }

    private static int countAligned(LevelReader level, BlockPos pos, BlockState state, Direction direction) {
        var scan = pos.mutable();
        int count = 0;
        while (count < MAX_HEIGHT && matchesLayout(state, level.getBlockState(scan.move(direction)))) count++;
        return count;
    }

    private boolean refreshColumn(Level level, BlockPos pos, StripCurtainBlockEntity.Settings inherited,
                                  BlockPos placed, StripCurtainBlockEntity.Settings fallback) {
        var state = level.getBlockState(pos);
        if (!state.is(this)) return true;
        var column = columnAt(level, pos, state);
        if (column == null) return false;
        // Unpaid tail sections cannot become independent curtains when a paid section breaks.
        if (free(level.getBlockState(column.top))) {
            level.removeBlock(column.top, false);
            if (!level.getBlockState(pos).is(this)) pos = column.top.below();
            return refreshColumn(level, pos, inherited, placed, fallback);
        }
        var settings = inherited;
        int strips = settings == null ? ALL_STRIPS : settings.strips();
        for (int i = 0; i < column.height; i++) {
            var sectionPos = column.top.below(i);
            if (!sectionPos.equals(placed) && level.getBlockEntity(sectionPos) instanceof StripCurtainBlockEntity curtain) {
                if (settings == null) settings = curtain.settings();
                strips &= curtain.strips();
            }
        }
        for (int i = 0; i < column.height; i++) {
            var sectionPos = column.top.below(i);
            var current = level.getBlockState(sectionPos);
            var next = current.setValue(SECTION, i == 0 ? TOPS[column.height - 1] : free(current) ? Section.EXTENSION : Section.COVERED);
            if (next != current) {
                boolean lostSignal = i != 0 && isUpper(current) && current.getValue(RAIL_STYLE) == CurtainRailStyle.SENSOR
                        && level.getBlockEntity(sectionPos) instanceof StripCurtainBlockEntity sensor && sensor.sensorActive();
                if (i != 0 && isUpper(current) && current.getValue(RAIL_STYLE) == CurtainRailStyle.SLIDING
                        && level.getBlockEntity(sectionPos) instanceof StripCurtainBlockEntity oldRail)
                    SlidingRailAssembly.detach(level, oldRail);
                level.setBlock(sectionPos, next, UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
                if (lostSignal) level.updateNeighborsAt(sectionPos, this);
            }
        }
        if (level.getBlockEntity(column.top) instanceof StripCurtainBlockEntity curtain) {
            if (settings == null) settings = fallback == null
                    ? StripCurtainBlockEntity.Settings.standard(CurtainArrangement.STANDARD) : fallback;
            curtain.applySettings(settings, strips);
            if (curtain.getBlockState().getValue(RAIL_STYLE) == CurtainRailStyle.SLIDING)
                SlidingRailAssembly.initialize(level, curtain);
        }
        return true;
    }

    private record Column(BlockPos top, int height) {}

    private static BlockState waterAt(Level level, BlockPos pos, BlockState state) {
        return state.setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(pos).isSourceOfType(Fluids.WATER));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isUpper(state) ? new StripCurtainBlockEntity(pos, state) : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(BlockStateProperties.WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving) {
        super.onPlace(state, level, pos, previous, moving);
        if (level.isClientSide || PasteColumn.contains(level, pos) || matchesLayout(state, previous)) return;
        var column = columnAt(level, pos, state);
        // Normal item placement refreshes synchronously in setPlacedBy. Raw edits settle once
        // the chunk has finished creating the new block entity.
        if (column == null || column.height > 1 || !isUpper(state) || state.getValue(RAIL_STYLE) == CurtainRailStyle.SLIDING)
            level.scheduleTick(pos, this, 1);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!level.isClientSide && !PasteColumn.contains(level, pos) && !matchesLayout(state, replacement)) {
            var above = level.getBlockState(pos.above());
            var owner = isUpper(state) && level.getBlockEntity(pos) instanceof StripCurtainBlockEntity oldTop ? oldTop
                    : matchesLayout(state, above) ? owner(level, pos.above(), above) : null;
            boolean retainsTrack = aligns(state, replacement) && isUpper(replacement)
                    && replacement.getValue(RAIL_STYLE) == CurtainRailStyle.SLIDING;
            if (isUpper(state) && state.getValue(RAIL_STYLE) == CurtainRailStyle.SLIDING && owner != null && !retainsTrack) {
                SlidingRailAssembly.detach(level, owner);
                if (replacement.is(this) && isUpper(replacement)) owner.resetMembership();
            }
            var settings = owner == null ? null : owner.settings();
            if (matchesLayout(state, above)) refreshColumn(level, pos.above(), settings, null, null);
            if (matchesLayout(state, level.getBlockState(pos.below())))
                refreshColumn(level, pos.below(), settings, null, null);
        }
        super.onRemove(state, level, pos, replacement, moving);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!refreshColumn(level, pos, null, null, null)) {
            level.removeBlock(pos, false);
            return;
        }
        var updated = level.getBlockState(pos);
        if (!updated.is(this) || !isUpper(updated)) return;
        switch (updated.getValue(RAIL_STYLE)) {
            case SLIDING -> updateSlidingPower(level, pos);
            case SENSOR -> {
                if (level.getBlockEntity(pos) instanceof StripCurtainBlockEntity curtain) curtain.updateSensor();
            }
            default -> { }
        }
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return isUpper(state) && state.getValue(RAIL_STYLE) == CurtainRailStyle.SENSOR;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return isSignalSource(state) && level.getBlockEntity(pos) instanceof StripCurtainBlockEntity curtain
                && curtain.sensorActive() ? 15 : 0;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour,
                                   BlockPos neighbourPos, boolean moving) {
        super.neighborChanged(state, level, pos, neighbour, neighbourPos, moving);
        if (!level.isClientSide && isUpper(state) && state.getValue(RAIL_STYLE) == CurtainRailStyle.SLIDING)
            updateSlidingPower(level, pos);
    }

    private static void updateSlidingPower(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof IndustrialStripCurtainBlock && isUpper(state)
                && state.getValue(RAIL_STYLE) == CurtainRailStyle.SLIDING
                && level.getBlockEntity(pos) instanceof StripCurtainBlockEntity curtain)
            SlidingRailAssembly.powerChanged(level, curtain);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(RAIL_STYLE) != CurtainRailStyle.SLIDING || !isRailHit(state, pos, hit.getLocation())
                || !player.getMainHandItem().isEmpty() || AllItems.WRENCH.isIn(player.getOffhandItem())
                || player.isSecondaryUseActive() || !player.mayBuild() || !level.mayInteract(player, pos)
                || !(level.getBlockEntity(pos) instanceof StripCurtainBlockEntity curtain)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (SlidingRailAssembly.toggle(level, curtain)) IWrenchable.playRotateSound(level, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    private static VoxelShape shaped(int axis, double depth0, double height0, double depth1, double height1) {
        return axis == 0 ? box(0, height0, depth0, 16, height1, depth1) : box(depth0, height0, 0, depth1, height1, 16);
    }

    private static VoxelShape stripShape(int axis, CurtainStripGeometry.Span span, double plane, int top) {
        plane = 16 * CurtainStripGeometry.stripPlane(plane / 16, span);
        double thickness = 16 * span.halfThickness();
        return axis == 0 ? box(16 * span.min(), 0, plane - thickness, 16 * span.max(), top, plane + thickness)
                : box(plane - thickness, 0, 16 * (1 - span.max()), plane + thickness, top, 16 * (1 - span.min()));
    }

    private static int shapeAxis(BlockState state) {
        return axis(state) == Direction.Axis.Z ? 0 : 1;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        var owner = owner(level, pos, state);
        if (owner != null && (owner.isOpen() || owner.slidingNow())) return owner.bundleOutline(level, pos);
        int mask = owner == null ? ALL_STRIPS : owner.stripsAt(pos);
        int layout = owner == null ? CurtainArrangement.STANDARD.ordinal() : owner.arrangement().ordinal();
        return (isUpper(state) ? UPPER_OUTLINES : LOWER_OUTLINES)[layout][shapeAxis(state)][offset(state)][mask];
    }

    public static AABB slidingSelectionOutline(BlockGetter level, BlockHitResult hit) {
        var pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof IndustrialStripCurtainBlock) || state.getValue(RAIL_STYLE) != CurtainRailStyle.SLIDING)
            return null;
        if (isRailHit(state, pos, hit.getLocation())) return RAILS[shapeAxis(state)][offset(state)].bounds().move(pos);
        var curtain = owner(level, pos, state);
        return curtain == null ? null : curtain.collectedFlapBounds(level);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return isUpper(state) ? RAILS[shapeAxis(state)][offset(state)] : Shapes.empty();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type != PathComputationType.WATER || state.getFluidState().is(Fluids.WATER);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState neighbour, Direction side) {
        return isUpper(state) && side.getAxis().isHorizontal() && side.getAxis() != axis(state)
                && aligns(state, neighbour) && isUpper(neighbour)
                && (state.getValue(RAIL_STYLE) == neighbour.getValue(RAIL_STYLE)
                    || state.getValue(RAIL_STYLE).ordinal() < 2 && neighbour.getValue(RAIL_STYLE).ordinal() < 2);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return transform(state, rotation.rotate(positiveNormal(state)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return transform(state, mirror.mirror(positiveNormal(state)));
    }

    private static Direction positiveNormal(BlockState state) {
        return Direction.fromAxisAndDirection(axis(state), Direction.AxisDirection.POSITIVE);
    }

    private static BlockState transform(BlockState state, Direction direction) {
        int offset = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? offset(state) : 15 - offset(state);
        return state.setValue(BlockStateProperties.HORIZONTAL_AXIS, direction.getAxis())
                .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.values()[offset]);
    }

    private static boolean isRailHit(BlockState state, BlockPos pos, Vec3 hit) {
        double y = hit.y - pos.getY();
        double across = across(state, pos, hit);
        double depth = localDepth(state, pos, hit);
        double near = Math.min(offset(state), 14) / 16.0;
        return isUpper(state) && y >= 15 / 16.0 - .0001 && y <= 1.0001 && across >= -.0001 && across <= 1.0001
                && depth >= near - .0001 && depth <= near + 2 / 16.0 + .0001;
    }

    static int stripAt(BlockState state, BlockPos pos, BlockHitResult hit) {
        return Mth.clamp(Mth.floor(across(state, pos, hit.getLocation()) * STRIPS), 0, STRIPS - 1);
    }

    private static double across(BlockState state, BlockPos pos, Vec3 hit) {
        return axis(state) == Direction.Axis.X ? pos.getZ() + 1 - hit.z : hit.x - pos.getX();
    }

    private static double localDepth(BlockState state, BlockPos pos, Vec3 hit) {
        return axis(state) == Direction.Axis.X ? hit.x - pos.getX() : hit.z - pos.getZ();
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        var player = context.getPlayer();
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var curtain = owner(level, pos, state);
        if (player == null || !player.mayBuild() || curtain == null || !level.mayInteract(player, pos)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        double across = across(state, pos, context.getClickLocation());
        if (isRailHit(state, pos, context.getClickLocation())) {
            if (context.getHand() == InteractionHand.OFF_HAND) {
                if (state.getValue(RAIL_STYLE) != CurtainRailStyle.SLIDING) return InteractionResult.PASS;
                var current = curtain.slideState();
                boolean centre = across >= 6 / 16.0 && across <= 10 / 16.0;
                boolean switchMode = centre && context.getClickedFace() == Direction.UP;
                var direction = switchMode ? current.direction()
                        : centre ? CurtainCollection.CENTRE : across < .5 ? CurtainCollection.LEFT : CurtainCollection.RIGHT;
                boolean analogue = switchMode != current.analogue();
                if (SlidingRailAssembly.configure(level, curtain, direction, analogue)) IWrenchable.playRotateSound(level, pos);
                player.displayClientMessage(Component.translatable("block.create_industrial_details.industrial_strip_curtain."
                        + (switchMode ? analogue ? "control_analogue" : "control_binary" : "collect_" + direction.id())), true);
                return InteractionResult.SUCCESS;
            }
            if (across >= 6 / 16.0 && across <= 10 / 16.0) {
                if (curtain.strips() != ALL_STRIPS) {
                    curtain.setStrips(ALL_STRIPS);
                    IWrenchable.playRotateSound(level, pos);
                    player.displayClientMessage(Component.translatable(
                            "block.create_industrial_details.industrial_strip_curtain.strips_restored"), true);
                }
                return InteractionResult.SUCCESS;
            }
            var normal = axis(state);
            var face = context.getClickedFace();
            boolean reverse = face.getAxis() == normal
                    ? face.getAxisDirection() == Direction.AxisDirection.NEGATIVE
                    : (normal == Direction.Axis.X ? player.getX() - pos.getX() : player.getZ() - pos.getZ()) < plane(state);
            boolean shorten = (across < .5) != reverse;
            int length = height(state) + (shorten ? -1 : 1);
            String feedback = length < 1 || length > MAX_HEIGHT ? "limit"
                    : resize(level, player, context, pos, state, length) ? "length" : "obstructed";
            player.displayClientMessage(Component.translatable("block.create_industrial_details.industrial_strip_curtain." + feedback,
                    height(level.getBlockState(pos)), MAX_HEIGHT), true);
        } else {
            var slot = findStrip(level, curtain, pos, context.getClickLocation());
            if (slot == null) return InteractionResult.PASS;
            curtain = slot.curtain();
            int strip = slot.strip();
            if (strip < 0) return InteractionResult.PASS;
            if (!level.mayInteract(player, curtain.getBlockPos())) return InteractionResult.FAIL;
            if (context.getHand() == InteractionHand.OFF_HAND) {
                int length = curtain.cycleStripLength(strip);
                IWrenchable.playRotateSound(level, pos);
                player.displayClientMessage(Component.translatable(
                        "block.create_industrial_details.industrial_strip_curtain.strip_length", strip + 1, length), true);
            } else {
                curtain.setStrips(curtain.strips() & ~(1 << strip));
                player.displayClientMessage(Component.translatable("block.create_industrial_details.industrial_strip_curtain.strip_removed"), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    record FlapSlot(StripCurtainBlockEntity curtain, int strip) {}

    static FlapSlot materialTarget(Level level, BlockState state, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive() || !player.mayBuild() || !level.mayInteract(player, pos)
                || isRailHit(state, pos, hit.getLocation())) return null;
        var curtain = owner(level, pos, state);
        var flap = curtain == null ? null : findStrip(level, curtain, pos, hit.getLocation());
        return flap != null && level.mayInteract(player, flap.curtain().getBlockPos()) ? flap : null;
    }

    private static FlapSlot findStrip(BlockGetter level, StripCurtainBlockEntity curtain, BlockPos pos, Vec3 hit) {
        if (!curtain.isOpen() && !curtain.slidingNow()) {
            int index = targetedStrip(curtain, pos, hit);
            return index < 0 ? null : new FlapSlot(curtain, index);
        }
        FlapSlot closest = null;
        double distance = Double.POSITIVE_INFINITY;
        var state = curtain.getBlockState();
        var across = across(state, pos, hit);
        var depth = localDepth(state, pos, hit);
        for (int column = 0; column < curtain.assemblyWidth(); column++) {
            var source = SlidingRailAssembly.member(level, curtain, column);
            if (source == null) continue;
            int mask = source.stripsAt(pos);
            for (int i = 0; i < STRIPS; i++) {
                if ((mask & 1 << i) == 0) continue;
                var span = source.visualSpan(i, 0);
                double local = across + curtain.assemblyIndex() - column;
                double score = Math.abs(depth - stripPlane(state, span));
                if (local >= span.min() - .0001 && local <= span.max() + .0001
                        && score < distance && score <= span.halfThickness() + .0001) {
                    distance = score;
                    closest = new FlapSlot(source, i);
                }
            }
        }
        return closest;
    }

    static VoxelShape bundleOutline(StripCurtainBlockEntity destination, StripCurtainBlockEntity[] members, int depth) {
        var state = destination.getBlockState();
        var shape = depth == 0 ? RAILS[shapeAxis(state)][offset(state)] : Shapes.empty();
        for (int column = 0; column < members.length; column++) {
            var source = members[column];
            if (source == null) continue;
            int mask = source.stripsAt(destination.getBlockPos().below(depth));
            for (int i = 0; i < STRIPS; i++) {
                if ((mask & 1 << i) == 0) continue;
                var span = source.visualSpan(i, 0);
                double shift = column - destination.assemblyIndex();
                double min = Math.max(0, span.min() + shift);
                double max = Math.min(1, span.max() + shift);
                if (min >= max) continue;
                var local = new CurtainStripGeometry.Span(min, max, span.depth(), span.halfThickness());
                shape = Shapes.or(shape, stripShape(shapeAxis(state), local, offset(state) + .5, depth == 0 ? 15 : 16));
            }
        }
        return shape;
    }

    static int targetedStrip(StripCurtainBlockEntity curtain, BlockPos pos, Vec3 hit) {
        var state = curtain.getBlockState();
        double across = across(state, pos, hit);
        double depth = localDepth(state, pos, hit);
        double y = hit.y - pos.getY();
        if (y < -.0001 || y > (isUpper(state) ? 15 / 16.0 : 1) + .0001) return -1;
        int mask = curtain.stripsAt(pos);
        double best = Double.POSITIVE_INFINITY;
        int selected = -1;
        for (int strip = 0; strip < STRIPS; strip++) {
            if ((mask & 1 << strip) == 0) continue;
            var span = curtain.logicalSpan(strip);
            if (across < span.min() - .0001 || across > span.max() + .0001) continue;
            double normalDistance = Math.abs(depth - stripPlane(state, span));
            if (normalDistance > span.halfThickness() + .0001) continue;
            double score = normalDistance + Math.abs(across - span.center()) * .001;
            if (score < best) {
                best = score;
                selected = strip;
            }
        }
        return selected;
    }

    private static double stripPlane(BlockState state, CurtainStripGeometry.Span span) {
        return CurtainStripGeometry.stripPlane(plane(state), span);
    }

    private boolean resize(Level level, Player player, UseOnContext context, BlockPos top, BlockState state, int length) {
        int oldLength = height(state);
        if (length > oldLength) {
            var target = top.below(oldLength);
            if (level.isOutsideBuildHeight(target) || !level.getWorldBorder().isWithinBounds(target)
                    || !editable(level, player, context, target) || level.getBlockEntity(target) != null
                    || !(level.isEmptyBlock(target) || level.getBlockState(target).is(Blocks.WATER))
                    || matchesLayout(state, level.getBlockState(target.below()))) return false;
            var snapshot = net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, target);
            if (net.neoforged.neoforge.event.EventHooks.onBlockPlace(player, snapshot, Direction.DOWN)) return false;
            if (!level.setBlock(target, waterAt(level, target, state.setValue(SECTION, Section.EXTENSION)), UPDATE_ALL)) return false;
        } else {
            var target = top.below(oldLength - 1);
            if (!canBreak(level, player, context, target)) return false;
            giveSection(player, level.getBlockState(target), owner(level, top, state));
            level.removeBlock(target, false);
        }
        refreshColumn(level, top, null, null, null);
        IWrenchable.playRotateSound(level, top);
        return true;
    }

    private static boolean editable(Level level, Player player, UseOnContext context, BlockPos pos) {
        return level.mayInteract(player, pos) && player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand());
    }

    private static boolean canBreak(Level level, Player player, UseOnContext context, BlockPos pos) {
        return editable(level, player, context, pos)
                && !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, level.getBlockState(pos), player)).isCanceled();
    }

    boolean pasteConfiguration(Level level, Player player, StripCurtainBlockEntity curtain,
                               CurtainClipboard.Configuration config, boolean simulate) {
        if (!player.mayBuild() || player.isSpectator() || level.isDebug()) return false;
        var old = curtain.getBlockState();
        var top = curtain.getBlockPos();
        int previousLength = height(old);
        int length = config.length();
        int affected = Math.max(previousLength, length);
        var desired = old.setValue(FLAP_STYLE, config.flap()).setValue(RAIL_STYLE, config.rail());
        boolean oldSliding = old.getValue(RAIL_STYLE) == CurtainRailStyle.SLIDING;
        if (oldSliding && !SlidingRailAssembly.canConfigure(level, curtain) && !simulate
                && (config.rail() != CurtainRailStyle.SLIDING || curtain.slideState().direction() != config.direction()
                    || curtain.slideState().analogue() != config.analogue())) return false;
        if (CurtainClipboard.Configuration.of(curtain).equals(config)) return true;
        // A clipboard applies to this column. Validate both boundaries so a new finish cannot absorb another column.
        if (matchesLayout(desired, level.getBlockState(top.above()))
                || matchesLayout(desired, level.getBlockState(top.below(length))) && length >= previousLength) return false;
        var previous = new BlockState[affected];
        for (int i = 0; i < affected; i++) {
            var pos = top.below(i);
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)
                    || !player.mayUseItemAt(pos, Direction.UP, player.getMainHandItem())) return false;
            var state = level.getBlockState(pos);
            previous[i] = state;
            if (i < previousLength) {
                if (!matchesLayout(old, state) || i > 0 && isUpper(state)) return false;
            } else if (!(state.isAir() || state.is(Blocks.WATER)) || level.getBlockEntity(pos) != null) return false;
        }
        if (simulate) return true;
        if (level.isClientSide || CLIPBOARD_EDIT.get() != null) return false;
        for (int i = Math.min(length, previousLength); i < affected; i++) {
            var pos = top.below(i);
            if (i < previousLength) {
                if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, previous[i], player)).isCanceled())
                    return false;
            } else {
                var snapshot = net.neoforged.neoforge.common.util.BlockSnapshot.create(level.dimension(), level, pos);
                if (net.neoforged.neoforge.event.EventHooks.onBlockPlace(player, snapshot, Direction.DOWN)) return false;
            }
        }
        for (int i = 0; i < affected; i++) if (previous[i] != level.getBlockState(top.below(i))) return false;
        boolean railChanged = old.getValue(RAIL_STYLE) != config.rail();
        if (railChanged && oldSliding) SlidingRailAssembly.detach(level, curtain);
        var oldItem = curtainItem(old, curtain);
        int refunded = 0;
        CLIPBOARD_EDIT.set(new PasteColumn(level, top, affected));
        try {
            for (int i = 0; i < affected; i++) {
                var pos = top.below(i);
                var current = previous[i];
                BlockState next;
                if (i >= length) {
                    if (!free(current)) refunded++;
                    next = current.getFluidState().createLegacyBlock();
                } else {
                    var section = i == 0 ? TOPS[length - 1]
                            : i >= previousLength || free(current) ? Section.EXTENSION : Section.COVERED;
                    next = waterAt(level, pos, desired.setValue(SECTION, section));
                }
                if (current != next) level.setBlock(pos, next, UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
            }
        } finally {
            CLIPBOARD_EDIT.remove();
        }
        var result = (StripCurtainBlockEntity) level.getBlockEntity(top);
        if (railChanged) result.resetRailRuntime();
        result.applySettings(new StripCurtainBlockEntity.Settings(config.strips(), config.lengths(), config.arrangement(),
                null, config.materials(), config.weighted()), config.strips());
        if (config.rail() == CurtainRailStyle.SLIDING)
            SlidingRailAssembly.configure(level, result, config.direction(), config.analogue());
        if (!player.isCreative() && refunded != 0) player.getInventory().placeItemBackInInventory(oldItem.copyWithCount(refunded));
        for (int i = 0; i < affected; i++) {
            var pos = top.below(i);
            if (previous[i] != level.getBlockState(pos)) level.updateNeighborsAt(pos, this);
        }
        return true;
    }

    private void giveSection(Player player, BlockState state, StripCurtainBlockEntity curtain) {
        if (!player.isCreative() && !free(state)) player.getInventory().placeItemBackInInventory(curtainItem(state, curtain));
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        var level = context.getLevel();
        var player = context.getPlayer();
        var curtain = owner(level, context.getClickedPos(), state);
        if (player == null || !player.mayBuild() || curtain == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (curtain.assemblyWidth() > 1 && !isRailHit(state, context.getClickedPos(), context.getClickLocation())) {
            var slot = findStrip(level, curtain, context.getClickedPos(), context.getClickLocation());
            if (slot != null) curtain = slot.curtain();
        }
        var top = curtain.getBlockPos();
        int length = height(curtain.getBlockState());
        for (int i = 0; i < length; i++) if (!canBreak(level, player, context, top.below(i))) return InteractionResult.FAIL;
        for (int i = length - 1; i >= 0; i--) {
            var pos = top.below(i);
            var section = level.getBlockState(pos);
            if (!section.is(this)) continue;
            giveSection(player, section, curtain);
            level.removeBlock(pos, false);
        }
        IWrenchable.playRemoveSound(level, top);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || entity.isSpectator()) return;
        boolean sensor = state.getValue(RAIL_STYLE) == CurtainRailStyle.SENSOR && entity instanceof LivingEntity;
        double movement = axis(state) == Direction.Axis.X ? entity.getX() - entity.xo : entity.getZ() - entity.zo;
        if (!sensor && (Math.abs(movement) < .004 || Math.abs(movement) > 4)) return;
        var curtain = owner(level, pos, state);
        if (curtain == null) return;
        if (sensor && entity instanceof LivingEntity living) {
            double normal = (axis(state) == Direction.Axis.X ? entity.getX() - pos.getX() : entity.getZ() - pos.getZ()) - plane(state);
            curtain.observePassage(living, passesSensorOpening(curtain, living),
                    Math.max(Math.abs(normal), Math.abs(normal - movement)) > .3);
        }
        if (curtain.assemblyWidth() > 1 && (curtain.isOpen() || curtain.slidingNow())) {
            for (int column = 0; column < curtain.assemblyWidth(); column++) {
                var member = SlidingRailAssembly.member(level, curtain, column);
                if (member != null) contact(state, level, pos, entity, member, curtain.assemblyIndex() - column);
            }
        } else {
            contact(state, level, pos, entity, curtain, 0);
        }
    }

    private void contact(BlockState state, Level level, BlockPos pos, Entity entity, StripCurtainBlockEntity source, int shift) {
        int impulse = crossingImpulse(state, pos, entity, source, shift);
        if (impulse != 0 && source.queueContact())
            level.blockEvent(source.getBlockPos(), this, entity instanceof ItemEntity ? ITEM_FLAP_EVENT : FLAP_EVENT, impulse);
    }

    static boolean passesSensorOpening(StripCurtainBlockEntity curtain, LivingEntity entity) {
        var state = curtain.getBlockState();
        var top = curtain.getBlockPos();
        boolean xNormal = axis(state) == Direction.Axis.X;
        double relativeNormal = (xNormal ? entity.getX() - top.getX() : entity.getZ() - top.getZ()) - plane(state);
        double previousNormal = (xNormal ? entity.xo - top.getX() : entity.zo - top.getZ()) - plane(state);
        double movement = relativeNormal - previousNormal;
        if (Math.abs(movement) < .004 || Math.abs(movement) > 4
                || (movement > 0 ? previousNormal >= 0 || relativeNormal < 0 : previousNormal <= 0 || relativeNormal > 0))
            return false;
        // Interpolate where the entity's centre crossed, including diagonal approaches.
        double time = -previousNormal / movement;
        double lateral = xNormal ? Mth.lerp(time, entity.zo, entity.getZ()) - top.getZ()
                : Mth.lerp(time, entity.xo, entity.getX()) - top.getX();
        double feet = Mth.lerp(time, entity.yo, entity.getY());
        return lateral >= 0 && lateral < 1 && feet < top.getY() + 15 / 16.0
                && feet + entity.getBbHeight() > top.getY() + 1 - height(state);
    }

    static int crossingImpulse(BlockState state, BlockPos pos, Entity entity) {
        return crossingImpulse(state, pos, entity, null, 0);
    }

    private static int crossingImpulse(BlockState state, BlockPos pos, Entity entity, StripCurtainBlockEntity curtain, int shift) {
        var box = entity.getBoundingBox();
        boolean xNormal = axis(state) == Direction.Axis.X;
        double movement = xNormal ? entity.getX() - entity.xo : entity.getZ() - entity.zo;
        double top = pos.getY() + (isUpper(state) ? 15 / 16.0 : 1);
        if (Math.abs(movement) < .004 || Math.abs(movement) > 4 || box.minY >= top || box.maxY <= pos.getY()) return 0;
        boolean positive = movement > 0;
        double leading = xNormal ? (positive ? box.maxX : box.minX) : (positive ? box.maxZ : box.minZ);
        // In the X-normal layout the strip partials run from south to north.
        double min = (xNormal ? pos.getZ() + 1 - box.maxZ : box.minX - pos.getX()) + shift;
        double max = (xNormal ? pos.getZ() + 1 - box.minZ : box.maxX - pos.getX()) + shift;
        int mask = 0;
        int present = curtain == null ? ALL_STRIPS : curtain.stripsAt(pos);
        for (int i = 0; i < STRIPS; i++) {
            if ((present & 1 << i) == 0) continue;
            var span = curtain == null ? CurtainStripGeometry.closed(CurtainArrangement.STANDARD, i) : curtain.visualSpan(i, 0);
            double plane = (xNormal ? pos.getX() : pos.getZ()) + stripPlane(state, span);
            if ((positive ? leading - movement < plane && leading >= plane : leading - movement > plane && leading <= plane)
                    && span.overlap(min, max) > .015) mask |= 1 << i;
        }
        if (mask == 0) return 0;
        int strength = Mth.clamp(Mth.ceil(1.25 + Math.abs(movement) * 9 + entity.getBbWidth() * 1.7), 1, 7);
        // Vanilla block event data is one byte: four strip bits, direction, then three strength bits.
        return mask | (positive ? 16 : 0) | strength << 5;
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int type, int data) {
        if ((type != FLAP_EVENT && type != ITEM_FLAP_EVENT) || !isUpper(state)
                || !(level.getBlockEntity(pos) instanceof StripCurtainBlockEntity curtain))
            return super.triggerEvent(state, level, pos, type, data);
        curtain.flap(data, type == ITEM_FLAP_EVENT);
        return true;
    }
    private enum Section implements StringRepresentable {
        COVERED(0, "lower"),
        SINGLE(1, "single"),
        TWO(2, "upper"),
        THREE(3, "top_3"),
        FOUR(4, "top_4"),
        FIVE(5, "top_5"),
        SIX(6, "top_6"),
        EXTENSION(0, "extension");

        // Preserve the serialized upper and lower states of existing two-section curtains.
        private final int height;
        private final String name;

        Section(int height, String name) {
            this.height = height;
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
