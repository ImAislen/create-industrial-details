package com.aislen.createindustrialdetails.content.block.switches;

import com.simibubi.create.AllItems;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class SwitchContainerBlock extends Block implements EntityBlock, IWrenchable {
    public static final DirectionProperty FACING = DirectionProperty.create("facing", SwitchMount.FACES);

    public SwitchContainerBlock(Properties properties) {
        super(properties);
        if (defaultBlockState().hasProperty(FACING)) {
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP));
        }
    }

    protected boolean isConsoleMounted() {
        return false;
    }

    public SwitchMount mount(BlockState state) {
        return SwitchMount.of(state.getValue(FACING));
    }

    int placementSlot(BlockState state, Vec3 point, Vec3 eye) {
        return mount(state).slot(point);
    }

    VoxelShape bodyShape(BlockState state) {
        return Shapes.empty();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        return defaultBlockState().setValue(FACING, face);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction face = state.getValue(FACING);
        BlockPos support = pos.relative(face.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, face);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        if (!isConsoleMounted() && side == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, side, neighbor, level, pos, neighborPos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SwitchContainerBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return level.getBlockEntity(pos) instanceof SwitchContainerBlockEntity container
                ? container.outline() : bodyShape(state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = stack.isEmpty() && hand == InteractionHand.MAIN_HAND ? player.getOffhandItem() : stack;
        if (held.getItem() instanceof DyeItem dye && level.getBlockEntity(pos) instanceof SwitchContainerBlockEntity container) {
            int slot = container.target(hit, player);
            SwitchInstance instance = container.instance(slot);
            if (instance != null && instance.type == SwitchType.PUSH_BUTTON && player.mayBuild()) {
                if (stack.isEmpty()) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
                if (!level.isClientSide && container.dyeButton(slot, dye.getDyeColor())) stack.consume(1, player);
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        if (held.getItem() instanceof SwitchItem || AllItems.WRENCH.isIn(held) || held.is(Tags.Items.TOOLS_WRENCH)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SwitchContainerBlockEntity container)) return InteractionResult.PASS;
        int slot = container.target(hit, player);
        if (container.instance(slot) == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        container.operate(slot, player);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof SwitchContainerBlockEntity container)
                || context.getPlayer() == null || !context.getPlayer().mayBuild()) return InteractionResult.PASS;
        int slot = container.target(hit(context), context.getPlayer());
        SwitchInstance instance = container.instance(slot);
        if (instance == null) return InteractionResult.PASS;
        if (context.getPlayer() instanceof ServerPlayer player) {
            player.openMenu(new SimpleMenuProvider((id, inventory, viewer) ->
                    new SwitchMenu(id, inventory, container, slot), Component.translatable(instance.type.translationKey())));
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !player.mayBuild()
                || !(level.getBlockEntity(context.getClickedPos()) instanceof SwitchContainerBlockEntity container)) {
            return InteractionResult.PASS;
        }
        int slot = container.target(hit(context), player);
        if (container.instance(slot) == null) {
            return isConsoleMounted() ? IWrenchable.super.onSneakWrenched(state, context) : InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack removed = container.remove(slot);
            if (!player.isCreative()) player.getInventory().placeItemBackInInventory(removed);
            AllSoundEvents.WRENCH_REMOVE.playOnServer(level, context.getClickedPos());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    protected static BlockHitResult hit(UseOnContext context) {
        return new BlockHitResult(context.getClickLocation(), context.getClickedFace(),
                context.getClickedPos(), context.isInside());
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        if (target instanceof BlockHitResult hit
                && level.getBlockEntity(pos) instanceof SwitchContainerBlockEntity container) {
            SwitchInstance instance = container.instance(container.target(hit, player));
            if (instance != null) return instance.asItemStack();
        }
        return isConsoleMounted() ? new ItemStack(this) : ItemStack.EMPTY;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof SwitchContainerBlockEntity container
                ? container.drops() : List.of();
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return !isConsoleMounted();
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        // The signal-query direction points from the receiving block back to this source.
        return !isConsoleMounted() && side == state.getValue(FACING)
                && level.getBlockEntity(pos) instanceof SwitchContainerBlockEntity container
                ? container.vanillaSignal() : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return getSignal(state, level, pos, side);
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction side) {
        return !isConsoleMounted() && side == state.getValue(FACING);
    }

    static void notifySignal(Level level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        level.updateNeighborsAt(pos, block);
        level.updateNeighborsAt(pos.relative(state.getValue(FACING).getOpposite()), block);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof SwitchContainerBlockEntity container) {
            container.tickSwitches(level);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (state.is(replacement.getBlock())) return;
        boolean powered = !level.isClientSide && level.getBlockEntity(pos) instanceof SwitchContainerBlockEntity container
                && container.vanillaSignal() > 0;
        super.onRemove(state, level, pos, replacement, moving);
        if (powered) notifySignal(level, pos, state);
    }
}
