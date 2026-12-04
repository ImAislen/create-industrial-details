package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussFramework;
import com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussFramework.Cell;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Baked rectangles on either an original framework face or a one-pixel cut parallel to it. */
record TrussFrameworkSurface(Direction face, boolean boundary, List<Cell> cells, List<List<BakedQuad>> variants) {
    private static final Axis[] AXES = Axis.values();

    static void bake(List<TrussFrameworkSurface> result, List<BakedQuad> member) {
        int[] min = {TrussFramework.LAST + 1, TrussFramework.LAST + 1, TrussFramework.LAST + 1};
        int[] max = new int[3];
        for (BakedQuad quad : member) {
            for (int vertex = 0; vertex < 4; vertex++) {
                Vec3 point = BakedQuadHelper.getXYZ(quad.getVertices(), vertex);
                for (Axis axis : AXES) {
                    int i = axis.ordinal();
                    int grid = gridIndex((int) Math.round(point.get(axis) * 16));
                    min[i] = Math.min(min[i], grid);
                    max[i] = Math.max(max[i], grid);
                }
            }
        }
        for (BakedQuad quad : member) {
            Direction face = quad.getDirection();
            int normal = face.getAxis().ordinal();
            int u = (normal + 1) % 3;
            int v = (normal + 2) % 3;
            boolean positive = face.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            for (int cell = min[normal]; cell < max[normal]; cell++) {
                int plane = positive ? cell + 1 : cell;
                int width = max[u] - min[u];
                int height = max[v] - min[v];
                var cells = new ArrayList<Cell>();
                for (int j = 0; j < height; j++) {
                    for (int i = 0; i < width; i++) {
                        int[] xyz = new int[3];
                        xyz[normal] = cell;
                        xyz[u] = min[u] + i;
                        xyz[v] = min[v] + j;
                        cells.add(new Cell(xyz[0], xyz[1], xyz[2]));
                    }
                }
                var variants = new ArrayList<List<BakedQuad>>();
                for (int mask = 0; mask < 1 << cells.size(); mask++) {
                    variants.add(rectangles(mask, width, height, quad, plane, u, v, min));
                }
                result.add(new TrussFrameworkSurface(face, plane == 0 || plane == TrussFramework.LAST + 1,
                        List.copyOf(cells), List.copyOf(variants)));
            }
        }
    }

    // A source piece spans at most two cells on either tangent axis. Rejoin tiles wherever they form a rectangle.
    private static List<BakedQuad> rectangles(int mask, int width, int height, BakedQuad source,
                                              int plane, int u, int v, int[] min) {
        List<BakedQuad> quads = new ArrayList<>();
        while (mask != 0) {
            int first = Integer.numberOfTrailingZeros(mask);
            int x = first % width;
            int y = first / width;
            int w = x == 0 && width == 2 && (mask & (1 << (first + 1))) != 0 ? 2 : 1;
            int row = ((1 << w) - 1) << first;
            int h = y == 0 && height == 2 && (mask & (row << width)) == (row << width) ? 2 : 1;
            mask &= ~(h == 2 ? row | (row << width) : row);
            quads.add(crop(source, plane, u, v, min[u] + x, min[v] + y, min[u] + x + w, min[v] + y + h));
        }
        return List.copyOf(quads);
    }

    private static BakedQuad crop(BakedQuad source, int plane, int u, int v, int u0, int v0, int u1, int v1) {
        int[] data = source.getVertices();
        int[] result = data.clone();
        Axis normal = source.getDirection().getAxis();
        Vec3 origin = BakedQuadHelper.getXYZ(data, 0);
        Vec3 edgeU = BakedQuadHelper.getXYZ(data, 1).subtract(origin);
        Vec3 edgeV = BakedQuadHelper.getXYZ(data, 3).subtract(origin);
        Vec3 centre = origin.add(edgeU.add(edgeV).scale(0.5));

        for (int vertex = 0; vertex < 4; vertex++) {
            Vec3 point = BakedQuadHelper.getXYZ(data, vertex);
            double[] xyz = new double[3];
            xyz[normal.ordinal()] = blockCoordinate(plane);
            xyz[u] = blockCoordinate(point.get(AXES[u]) < centre.get(AXES[u]) ? u0 : u1);
            xyz[v] = blockCoordinate(point.get(AXES[v]) < centre.get(AXES[v]) ? v0 : v1);
            Vec3 cropped = new Vec3(xyz[0], xyz[1], xyz[2]);
            Vec3 relative = cropped.subtract(origin);
            double a = relative.dot(edgeU) / edgeU.lengthSqr();
            double b = relative.dot(edgeV) / edgeV.lengthSqr();
            float baseU = BakedQuadHelper.getU(data, 0);
            float baseV = BakedQuadHelper.getV(data, 0);
            BakedQuadHelper.setXYZ(result, vertex, cropped);
            BakedQuadHelper.setU(result, vertex, (float) (baseU + a * (BakedQuadHelper.getU(data, 1) - baseU)
                    + b * (BakedQuadHelper.getU(data, 3) - baseU)));
            BakedQuadHelper.setV(result, vertex, (float) (baseV + a * (BakedQuadHelper.getV(data, 1) - baseV)
                    + b * (BakedQuadHelper.getV(data, 3) - baseV)));
        }
        return new BakedQuad(result, source.getTintIndex(), source.getDirection(), source.getSprite(),
                source.isShade(), source.hasAmbientOcclusion());
    }

    private static double blockCoordinate(int index) {
        return TrussFramework.boundary(index) / 16.0;
    }

    private static int gridIndex(int pixel) {
        for (int index = 0; index <= TrussFramework.LAST + 1; index++) {
            if (TrussFramework.boundary(index) == pixel) return index;
        }
        throw new IllegalArgumentException("Truss framework member is off the frame grid at pixel " + pixel);
    }
}
