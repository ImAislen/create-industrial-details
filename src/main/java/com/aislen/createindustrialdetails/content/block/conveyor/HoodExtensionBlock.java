package com.aislen.createindustrialdetails.content.block.conveyor;

import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class HoodExtensionBlock extends Block {
    public static final EnumProperty<HoodMaterial> MATERIAL = EnumProperty.create("material", HoodMaterial.class);

    public HoodExtensionBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z)
                .setValue(MATERIAL, HoodMaterial.INDUSTRIAL_STEEL));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_AXIS, MATERIAL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BeltHoods.upperShape(state.getValue(BlockStateProperties.HORIZONTAL_AXIS));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_AXIS,
                rotation.rotate(Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(BlockStateProperties.HORIZONTAL_AXIS))).getAxis());
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return level.getBlockEntity(pos.below()) instanceof BeltHoodAccess hood
                ? BeltHoods.stack(hood.cidHoodMaterial(), 1) : ItemStack.EMPTY;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        if (side != Direction.DOWN) return state;
        return BeltHoods.supported(neighbor) ? state.setValue(BlockStateProperties.HORIZONTAL_AXIS, BeltHoods.axis(neighbor))
                : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        super.onRemove(state, level, pos, replacement, moved);
        if (level.isClientSide || replacement.is(this) || !BeltHoods.supported(level.getBlockState(pos.below()))) return;
        if (level.getBlockEntity(pos.below()) instanceof BeltBlockEntity belt && belt instanceof BeltHoodAccess hood
                && hood.cidHoodHeight() == 2) BeltHoods.sync(belt, hood.cidHoodMaterial(), 1);
    }
}
