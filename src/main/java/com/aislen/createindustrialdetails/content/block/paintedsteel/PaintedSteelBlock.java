package com.aislen.createindustrialdetails.content.block.paintedsteel;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.HitResult;

public final class PaintedSteelBlock extends Block {
    public static final BooleanProperty CONNECTED = BooleanProperty.create("connected");
    private final ResourceLocation texture;

    public PaintedSteelBlock(Properties properties, ResourceLocation texture) {
        super(properties);
        this.texture = texture;
        registerDefaultState(defaultBlockState().setValue(CONNECTED, false));
    }

    public ResourceLocation texture() {
        return texture;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CONNECTED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(CONNECTED, PaintedSteelBlockItem.isConnected(context.getItemInHand()));
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult hit, LevelReader level, BlockPos pos, Player player) {
        ItemStack stack = super.getCloneItemStack(state, hit, level, pos, player);
        if (state.getValue(CONNECTED) && stack.getItem() instanceof PaintedSteelBlockItem item) {
            item.selectVariant(stack, PaintedSteelBlockItem.CONNECTED);
        }
        return stack;
    }
}
