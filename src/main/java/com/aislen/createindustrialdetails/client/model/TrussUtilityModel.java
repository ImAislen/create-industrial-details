package com.aislen.createindustrialdetails.client.model;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.List;

/** Composes the shared static truss mesh with Create's copper or glass pipe models. */
final class TrussUtilityModel extends BakedModelWrapper<BakedModel> {
    private final BakedModel pipe;

    TrussUtilityModel(BakedModel frame, BakedModel pipe) {
        super(frame);
        this.pipe = new ServiceTrenchPipeModel(pipe);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        return pipe.getModelData(level, pos, state, super.getModelData(level, pos, state, data));
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        return ChunkRenderTypeSet.union(super.getRenderTypes(state, random, data), pipe.getRenderTypes(state, random, data));
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return getQuads(state, side, random, ModelData.EMPTY, null);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
        List<BakedQuad> frame = super.getQuads(state, side, random, data, layer);
        if (state == null) return frame;
        List<BakedQuad> utility = pipe.getQuads(state, side, random, data, layer);
        if (frame.isEmpty()) return utility;
        if (utility.isEmpty()) return frame;
        var combined = new ArrayList<BakedQuad>(frame.size() + utility.size());
        combined.addAll(frame);
        combined.addAll(utility);
        return combined;
    }
}
