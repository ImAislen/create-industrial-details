package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock.FACING;

final class PerforatedSteelSheetCTBehaviour extends ConnectedTextureBehaviour.Base {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID,
            "block/industrial_steel/perforated/perforated_industrial_steel_sheet");
    private final CTSpriteShiftEntry shift = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL, TEXTURE,
            TEXTURE.withSuffix("_connected"));

    @Override
    public CTSpriteShiftEntry getShift(BlockState state, Direction face, TextureAtlasSprite sprite) {
        return face.getAxis() == state.getValue(FACING).getAxis() ? shift : null;
    }

    @Override
    public boolean buildContextForOccludedDirections() {
        // The broad faces can be inset from the cell boundary and are deliberately unculled.
        return true;
    }

    @Override
    public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter level, BlockPos pos,
                              BlockPos otherPos, Direction face) {
        return IndustrialSteelSheetBlock.isCoplanar(state, level.getBlockState(otherPos));
    }

    @Override
    protected Direction getUpDirection(BlockAndTintGetter level, BlockPos pos, BlockState state, Direction face) {
        Direction facing = state.getValue(FACING);
        // The supplied broad faces rotate their texture UVs 90 degrees.
        Direction up = facing.getAxis().isVertical() ? Direction.EAST : facing.getCounterClockWise();
        return (face == facing) != (face == Direction.DOWN) ? up : up.getOpposite();
    }

    @Override
    protected Direction getRightDirection(BlockAndTintGetter level, BlockPos pos, BlockState state, Direction face) {
        Direction right = switch (state.getValue(FACING)) {
            case UP -> Direction.SOUTH;
            case DOWN -> Direction.NORTH;
            default -> Direction.DOWN;
        };
        return face.getAxisDirection() == Direction.AxisDirection.POSITIVE || face == Direction.DOWN
                ? right.getOpposite() : right;
    }
}
