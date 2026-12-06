package com.aislen.createindustrialdetails.content.block.industrialsteel;

import com.simibubi.create.AllSoundEvents;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;

import java.util.ArrayList;
import java.util.List;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.SteelRailingBundleBlockEntity.Layer;

public final class SteelRailingBundleBlock extends IndustrialSteelRailingBlock implements EntityBlock {
    public SteelRailingBundleBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SteelRailingBundleBlockEntity(pos, state);
    }

    static SteelSheetPostConnections.ShapePair shapes(BlockGetter level, BlockPos pos) {
        var outline = Shapes.empty();
        var collision = Shapes.empty();
        for (var layer : SteelRailingGeometry.layers(level, pos)) {
            var pair = SteelRailingGeometry.shapes(level, pos, layer);
            outline = Shapes.or(outline, pair.outline());
            collision = Shapes.or(collision, pair.collision());
        }
        return new SteelSheetPostConnections.ShapePair(outline, collision);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof SteelRailingBundleBlockEntity bundle
                ? bundle.layers().stream().map(layer -> railingStack(layer.state())).toList() : List.of();
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult hit, LevelReader level, BlockPos pos, Player player) {
        var layer = hit instanceof BlockHitResult target ? targetedLayer(level, pos, state, target.getLocation()) : null;
        return layer == null ? ItemStack.EMPTY : railingStack(layer.state());
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        return wrench(state, context, true);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return wrench(state, context, false);
    }

    private InteractionResult wrench(BlockState state, UseOnContext context, boolean remove) {
        var player = context.getPlayer();
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var layer = targetedLayer(level, pos, state, context.getClickLocation());
        if (player == null || !player.mayBuild() || layer == null
                || !(level.getBlockEntity(pos) instanceof SteelRailingBundleBlockEntity bundle)) return InteractionResult.PASS;
        var next = new ArrayList<>(bundle.layers());
        int index = next.indexOf(layer);
        if (index < 0) return InteractionResult.PASS;
        next.remove(index);
        if (!remove) {
            var moved = layer.withState(layer.state().cycle(IndustrialSteelSheetBlock.POSITION));
            if (next.stream().anyMatch(moved::samePlane)
                    || !level.isUnobstructed(player, SteelRailingGeometry.shapes(level, pos, moved).collision().move(pos.getX(), pos.getY(), pos.getZ())))
                return InteractionResult.FAIL;
            next.add(index, moved);
        }
        if (!level.isClientSide) {
            if (next.isEmpty()) level.removeBlock(pos, false);
            else if (next.size() == 1 && next.getFirst().lowered() == 0)
                level.setBlockAndUpdate(pos, next.getFirst().state().setValue(WATERLOGGED, state.getValue(WATERLOGGED)));
            else bundle.replace(next);
            if (remove && !player.isCreative()) player.getInventory().placeItemBackInInventory(railingStack(layer.state()));
            (remove ? AllSoundEvents.WRENCH_REMOVE : AllSoundEvents.WRENCH_ROTATE).playOnServer(level, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    static boolean store(Level level, BlockPos pos, BlockState prior, Layer added) {
        var next = new ArrayList<>(SteelRailingGeometry.layers(level, pos, prior));
        if (next.size() >= 4 || next.stream().anyMatch(added::samePlane)) return false;
        next.add(added);
        if (!(prior.getBlock() instanceof SteelRailingBundleBlock)) {
            var container = ModBlocks.STEEL_RAILING_BUNDLE.get().defaultBlockState()
                    .setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
            if (!level.setBlockAndUpdate(pos, container)) return false;
        }
        if (!(level.getBlockEntity(pos) instanceof SteelRailingBundleBlockEntity bundle)) return false;
        bundle.replace(next);
        return true;
    }
}
