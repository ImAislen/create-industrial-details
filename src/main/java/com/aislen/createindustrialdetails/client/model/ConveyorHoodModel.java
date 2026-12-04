package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoods;
import com.aislen.createindustrialdetails.content.block.conveyor.DiagonalHoodSpaces;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import com.mojang.math.Transformation;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

final class ConveyorHoodModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<Integer> HEIGHT = new ModelProperty<>();
    private static final ChunkRenderTypeSet SOLID = ChunkRenderTypeSet.of(RenderType.solid());
    private static final String MODEL_DIRECTORY = "block/industrial_steel/conveyor_hood/";
    private static final ModelResourceLocation STANDARD = model("conveyor_hood");
    private static final ModelResourceLocation EXTENDED = model("extended_lower");
    private static final ModelResourceLocation DIAGONAL = model("conveyor_hood_diagonal_middle");
    private static final ModelResourceLocation DIAGONAL_EXTENDED = model("conveyor_hood_diagonal_extended");
    private final Panels panels;
    private final List<List<BakedQuad>> diagonalVariants;
    private final Direction downhill;
    private final boolean cased;
    private final boolean alongX;

    private ConveyorHoodModel(BakedModel original, Panels panels, List<List<BakedQuad>> diagonalVariants, BlockState state) {
        super(original);
        this.panels = panels;
        this.diagonalVariants = diagonalVariants;
        downhill = diagonalVariants == null ? null : DiagonalHoodSpaces.downhill(state);
        cased = state.getValue(BeltBlock.CASING);
        alongX = BeltHoods.axis(state) == Direction.Axis.X;
    }

    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("create_industrial_details", MODEL_DIRECTORY + name));
    }

    static void register(ModelEvent.RegisterAdditional event) {
        event.register(STANDARD);
        event.register(EXTENDED);
        event.register(DIAGONAL);
        event.register(DIAGONAL_EXTENDED);
    }

    static void wrapBelts(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        RandomSource random = RandomSource.create(0);
        List<BakedQuad> standard = List.copyOf(Objects.requireNonNull(models.get(STANDARD)).getQuads(null, null, random));
        List<BakedQuad> extended = List.copyOf(Objects.requireNonNull(models.get(EXTENDED)).getQuads(null, null, random));
        var panels = new Panels(standard, rotate(standard), extended, rotate(extended));
        var diagonal = new java.util.EnumMap<Direction, List<List<BakedQuad>>>(Direction.class);
        var shortPanels = Objects.requireNonNull(models.get(DIAGONAL)).getQuads(null, null, random);
        var tallPanels = Objects.requireNonNull(models.get(DIAGONAL_EXTENDED)).getQuads(null, null, random);
        for (Direction downhill : Direction.Plane.HORIZONTAL) {
            var variants = new ArrayList<List<BakedQuad>>();
            for (int key = 0; key < 27; key++) {
                int height = key % 3;
                int lower = (key / 3) % 3;
                int upper = key / 9;
                var source = height == 1 ? shortPanels : tallPanels;
                var selected = source.stream().filter(quad -> keepDiagonalFace(quad, height, lower, upper)).toList();
                variants.add(rotate(selected, downhill));
            }
            diagonal.put(downhill, List.copyOf(variants));
        }
        for (BlockState state : AllBlocks.BELT.get().getStateDefinition().getPossibleStates()) {
            if (!BeltHoods.supported(state)) continue;
            models.computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                    (key, original) -> new ConveyorHoodModel(original, panels,
                            DiagonalHoodSpaces.diagonal(state) ? diagonal.get(DiagonalHoodSpaces.downhill(state)) : null, state));
        }
    }

    private static boolean keepDiagonalFace(BakedQuad quad, int height, int lower, int upper) {
        double end = 0;
        double minX = 1;
        double maxX = 0;
        double minHeight = Double.POSITIVE_INFINITY;
        for (int i = 0; i < 4; i++) {
            var point = BakedQuadHelper.getXYZ(quad.getVertices(), i);
            double longitudinal = point.z - point.y;
            if (Math.abs(Math.abs(longitudinal) - 1) > 1e-4 || i > 0 && Math.signum(longitudinal) != end) return true;
            end = Math.signum(longitudinal);
            minX = Math.min(minX, point.x);
            maxX = Math.max(maxX, point.x);
            minHeight = Math.min(minHeight, point.y + point.z);
        }
        int neighbor = end > 0 ? lower : upper;
        boolean roof = maxX - minX > .5;
        if (roof) return neighbor != height;
        return minHeight >= 1 + Math.sqrt(2) / 2 - 1e-4 ? neighbor < 2 : neighbor == 0;
    }

    private static List<BakedQuad> rotate(List<BakedQuad> quads) {
        return rotate(quads, Direction.WEST);
    }

    private static List<BakedQuad> rotate(List<BakedQuad> quads, Direction downhill) {
        if (downhill == Direction.SOUTH) return quads;
        var matrix = new Matrix4f().translation(.5f, 0, .5f)
                .rotateY(-(float) Math.toRadians(downhill.toYRot())).translate(-.5f, 0, -.5f);
        var transform = QuadTransformers.applying(new Transformation(matrix));
        return quads.stream().map(quad -> {
            var rotated = new BakedQuad(quad.getVertices().clone(), quad.getTintIndex(), Direction.rotate(matrix, quad.getDirection()),
                    quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
            transform.processInPlace(rotated);
            return rotated;
        }).toList();
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        ModelData original = super.getModelData(level, pos, state, data);
        int height = BeltHoods.height(level, pos);
        if (height == 0) return original;
        if (downhill != null) {
            height += 3 * adjacentHeight(level, pos.relative(downhill).below());
            height += 9 * adjacentHeight(level, pos.relative(downhill.getOpposite()).above());
        }
        return original.derive().with(HEIGHT, height).build();
    }

    private int adjacentHeight(BlockAndTintGetter level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return DiagonalHoodSpaces.diagonal(state) && DiagonalHoodSpaces.downhill(state) == downhill
                ? BeltHoods.height(level, pos) : 0;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        var base = cased ? super.getRenderTypes(state, random, data) : ChunkRenderTypeSet.none();
        return data.has(HEIGHT) ? ChunkRenderTypeSet.union(base, SOLID) : base;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
        // Some of the native casing models return quads regardless of the layer passed to getQuads.
        boolean casingLayer = cased && (layer == null || super.getRenderTypes(state, random, data).contains(layer));
        var base = casingLayer ? super.getQuads(state, side, random, data, layer) : List.<BakedQuad>of();
        Integer height = data.get(HEIGHT);
        if (side != null || height == null || layer != null && layer != RenderType.solid()) return base;
        var hood = diagonalVariants != null ? diagonalVariants.get(height)
                : height == 1 ? (alongX ? panels.standardX : panels.standardZ)
                : (alongX ? panels.extendedX : panels.extendedZ);
        if (base.isEmpty()) return hood;
        var combined = new ArrayList<BakedQuad>(base.size() + hood.size());
        combined.addAll(base);
        combined.addAll(hood);
        return combined;
    }

    private record Panels(List<BakedQuad> standardZ, List<BakedQuad> standardX,
                          List<BakedQuad> extendedZ, List<BakedQuad> extendedX) {}
}
