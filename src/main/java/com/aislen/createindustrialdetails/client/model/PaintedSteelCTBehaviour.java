package com.aislen.createindustrialdetails.client.model;

import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

final class PaintedSteelCTBehaviour extends ConnectedTextureBehaviour.Base {
    private final CTSpriteShiftEntry shift;

    PaintedSteelCTBehaviour(ResourceLocation texture) {
        shift = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL, texture, texture.withSuffix("_connected"));
    }

    @Override
    public CTSpriteShiftEntry getShift(BlockState state, Direction face, TextureAtlasSprite sprite) {
        return shift;
    }

    @Override
    public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter level, BlockPos pos,
                              BlockPos otherPos, Direction face) {
        return state == level.getBlockState(otherPos) && super.connectsTo(state, other, level, pos, otherPos, face);
    }
}
