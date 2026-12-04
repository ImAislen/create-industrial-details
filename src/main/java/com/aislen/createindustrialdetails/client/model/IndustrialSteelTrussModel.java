package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.IndustrialSteelTrussBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussHousing;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

import java.util.ArrayList;
import java.util.List;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussHousing.faceBit;

final class IndustrialSteelTrussModel extends BakedModelWrapper<BakedModel> {
    static final int ALL_BRACES = TrussHousing.ALL_FACES;
    private static final Direction[] FACES = Direction.values();
    private static final List<Edge> EDGES = edges();
    private static final ModelProperty<Mesh> GEOMETRY = new ModelProperty<>();
    private final LoadingCache<Integer, ModelData> layouts;

    IndustrialSteelTrussModel(BakedModel original, List<TrussFrameworkSurface> framework, List<List<BakedQuad>> braces) {
        super(original);
        var bakedFramework = List.copyOf(framework);
        var bakedBraces = braces.stream().map(List::copyOf).toList();
        layouts = CacheBuilder.newBuilder().maximumSize(729).build(CacheLoader.from(key -> {
            var mesh = mesh(bakedFramework, bakedBraces, key & ALL_BRACES, (key >>> 6) & ALL_BRACES, key >>> 12);
            return ModelData.builder().with(GEOMETRY, mesh).build();
        }));
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        int connected = IndustrialSteelTrussBlock.connectedFaces(level, pos);
        int visible = IndustrialSteelTrussBlock.visibleBraces(TrussHousing.manualBraces(state), connected, TrussHousing.infrastructureFaces(state));
        int edges = 0;
        if (connected != 0) {
            var neighbour = new BlockPos.MutableBlockPos();
            for (int i = 0; i < EDGES.size(); i++) {
                Edge edge = EDGES.get(i);
                if ((connected & (faceBit(edge.first) | faceBit(edge.second))) != 0
                        && TrussHousing.isTruss(level.getBlockState(neighbour.setWithOffset(pos, edge.first).move(edge.second)))) {
                    edges |= 1 << i;
                }
            }
        }
        // Vanilla dirties render sections within one block on every axis, including these seam diagonals.
        ModelData layout = layout(connected, visible, edges);
        return data == ModelData.EMPTY ? layout : data.derive().with(GEOMETRY, layout.get(GEOMETRY)).build();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return getQuads(state, side, random, ModelData.EMPTY, null);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
        if (state == null) return originalModel.getQuads(null, side, random);
        if (layer != null && layer != RenderType.solid()) return List.of();
        Mesh mesh = data.get(GEOMETRY);
        // Contraptions and other callers without a neighbourhood still respect the saved brace preferences.
        if (mesh == null) mesh = geometry(0, TrussHousing.manualBraces(state) & ~TrussHousing.infrastructureFaces(state), 0);
        return mesh.quads(side);
    }

    Mesh geometry(int connected, int visible, int edges) {
        return layout(connected, visible, edges).get(GEOMETRY);
    }

    private ModelData layout(int connected, int visible, int edges) {
        return layouts.getUnchecked(connected | (visible << 6) | (edges << 12));
    }

    static Mesh mesh(List<TrussFrameworkSurface> framework, List<List<BakedQuad>> braces,
                     int connected, int visible, int edges) {
        int[] adjacentConnections = new int[FACES.length];
        for (Direction face : FACES) adjacentConnections[face.ordinal()] = faceBit(face.getOpposite());
        for (int i = 0; i < EDGES.size(); i++) {
            if ((edges & (1 << i)) != 0) {
                Edge edge = EDGES.get(i);
                adjacentConnections[edge.first.ordinal()] |= faceBit(edge.second);
                adjacentConnections[edge.second.ordinal()] |= faceBit(edge.first);
            }
        }

        var sides = new ArrayList<List<BakedQuad>>();
        var interior = new ArrayList<BakedQuad>();
        for (Direction face : FACES) {
            sides.add(new ArrayList<>());
            if ((visible & faceBit(face)) != 0) interior.addAll(braces.get(face.ordinal()));
        }
        for (TrussFrameworkSurface surface : framework) {
            Direction face = surface.face();
            boolean joined = surface.boundary() && (connected & faceBit(face)) != 0;
            int mask = 0;
            for (int i = 0; i < surface.cells().size(); i++) {
                var cell = surface.cells().get(i);
                if (!cell.occupied(connected)) continue;
                // Keep any exposed lip at an asymmetric seam, but never emit the overlapping part of a cap.
                boolean covered = joined
                        ? cell.across(face).occupied(adjacentConnections[face.ordinal()])
                        : cell.relative(face).occupied(connected);
                if (!covered) mask |= 1 << i;
            }
            var output = surface.boundary() ? sides.get(face.ordinal()) : interior;
            output.addAll(surface.variants().get(mask));
        }
        return new Mesh(List.copyOf(interior), sides.stream().map(List::copyOf).toList());
    }

    private static List<Edge> edges() {
        var edges = new ArrayList<Edge>();
        for (Direction first : FACES) {
            for (Direction second : FACES) {
                if (first.ordinal() < second.ordinal() && first.getAxis() != second.getAxis()) {
                    edges.add(new Edge(first, second));
                }
            }
        }
        return List.copyOf(edges);
    }

    record Mesh(List<BakedQuad> interior, List<List<BakedQuad>> sides) {
        List<BakedQuad> quads(Direction side) {
            return side == null ? interior : sides.get(side.ordinal());
        }
    }

    private record Edge(Direction first, Direction second) {}
}
