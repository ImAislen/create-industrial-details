package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelRailingBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelRailingGeometry;
import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelRailingBundleBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelRailingGeometry.Run;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class SteelRailingModel extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<List<BakedQuad>> MESH = new ModelProperty<>();
    private static final SteelRailingGeometry.Layout[][][] STANDALONE = standaloneLayouts();
    private final Baker baker;
    private final TextureAtlasSprite texture;

    private SteelRailingModel(BakedModel original, Baker baker, TextureAtlasSprite texture) {
        super(original);
        this.baker = baker;
        this.texture = texture;
    }

    static void register(ModelEvent.RegisterAdditional event) {
        for (var part : Part.values()) event.register(part.model());
    }

    static Baker wrap(Map<ModelResourceLocation, BakedModel> models) {
        var templates = new EnumMap<Part, List<BakedQuad>>(Part.class);
        var random = RandomSource.create(0);
        for (var part : Part.values()) templates.put(part, List.copyOf(models.get(part.model()).getQuads(null, null, random)));
        var materials = new IdentityHashMap<IndustrialSteelRailingBlock, TextureAtlasSprite>();
        for (var railing : ModBlocks.steelRailings()) {
            var item = models.get(ModelResourceLocation.inventory(BuiltInRegistries.ITEM.getKey(railing.asItem())));
            materials.put(railing, item.getParticleIcon());
        }
        var baker = new Baker(Map.copyOf(materials), Map.copyOf(templates));
        materials.forEach((railing, texture) -> {
            var base = models.get(BlockModelShaper.stateToModelLocation(railing.defaultBlockState()));
            var wrapped = new SteelRailingModel(base, baker, texture);
            for (var state : railing.getStateDefinition().getPossibleStates())
                models.put(BlockModelShaper.stateToModelLocation(state), wrapped);
        });
        var bundle = ModBlocks.STEEL_RAILING_BUNDLE.get();
        var base = models.get(BlockModelShaper.stateToModelLocation(bundle.defaultBlockState()));
        var wrapped = new SteelRailingModel(base, baker, materials.get(ModBlocks.INDUSTRIAL_STEEL_RAILING.get()));
        for (var state : bundle.getStateDefinition().getPossibleStates())
            models.put(BlockModelShaper.stateToModelLocation(state), wrapped);
        return baker;
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter world, BlockPos pos, BlockState state, ModelData data) {
        if (!(state.getBlock() instanceof SteelRailingBundleBlock))
            return data.derive().with(MESH, baker.layout((IndustrialSteelRailingBlock) state.getBlock(),
                    SteelRailingGeometry.layout(world, pos, state))).build();
        var quads = new ArrayList<BakedQuad>();
        for (var layer : SteelRailingGeometry.layers(world, pos)) {
            var finish = (IndustrialSteelRailingBlock) layer.state().getBlock();
            quads.addAll(baker.layouts.getUnchecked(new ModelKey(finish,
                    SteelRailingGeometry.layout(world, pos, layer), layer.lowered())));
        }
        return data.derive().with(MESH, List.copyOf(quads)).build();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
        var mesh = data.get(MESH);
        if (mesh == null && state != null && !(state.getBlock() instanceof SteelRailingBundleBlock) && side == null && (layer == null || layer == RenderType.solid())) {
            var axis = SteelRailingGeometry.axis(state);
            int depth = IndustrialSteelRailingBlock.depth(state);
            mesh = baker.layout((IndustrialSteelRailingBlock) state.getBlock(),
                    STANDALONE[axis == Direction.Axis.X ? 0 : 1][depth]
                            [state.getValue(IndustrialSteelRailingBlock.TOE_PLATE) ? 1 : 0]);
        }
        return mesh == null ? super.getQuads(state, side, random, data, layer)
                : side == null && (layer == null || layer == RenderType.solid()) ? mesh : List.of();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return getQuads(state, side, random, ModelData.EMPTY, null);
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return texture;
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        return texture;
    }

    private static SteelRailingGeometry.Layout[][][] standaloneLayouts() {
        var result = new SteelRailingGeometry.Layout[2][16][2];
        for (int direction = 0; direction < 2; direction++) {
            var axis = direction == 0 ? Direction.Axis.X : Direction.Axis.Z;
            for (int depth = 0; depth < 16; depth++) {
                for (int toe = 0; toe < 2; toe++) {
                    result[direction][depth][toe] = SteelRailingGeometry.standalone(axis, depth, toe != 0);
                }
            }
        }
        return result;
    }

    static final class Baker {
        private final Map<IndustrialSteelRailingBlock, TextureAtlasSprite> materials;
        private final Map<Part, List<BakedQuad>> templates;
        private final LoadingCache<Piece, List<BakedQuad>> pieces =
                CacheBuilder.newBuilder().maximumSize(8192).build(CacheLoader.from(this::buildPiece));
        private final LoadingCache<ModelKey, List<BakedQuad>> layouts =
                CacheBuilder.newBuilder().maximumSize(4096).build(CacheLoader.from(this::buildLayout));

        private Baker(Map<IndustrialSteelRailingBlock, TextureAtlasSprite> materials, Map<Part, List<BakedQuad>> templates) {
            this.materials = materials;
            this.templates = templates;
        }

        List<BakedQuad> layout(IndustrialSteelRailingBlock railing, SteelRailingGeometry.Layout layout) {
            return layouts.getUnchecked(new ModelKey(railing, layout, 0));
        }

        private List<BakedQuad> buildLayout(ModelKey key) {
            var quads = new ArrayList<BakedQuad>();
            var layout = key.layout();
            for (int pixel = 0; pixel < 16; pixel++) {
                if ((layout.supports() & (1 << pixel)) == 0) continue;
                var support = new Run(layout.axis(), layout.depth(), pixel, pixel + 1, false);
                quads.addAll(pieces.getUnchecked(new Piece(key.railing(), Part.SUPPORT, support)));

            }
            for (var run : layout.runs()) appendRun(quads, key.railing(), run);
            if (key.lowered() != 0) return transform(quads, new Matrix4f().translation(0, -key.lowered() / 16f, 0),
                    materials.get(key.railing()));
            return List.copyOf(quads);
        }

        void appendRun(List<BakedQuad> quads, IndustrialSteelRailingBlock railing, Run run) {
            if (run.empty()) return;
            var span = new Run(run.axis(), run.depth(), run.start(), run.end(), false);
            quads.addAll(pieces.getUnchecked(new Piece(railing, Part.TOP, span)));
            quads.addAll(pieces.getUnchecked(new Piece(railing, Part.MIDDLE, span)));
            if (run.toe()) quads.addAll(pieces.getUnchecked(new Piece(railing, Part.TOE, span)));
        }

        private List<BakedQuad> buildPiece(Piece key) {
            var part = key.part();
            var run = key.run();
            var source = templates.get(part);
            var material = materials.get(key.railing());
            var box = part.bounds;
            float scale = 1 / 16f;
            float depth = run.depth() * scale;
            if (part == Part.SUPPORT) {
                float start = run.start() * scale;
                var matrix = run.axis() == Direction.Axis.X ? new Matrix4f().translation(start, 0, depth)
                        : new Matrix4f().translation(depth, 0, start);
                return transform(source, matrix, material);
            }
            var cropped = CableCuboidQuads.crop(source, box,
                    new AABB(run.start() * scale, box.minY, box.minZ, run.end() * scale, box.maxY, box.maxZ));
            var matrix = run.axis() == Direction.Axis.X ? new Matrix4f().translation(0, 0, depth)
                    : new Matrix4f().translation(depth + scale, 0, 0).rotateY(-(float) Math.PI / 2);
            return transform(cropped, matrix, material);
        }

        private static List<BakedQuad> transform(List<BakedQuad> source, Matrix4f matrix, TextureAtlasSprite material) {
            var transformer = QuadTransformers.applying(new Transformation(matrix));
            return source.stream().map(quad -> {
                var recolored = SteelPostFinishModel.retexture(quad, material);
                var rotated = new BakedQuad(recolored.getVertices(), quad.getTintIndex(), Direction.rotate(matrix, quad.getDirection()),
                        material, quad.isShade(), quad.hasAmbientOcclusion());
                transformer.processInPlace(rotated);
                return rotated;
            }).toList();
        }
    }

    private enum Part {
        TOP("top", new AABB(0, 15 / 16.0, 0, 1, 1, 1 / 16.0)),
        MIDDLE("middle", new AABB(0, 9 / 16.0, .25 / 16, 1, 9.5 / 16, .75 / 16)),
        TOE("toe", new AABB(0, 1 / 16.0, 0, 1, 3 / 16.0, 1 / 16.0)),
        SUPPORT("support", null);

        private final String name;
        private final AABB bounds;

        Part(String name, AABB bounds) {
            this.name = name;
            this.bounds = bounds;
        }

        ModelResourceLocation model() {
            return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CreateIndustrialDetails.MOD_ID,
                    "block/industrial_steel/railing/parts/" + name));
        }
    }

    private record Piece(IndustrialSteelRailingBlock railing, Part part, Run run) {}
    private record ModelKey(IndustrialSteelRailingBlock railing, SteelRailingGeometry.Layout layout, int lowered) {}
}
