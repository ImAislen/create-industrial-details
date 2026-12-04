package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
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
import org.jetbrains.annotations.Nullable;

final class SmoothGalvanizedSteelCTBehaviour extends ConnectedTextureBehaviour.Base {
    private static final CTSpriteShiftEntry[] SHIFTS = {
            createShift(""), createShift("_90"), createShift("_180"), createShift("_270")
    };

    private static CTSpriteShiftEntry createShift(String suffix) {
        String path = "block/galvanized_steel/smooth/smooth_galvanized_steel_block" + suffix;
        return CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
                ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID, path),
                ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID, path + "_connected"));
    }

    @Override
    public @Nullable CTSpriteShiftEntry getShift(BlockState state, Direction face, @Nullable TextureAtlasSprite sprite) {
        if (sprite == null) {
            // Create gathers the same connection context for every mottling variant.
            return SHIFTS[0];
        }
        for (CTSpriteShiftEntry shift : SHIFTS) {
            if (sprite == shift.getOriginal()) {
                return shift;
            }
        }
        return null;
    }

    @Override
    public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter level, BlockPos pos,
                              BlockPos otherPos, Direction face) {
        // A Copycat can report this material as its appearance, but is not part of the smooth steel surface.
        return level.getBlockState(otherPos).is(state.getBlock())
                && super.connectsTo(state, other, level, pos, otherPos, face);
    }
}
