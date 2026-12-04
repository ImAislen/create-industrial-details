package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussHousing;
import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussFramework;
import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussFramework.Cell;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.ExtendedBlockModelDeserializer;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.textures.UnitTextureAtlasSprite;

import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class IndustrialSteelTrussModelChecks {
    private static final double EPSILON = 1e-5;
    private static final RandomSource RANDOM = RandomSource.create();

    public static void main(String[] args) throws Exception {
        var baked = bakeAsset();
        var frame = allQuads(baked.geometry(0, 0, 0));
        var complete = allQuads(baked.geometry(0, TrussHousing.ALL_FACES, 0));
        require(complete.size() - frame.size() == 72, "The isolated model contains exactly two six-sided braces per face");
        require(frame.size() == 72, "Rail and corner contact faces are omitted from the isolated frame");
        require(baked.getQuads(null, null, RANDOM, ModelData.EMPTY, null).size() == complete.size(),
                "Inventory uses the complete model");
        for (var quad : complete) {
            for (int vertex = 0; vertex < 4; vertex++) {
                Vec3 point = BakedQuadHelper.getXYZ(quad.getVertices(), vertex);
                require(point.x >= -EPSILON && point.x <= 1 + EPSILON && point.y >= -EPSILON && point.y <= 1 + EPSILON
                        && point.z >= -EPSILON && point.z <= 1 + EPSILON, "Source geometry stays within the block");
            }
        }

        for (Direction face : Direction.values()) {
            int connected = TrussHousing.faceBit(face);
            var withBraces = baked.geometry(connected, TrussHousing.ALL_FACES & ~connected, 0);
            var withoutBraces = baked.geometry(connected, 0, 0);
            require(allQuads(withBraces).size() - allQuads(withoutBraces).size() == 60,
                    "Joining " + face + " removes exactly its two diagonal beams");
            require(withoutBraces.quads(face).isEmpty(), "Symmetric seam has no coincident caps on " + face);
        }
        var joined = allQuads(baked.geometry(TrussHousing.faceBit(Direction.EAST), 0, 0));
        BakedQuad fullRail = findRailSide(frame, 14);
        BakedQuad halfRail = findRailSide(joined, 15);
        require(uvSpan(fullRail) > EPSILON && Math.abs(uvSpan(halfRail) * 2 - uvSpan(fullRail)) < EPSILON,
                "The half-width shared rail keeps the supplied UV density");

        // Where an east-west run gains a north branch, the two pieces of the east seam differ in width.
        int east = TrussHousing.faceBit(Direction.EAST);
        int west = TrussHousing.faceBit(Direction.WEST);
        int north = TrussHousing.faceBit(Direction.NORTH);
        int northwest = edgeBit(Direction.NORTH, Direction.WEST);
        int northeast = edgeBit(Direction.NORTH, Direction.EAST);
        var left = baked.geometry(east | north, 0, 0);
        var right = baked.geometry(west, 0, northwest);
        checkSeam(left, right, Direction.EAST, true);
        checkSeam(baked.geometry(east | north, 0, northeast), baked.geometry(west | north, 0, northwest),
                Direction.EAST, false);
        require(left == baked.geometry(east | north, 0, 0), "Identical compiled layouts share the same mesh");
        for (int connected = 0; connected <= TrussHousing.ALL_FACES; connected++) {
            checkFrameworkCoverage(baked.geometry(connected, 0, 0), connected);
        }
        System.out.println("Truss geometry checks passed");
    }

    private static void checkFrameworkCoverage(IndustrialSteelTrussModel.Mesh mesh, int connected) {
        for (Direction face : Direction.values()) {
            var axis = face.getAxis();
            var faces = allQuads(mesh).stream().filter(quad -> quad.getDirection() == face)
                    .map(quad -> new double[]{min(quad, Direction.Axis.X), min(quad, Direction.Axis.Y), min(quad, Direction.Axis.Z),
                            max(quad, Direction.Axis.X), max(quad, Direction.Axis.Y), max(quad, Direction.Axis.Z)}).toList();
            for (int x = 0; x <= TrussFramework.LAST; x++) {
                for (int y = 0; y <= TrussFramework.LAST; y++) {
                    for (int z = 0; z <= TrussFramework.LAST; z++) {
                        var cell = new Cell(x, y, z);
                        var next = cell.relative(face);
                        boolean seamed = next.outside() && (connected & TrussHousing.faceBit(face)) != 0;
                        boolean covered = seamed ? cell.across(face).occupied(TrussHousing.faceBit(face.getOpposite()))
                                : next.occupied(connected);
                        int expected = cell.occupied(connected) && !covered ? 1 : 0;
                        double[] sample = {midpoint(x), midpoint(y), midpoint(z)};
                        int plane = cell.along(axis) + (face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
                        sample[axis.ordinal()] = TrussFramework.boundary(plane) / 16.0;
                        int matches = 0;
                        for (double[] bounds : faces) {
                            if (inside(bounds, sample)) matches++;
                        }
                        require(matches == expected, "Framework has a gap or duplicate for mask " + connected + " at " + cell + " " + face);
                    }
                }
            }
        }
    }

    private static boolean inside(double[] bounds, double[] sample) {
        for (int i = 0; i < sample.length; i++) {
            if (sample[i] < bounds[i] - EPSILON || sample[i] > bounds[i + 3] + EPSILON) return false;
        }
        return true;
    }

    private static double midpoint(int cell) {
        return (TrussFramework.boundary(cell) + TrussFramework.boundary(cell + 1)) / 32.0;
    }

    private static IndustrialSteelTrussModel bakeAsset() throws Exception {
        var path = "/assets/create_industrial_details/models/block/industrial_steel/industrial_steel_truss_block/industrial_steel_truss_block.json";
        try (var reader = new InputStreamReader(IndustrialSteelTrussModelChecks.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            var json = JsonParser.parseReader(reader).getAsJsonObject();
            json.remove("loader");
            var metadata = BlockModel.fromString(json.toString());
            var geometry = IndustrialSteelTrussGeometry.read(json, new JsonDeserializationContext() {
                @Override
                public <T> T deserialize(JsonElement json, Type type) {
                    return ExtendedBlockModelDeserializer.INSTANCE.fromJson(json, type);
                }
            });
            return (IndustrialSteelTrussModel) geometry.bake(metadata.customData, null, material -> {
                require(material.texture().toString().equals("create_industrial_details:block/industrial_steel/industrial_steel_truss_block"),
                        "All truss faces and the particle sprite use the shipped texture");
                return UnitTextureAtlasSprite.INSTANCE;
            }, BlockModelRotation.X0_Y0, ItemOverrides.EMPTY);
        }
    }

    private static int edgeBit(Direction first, Direction second) {
        int index = 0;
        for (Direction a : Direction.values()) {
            for (Direction b : Direction.values()) {
                if (a.ordinal() >= b.ordinal() || a.getAxis() == b.getAxis()) continue;
                if (a == first && b == second) return 1 << index;
                index++;
            }
        }
        throw new AssertionError("Invalid test edge");
    }

    private static void checkSeam(IndustrialSteelTrussModel.Mesh a, IndustrialSteelTrussModel.Mesh b,
                                  Direction face, boolean lip) {
        var first = a.quads(face);
        var second = b.quads(face.getOpposite());
        require((!first.isEmpty() || !second.isEmpty()) == lip, "Seam caps exist only where the opposite frame leaves a lip");
        for (BakedQuad left : first) {
            for (BakedQuad right : second) {
                boolean overlap = true;
                for (Direction.Axis axis : Direction.Axis.values()) {
                    if (axis == face.getAxis()) continue;
                    overlap &= Math.min(max(left, axis), max(right, axis)) - Math.max(min(left, axis), min(right, axis)) > EPSILON;
                }
                require(!overlap, "Opposite seam caps do not overlap");
            }
        }
    }

    private static BakedQuad findRailSide(List<BakedQuad> quads, int x) {
        return quads.stream().filter(quad -> quad.getDirection() == Direction.NORTH
                && Math.abs(min(quad, Direction.Axis.X) * 16 - x) < EPSILON
                && Math.abs(min(quad, Direction.Axis.Y) * 16 - 2) < EPSILON
                && Math.abs(max(quad, Direction.Axis.Y) * 16 - 14) < EPSILON
                && max(quad, Direction.Axis.Z) < .5).findFirst().orElseThrow();
    }

    private static double uvSpan(BakedQuad quad) {
        var data = quad.getVertices();
        for (int vertex = 1; vertex < 4; vertex++) {
            Vec3 delta = BakedQuadHelper.getXYZ(data, vertex).subtract(BakedQuadHelper.getXYZ(data, 0));
            if (Math.abs(delta.y) < EPSILON && Math.abs(delta.x) > EPSILON) {
                return Math.abs(BakedQuadHelper.getU(data, vertex) - BakedQuadHelper.getU(data, 0))
                        + Math.abs(BakedQuadHelper.getV(data, vertex) - BakedQuadHelper.getV(data, 0));
            }
        }
        throw new AssertionError("Missing the width edge of a rail quad");
    }

    private static double min(BakedQuad quad, Direction.Axis axis) {
        double min = Double.POSITIVE_INFINITY;
        for (int i = 0; i < 4; i++) min = Math.min(min, BakedQuadHelper.getXYZ(quad.getVertices(), i).get(axis));
        return min;
    }

    private static double max(BakedQuad quad, Direction.Axis axis) {
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < 4; i++) max = Math.max(max, BakedQuadHelper.getXYZ(quad.getVertices(), i).get(axis));
        return max;
    }

    private static List<BakedQuad> allQuads(IndustrialSteelTrussModel.Mesh mesh) {
        List<BakedQuad> quads = new ArrayList<>(mesh.quads(null));
        for (Direction face : Direction.values()) quads.addAll(mesh.quads(face));
        return quads;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
