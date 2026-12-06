package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelPostBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelRailingGeometry;
import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelSheetPostConnections;
import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelSheetPostConnections.Extension;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import com.simibubi.create.foundation.block.connected.CTModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class SteelPostSheetModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<List<BakedQuad>> SHEETS = new ModelProperty<>();
    private static final ModelProperty<List<BakedQuad>> RAILINGS = new ModelProperty<>();
    private static final ChunkRenderTypeSet CUTOUT = ChunkRenderTypeSet.of(RenderType.cutout());
    private final LoadingCache<Part, List<BakedQuad>> cache;
    private final SteelRailingModel.Baker railingBaker;

    private SteelPostSheetModel(BakedModel original, LoadingCache<Part, List<BakedQuad>> cache,
                                SteelRailingModel.Baker railingBaker) {
        super(original);
        this.cache = cache;
        this.railingBaker = railingBaker;
    }

    static void wrap(Map<ModelResourceLocation, BakedModel> models, SteelRailingModel.Baker railingBaker,
                     Map<IndustrialSteelSheetBlock, PerforatedSteelSheetCTBehaviour> perforated) {
        var templates = new HashMap<BlockState, List<BakedQuad>>();
        var random = RandomSource.create(0);
        for (var sheet : List.of(ModBlocks.PERFORATED_INDUSTRIAL_STEEL_SHEET.get(), ModBlocks.EXPANDED_INDUSTRIAL_STEEL_SHEET.get(),
                ModBlocks.PERFORATED_GALVANIZED_STEEL_SHEET.get(), ModBlocks.EXPANDED_GALVANIZED_STEEL_SHEET.get(),
                ModBlocks.PERFORATED_WEATHERED_GALVANIZED_STEEL_SHEET.get(),
                ModBlocks.EXPANDED_WEATHERED_GALVANIZED_STEEL_SHEET.get())) {
            var behaviour = perforated.get(sheet);
            for (var state : sheet.getStateDefinition().getPossibleStates()) {
                var location = BlockModelShaper.stateToModelLocation(state);
                var model = models.get(location);
                if (model == null) continue;
                if (state.getValue(IndustrialSteelSheetBlock.FACING).getAxis().isHorizontal()) {
                    var quads = new ArrayList<>(model.getQuads(state, null, random));
                    quads.addAll(model.getQuads(state, Direction.UP, random));
                    quads.addAll(model.getQuads(state, Direction.DOWN, random));
                    templates.put(state, List.copyOf(quads));
                }
                if (behaviour != null) models.put(location, new CTModel(model, behaviour));
            }
        }
        var cache = CacheBuilder.newBuilder().maximumSize(512).build(CacheLoader.from(
                (Part part) -> mesh(part, templates.getOrDefault(part.sheet(), List.of()), perforated.get(part.sheet().getBlock()))));
        for (var post : ModBlocks.steelPosts()) {
            var item = models.get(ModelResourceLocation.inventory(BuiltInRegistries.ITEM.getKey(post.asItem())));
            var texture = post == ModBlocks.INDUSTRIAL_STEEL_POST.get() || item == null ? null : item.getParticleIcon();
            var finished = new HashMap<BlockState, BakedModel>();
            for (var state : post.getStateDefinition().getPossibleStates()) {
                models.computeIfPresent(BlockModelShaper.stateToModelLocation(state), (location, original) -> {
                    var dry = state.setValue(IndustrialSteelPostBlock.WATERLOGGED, false);
                    var frame = texture == null ? original : finished.computeIfAbsent(dry,
                            ignored -> new SteelPostFinishModel(original, state, texture));
                    return new SteelPostSheetModel(frame, cache, railingBaker);
                });
            }
        }
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter world, BlockPos pos, BlockState state, ModelData data) {
        var original = super.getModelData(world, pos, state, data);
        var quads = new ArrayList<BakedQuad>();
        for (var direction : Direction.Plane.HORIZONTAL) {
            var sheetPos = pos.relative(direction);
            var sheet = SteelSheetPostConnections.neighbour(world, sheetPos);
            var extension = SteelSheetPostConnections.between(state, sheet, direction);
            if (extension == null) continue;
            int above = extension.perforated() ? continuingLength(world, pos.above(), sheetPos.above(), sheet, direction) : 0;
            int below = extension.perforated() ? continuingLength(world, pos.below(), sheetPos.below(), sheet, direction) : 0;
            quads.addAll(cache.getUnchecked(new Part(sheet, extension, above, below)));
        }
        var railings = new ArrayList<BakedQuad>();
        for (var extension : SteelRailingGeometry.atPost(world, pos, state))
            railingBaker.appendRun(railings, extension.railing(), extension.run());
        if (quads.isEmpty() && railings.isEmpty()) return original;
        var updated = original.derive();
        if (!quads.isEmpty()) updated.with(SHEETS, List.copyOf(quads));
        if (!railings.isEmpty()) updated.with(RAILINGS, List.copyOf(railings));
        return updated.build();
    }

    private static int continuingLength(BlockAndTintGetter world, BlockPos postPos, BlockPos sheetPos,
                                        BlockState sheet, Direction towardSheet) {
        var neighbour = SteelSheetPostConnections.neighbour(world, sheetPos);
        if (!IndustrialSteelSheetBlock.isCoplanar(sheet, neighbour)) return 0;
        var extension = SteelSheetPostConnections.between(SteelSheetPostConnections.neighbour(world, postPos),
                neighbour, towardSheet);
        return extension == null ? 0 : extension.length();
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        var original = super.getRenderTypes(state, random, data);
        return data.has(SHEETS) ? ChunkRenderTypeSet.union(original, CUTOUT) : original;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
        var original = layer == null || super.getRenderTypes(state, random, data).contains(layer)
                ? super.getQuads(state, side, random, data, layer) : List.<BakedQuad>of();
        if (side != null) return original;
        var quads = original;
        if (layer == null || layer == RenderType.cutout()) quads = append(quads, data.get(SHEETS));
        if (layer == null || layer == RenderType.solid()) quads = append(quads, data.get(RAILINGS));
        return quads;
    }

    private static List<BakedQuad> append(List<BakedQuad> original, List<BakedQuad> extra) {
        if (extra == null) return original;
        if (original.isEmpty()) return extra;
        var combined = new ArrayList<BakedQuad>(original.size() + extra.size());
        combined.addAll(original);
        combined.addAll(extra);
        return combined;
    }

    private static List<BakedQuad> mesh(Part part, List<BakedQuad> template, PerforatedSteelSheetCTBehaviour perforated) {
        var extension = part.extension();
        var original = bounds(extension, 16, 0, 16, true);
        var quads = new ArrayList<BakedQuad>();
        boolean trimFoot = extension.footLength() < extension.length();
        var main = bounds(extension, extension.length(), trimFoot ? 1 : 0, 16, false);
        for (var quad : template) {
            var face = quad.getDirection();
            if (face.getAxis() == extension.towardSheet().getAxis()) continue;
            if (face == Direction.UP || face == Direction.DOWN) {
                int length = face == Direction.UP ? extension.length() : extension.footLength();
                int covered = face == Direction.UP ? part.above() : part.below();
                if (length > covered) {
                    var cap = bounds(extension, length, 0, 16, false);
                    // Only the exposed part of the cap belongs in the mesh at a stacked joint.
                    var exposed = trimJoinedCap(cap, extension.towardSheet(), covered / 16.0);
                    quads.addAll(CableCuboidQuads.crop(List.of(quad), original, exposed));
                }
            } else {
                quads.addAll(CableCuboidQuads.crop(List.of(quad), original, main));
                if (trimFoot && extension.footLength() > 0) {
                    var lower = bounds(extension, extension.footLength(), 0, 1, false);
                    quads.addAll(CableCuboidQuads.crop(List.of(quad), original, lower));
                }
            }
        }
        if (perforated != null) {
            var shift = perforated.sheetShift();
            int tile = perforated.extensionTile(part.above() >= extension.length(), part.below() >= extension.length());
            for (var quad : quads) {
                if (!quad.getDirection().getAxis().isHorizontal()) continue;
                var vertices = quad.getVertices();
                for (int i = 0; i < 4; i++) {
                    BakedQuadHelper.setU(vertices, i, shift.getTargetU(BakedQuadHelper.getU(vertices, i), tile));
                    BakedQuadHelper.setV(vertices, i, shift.getTargetV(BakedQuadHelper.getV(vertices, i), tile));
                }
            }
        }
        return List.copyOf(quads);
    }

    private static AABB trimJoinedCap(AABB cap, Direction towardSheet, double covered) {
        return cap.contract(towardSheet.getStepX() * covered, 0, towardSheet.getStepZ() * covered);
    }

    private static AABB bounds(Extension extension, int length, int bottom, int top, boolean whole) {
        double low = whole || extension.towardSheet().getAxisDirection() == Direction.AxisDirection.NEGATIVE
                ? 0 : (16 - length) / 16.0;
        double high = low + length / 16.0;
        double depth = (extension.depth() + (extension.perforated() ? 0 : .5)) / 16;
        double far = depth + (extension.perforated() ? 1 / 16.0 : 0);
        return extension.towardSheet().getAxis() == Direction.Axis.X
                ? new AABB(low, bottom / 16.0, depth, high, top / 16.0, far)
                : new AABB(depth, bottom / 16.0, low, far, top / 16.0, high);
    }

    private record Part(BlockState sheet, Extension extension, int above, int below) {}
}
