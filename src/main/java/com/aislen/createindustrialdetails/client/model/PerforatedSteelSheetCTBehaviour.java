package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelPostBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelSheetPostConnections;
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
    private final CTSpriteShiftEntry shift;

    PerforatedSteelSheetCTBehaviour(String material) {
        var texture = ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID,
                "block/" + material + "/perforated/perforated_" + material + "_sheet");
        shift = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL, texture, texture.withSuffix("_connected"));
    }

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
        var adjacent = level.getBlockState(otherPos);
        if (IndustrialSteelSheetBlock.isCoplanar(state, adjacent)) return true;
        if (!(adjacent.getBlock() instanceof IndustrialSteelPostBlock)) return false;
        var facing = state.getValue(FACING);
        if (!facing.getAxis().isHorizontal()) return false;
        var right = facing.getClockWise();
        if (otherPos.equals(pos.relative(right))) {
            return SteelSheetPostConnections.between(adjacent, state, right.getOpposite()) != null;
        }
        return otherPos.equals(pos.relative(right.getOpposite()))
                && SteelSheetPostConnections.between(adjacent, state, right) != null;
    }

    @Override
    public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter level, BlockPos pos,
                              BlockPos otherPos, Direction face, Direction primary, Direction secondary) {
        if (connectsTo(state, other, level, pos, otherPos, face)) return true;
        // On a vertical sheet, Create's rotated texture coordinates make the row offset primary.
        // A post diagonally across that row can contain the fourth piece of a continuous mesh corner.
        if (!state.getValue(FACING).getAxis().isHorizontal() || primary == null || primary.getAxis() != Direction.Axis.Y
                || secondary == null || !(other.getBlock() instanceof IndustrialSteelPostBlock)) return false;
        var stacked = level.getBlockState(pos.relative(primary));
        return IndustrialSteelSheetBlock.isCoplanar(state, stacked)
                && SteelSheetPostConnections.between(other, stacked, secondary.getOpposite()) != null;
    }

    CTSpriteShiftEntry sheetShift() {
        return shift;
    }

    int extensionTile(boolean above, boolean below) {
        var context = new CTContext();
        // The sheet's rotated UVs map the texture's up/down borders to the lateral edges in-world.
        context.up = context.down = true;
        context.left = context.topLeft = context.bottomLeft = above;
        context.right = context.topRight = context.bottomRight = below;
        return shift.getType().getTextureIndex(context);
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
