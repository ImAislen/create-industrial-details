package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoods;
import com.aislen.createindustrialdetails.content.block.conveyor.DiagonalHoodSpaces;
import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoodAccess;
import com.aislen.createindustrialdetails.content.block.conveyor.HoodMaterial;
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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class ConveyorHoodModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<HoodModelData> HOOD = new ModelProperty<>();
    private static final List<String> MODELS = List.of(
            "conveyor_hood", "extended_lower", "conveyor_hood_diagonal_middle", "conveyor_hood_diagonal_extended");
    private final Map<HoodMaterial, Geometry> geometry;
    private final Direction downhill;
    private final boolean cased;
    private final boolean alongX;

    private ConveyorHoodModel(BakedModel original, Map<HoodMaterial, Geometry> geometry, BlockState state) {
        super(original);
        this.geometry = geometry;
        downhill = DiagonalHoodSpaces.diagonal(state) ? DiagonalHoodSpaces.downhill(state) : null;
        cased = state.getValue(BeltBlock.CASING);
        alongX = BeltHoods.axis(state) == Direction.Axis.X;
    }

    private static ModelResourceLocation model(HoodMaterial material, String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID,
                "block/" + material.getSerializedName() + "/conveyor_hood/" + name));
    }

    static void register(ModelEvent.RegisterAdditional event) {
        for (HoodMaterial material : HoodMaterial.values()) {
            for (String name : MODELS) event.register(model(material, name));
        }
    }

    static void wrapBelts(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        var baked = new EnumMap<HoodMaterial, Geometry>(HoodMaterial.class);
        for (HoodMaterial material : HoodMaterial.values()) {
            baked.put(material, bakeGeometry(models, material));
        }
        var geometry = Map.copyOf(baked);
        for (BlockState state : AllBlocks.BELT.get().getStateDefinition().getPossibleStates()) {
            if (!BeltHoods.supported(state)) continue;
            models.computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                    (key, original) -> new ConveyorHoodModel(original, geometry, state));
        }
    }

    private static Geometry bakeGeometry(Map<ModelResourceLocation, BakedModel> models, HoodMaterial material) {
        RandomSource random = RandomSource.create(0);
        var standardModel = Objects.requireNonNull(models.get(model(material, "conveyor_hood")));
        var layer = material == HoodMaterial.PERFORATED_INDUSTRIAL_STEEL ? RenderType.cutout() : RenderType.solid();
        List<BakedQuad> standard = List.copyOf(standardModel.getQuads(null, null, random));
        List<BakedQuad> extended = List.copyOf(Objects.requireNonNull(models.get(model(material, "extended_lower")))
                .getQuads(null, null, random));
        var panels = new Panels(standard, rotate(standard), extended, rotate(extended));
        var diagonal = new EnumMap<Direction, List<List<BakedQuad>>>(Direction.class);
        var shortPanels = Objects.requireNonNull(models.get(model(material, "conveyor_hood_diagonal_middle")))
                .getQuads(null, null, random);
        var tallPanels = Objects.requireNonNull(models.get(model(material, "conveyor_hood_diagonal_extended")))
                .getQuads(null, null, random);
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
        return new Geometry(panels, Map.copyOf(diagonal), layer, ChunkRenderTypeSet.of(layer));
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
        if (!(level.getBlockEntity(pos) instanceof BeltHoodAccess hood)) return original;
        int height = hood.cidHoodHeight();
        if (height == 0) return original;
        var material = hood.cidHoodMaterial();
        if (material == null) return original;
        if (downhill != null) {
            height += 3 * adjacentHeight(level, pos.relative(downhill).below());
            height += 9 * adjacentHeight(level, pos.relative(downhill.getOpposite()).above());
        }
        return original.derive().with(HOOD, new HoodModelData(material, height)).build();
    }

    private int adjacentHeight(BlockAndTintGetter level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return DiagonalHoodSpaces.diagonal(state) && DiagonalHoodSpaces.downhill(state) == downhill
                ? BeltHoods.height(level, pos) : 0;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        var base = cased ? super.getRenderTypes(state, random, data) : ChunkRenderTypeSet.none();
        var hood = data.get(HOOD);
        return hood == null ? base : ChunkRenderTypeSet.union(base, geometry.get(hood.material()).layers());
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
        // Some of the native casing models return quads regardless of the layer passed to getQuads.
        boolean casingLayer = cased && (layer == null || super.getRenderTypes(state, random, data).contains(layer));
        var base = casingLayer ? super.getQuads(state, side, random, data, layer) : List.<BakedQuad>of();
        var hoodData = data.get(HOOD);
        if (side != null || hoodData == null) return base;
        var models = geometry.get(hoodData.material());
        if (layer != null && layer != models.layer()) return base;
        var panels = models.panels();
        var hood = downhill != null ? models.diagonal().get(downhill).get(hoodData.variant())
                : hoodData.variant() == 1 ? (alongX ? panels.standardX : panels.standardZ)
                : (alongX ? panels.extendedX : panels.extendedZ);
        if (base.isEmpty()) return hood;
        var combined = new ArrayList<BakedQuad>(base.size() + hood.size());
        combined.addAll(base);
        combined.addAll(hood);
        return combined;
    }

    private record Panels(List<BakedQuad> standardZ, List<BakedQuad> standardX,
                          List<BakedQuad> extendedZ, List<BakedQuad> extendedX) {}
    private record Geometry(Panels panels, Map<Direction, List<List<BakedQuad>>> diagonal,
                            RenderType layer, ChunkRenderTypeSet layers) {}
    private record HoodModelData(HoodMaterial material, int variant) {}
}
