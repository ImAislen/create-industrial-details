package com.aislen.createindustrialdetails.content.block.industrialsteel.truss;

import com.aislen.createindustrialdetails.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.HitResult;

public final class TrussShaftBlock extends EncasedShaftBlock implements TrussHousing {
    private final TrussMaterial material;

    public TrussShaftBlock(Properties properties, TrussMaterial material) {
        super(properties, material::frame);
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
    public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
        return ModBlockEntities.TRUSS_SHAFT.get();
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return TrussHousing.super.onWrenched(state, context);
    }

    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        return switch (TrussInteractions.target(state, context, 2)) {
            case UTILITY -> TrussInteractions.extract(state, context, TrussInteractions.Utility.SHAFT);
            case FRAME -> TrussHousing.super.onSneakWrenched(state, context);
            case OPEN_FACE -> InteractionResult.PASS;
        };
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return TrussHousing.water(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction face, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        TrussHousing.scheduleWater(state, level, pos);
        return super.updateShape(state, face, neighbour, level, pos, neighbourPos);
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
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return new ItemStack(material.frame());
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, BlockEntity entity) {
        return super.getRequiredItems(state, entity)
                .union(ItemRequirement.of(material.frame().defaultBlockState(), null));
    }
}
