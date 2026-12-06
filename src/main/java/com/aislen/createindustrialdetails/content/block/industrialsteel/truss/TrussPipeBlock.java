package com.aislen.createindustrialdetails.content.block.industrialsteel.truss;

import com.aislen.createindustrialdetails.registry.ModBlockEntities;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.fluids.pipes.AxisPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TrussPipeBlock extends AxisPipeBlock implements TrussHousing, IBE<StraightPipeBlockEntity>, SpecialBlockItemRequirement {
    private final TrussMaterial material;

    public TrussPipeBlock(Properties properties, TrussMaterial material) {
        super(properties);
        this.material = material;
        registerDefaultState(TrussHousing.defaults(defaultBlockState()));
    }

    @Override
    public TrussMaterial material() {
        return material;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        TrussHousing.addProperties(builder);
    }

    @Override
    public Class<StraightPipeBlockEntity> getBlockEntityClass() {
        return StraightPipeBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends StraightPipeBlockEntity> getBlockEntityType() {
        return ModBlockEntities.TRUSS_PIPE.get();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        // AxisPipeBlock has an ordinary copper-casing replacement interaction.
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        if (!previous.is(this) || previous.getValue(AXIS) != state.getValue(AXIS)) {
            super.onPlace(state, level, pos, previous, moved);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!replacement.is(this)) super.onRemove(state, level, pos, replacement, moved);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction face, BlockState neighbour, LevelAccessor level,
                                  BlockPos pos, BlockPos neighbourPos) {
        TrussHousing.scheduleWater(state, level, pos);
        return super.updateShape(state, face, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return TrussHousing.water(state);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return TrussHousing.transformBraces(state, super.rotate(state, rotation), rotation::rotate);
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return TrussHousing.transformBraces(state, state, mirror::mirror);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (context.getClickedFace().getAxis() != state.getValue(AXIS)
                && TrussInteractions.target(state, context, 4) == TrussInteractions.Target.UTILITY) {
            return TrussInteractions.convertPipe(state, context);
        }
        return TrussHousing.super.onWrenched(state, context);
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        return switch (TrussInteractions.target(state, context, 4)) {
            case UTILITY -> TrussInteractions.extract(state, context, TrussInteractions.Utility.PIPE);
            case FRAME -> TrussHousing.super.onSneakWrenched(state, context);
            case OPEN_FACE -> InteractionResult.PASS;
        };
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return new ItemStack(material.frame());
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, BlockEntity entity) {
        return ItemRequirement.of(AllBlocks.FLUID_PIPE.getDefaultState(), entity)
                .union(ItemRequirement.of(material.frame().defaultBlockState(), null));
    }

    public static final class Glass extends TrussPipeBlock {
        public Glass(Properties properties, TrussMaterial material) {
            super(properties, material);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(GlassFluidPipeBlock.ALT);
        }

        @Override
        public BlockEntityType<? extends StraightPipeBlockEntity> getBlockEntityType() {
            return ModBlockEntities.TRUSS_GLASS_PIPE.get();
        }
    }
}
