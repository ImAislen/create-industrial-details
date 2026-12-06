package com.aislen.createindustrialdetails.client.model;

import com.simibubi.create.foundation.model.BakedQuadHelper;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.List;

final class SteelPostFinishModel extends BakedModelWrapper<BakedModel> {
    private final TextureAtlasSprite texture;
    private final List<BakedQuad> faces;

    SteelPostFinishModel(BakedModel original, BlockState state, TextureAtlasSprite texture) {
        super(original);
        this.texture = texture;
        // All shared multipart post components use unculled faces. Re-map once on resource reload.
        faces = original.getQuads(state, null, RandomSource.create(0)).stream().map(quad -> retexture(quad, texture)).toList();
    }

    static BakedQuad retexture(BakedQuad quad, TextureAtlasSprite texture) {
        var source = quad.getSprite();
        var vertices = quad.getVertices().clone();
        for (int vertex = 0; vertex < 4; vertex++) {
            float u = (BakedQuadHelper.getU(vertices, vertex) - source.getU0()) / (source.getU1() - source.getU0());
            float v = (BakedQuadHelper.getV(vertices, vertex) - source.getV0()) / (source.getV1() - source.getV0());
            BakedQuadHelper.setU(vertices, vertex, texture.getU(u));
            BakedQuadHelper.setV(vertices, vertex, texture.getV(v));
        }
        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), texture, quad.isShade(), quad.hasAmbientOcclusion());
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return side == null ? faces : List.of();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
        return getQuads(state, side, random);
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return texture;
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        return texture;
    }
}
