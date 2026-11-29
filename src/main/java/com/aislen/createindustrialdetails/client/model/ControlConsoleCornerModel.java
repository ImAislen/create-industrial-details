package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.content.block.switches.ControlConsoleGeometry;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;

import java.util.ArrayList;
import java.util.List;

/** Baked steel cabinet faces for the two halves of a mitered console. */
final class ControlConsoleCornerModel extends BakedModelWrapper<BakedModel> {
    private final List<BakedQuad> quads;

    ControlConsoleCornerModel(BakedModel original, Direction front, Direction other, boolean inner,
                              boolean primaryJoined, boolean secondaryJoined) {
        super(original);
        var faces = new ArrayList<BakedQuad>();
        var sprite = original.getParticleIcon();
        addArm(faces, sprite, front, other, inner, primaryJoined);
        addArm(faces, sprite, other, front, inner, secondaryJoined);
        quads = List.copyOf(faces);
    }

    private static void addArm(List<BakedQuad> faces, TextureAtlasSprite sprite, Direction front, Direction other,
                               boolean inner, boolean joined) {
        var arm = new Arm(faces, sprite, front, other == front.getCounterClockWise(), inner);
        double lip = ControlConsoleGeometry.panelFront();
        double lower = ControlConsoleGeometry.panelHeight(lip);
        double upper = ControlConsoleGeometry.panelHeight(14);

        arm.face(2, 0, 16, 0, 0, 7, 4, 3.5f, DOWN);
        arm.face(2, 0, 2, 2, 10.25f, 1.5f, 13.75f, 1, FRONT);
        arm.face(2, 2, 5, 2, .5f, 0, 3.5f, .75f, UP);
        arm.face(5, 2, 5, 7, 3, 11, 6, 9.75f, FRONT);
        arm.face(4, 7, 5, 7, 3, 7, 6, 7.25f, DOWN);
        arm.face(4, 7, lip, lower, 10, 1, 13, 0, FRONT);
        arm.face(lip, lower, 14, upper, 6, 9.75f, 9, 7, UP);
        arm.face(14, upper, 14, 16, 9, 6.75f, 12, 6.25f, FRONT);
        arm.face(14, 16, 16, 16, 10, 3, 13, 3.5f, UP);
        arm.face(16, 0, 16, 2, 10.25f, 2, 13.75f, 1.5f, BACK);
        arm.face(16, 2, 16, 7, 6.25f, 11, 8.75f, 9.75f, BACK);
        arm.face(16, 7, 16, 16, 9.25f, 10.75f, 11.75f, 8.5f, BACK);
        if (!joined) {
            arm.cap(2, 16, 0, 0, 2, 2);
            arm.cap(5, 16, 2, 2, 7, 7);
            arm.cap(4, 16, 7, 7, lower, lower);
            arm.cap(lip, 14, lower, lower, lower, upper);
            arm.cap(14, 16, lower, lower, 16, 16);
        }
    }

    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 DOWN = new Vec3(0, -1, 0);
    private static final Vec3 FRONT = new Vec3(0, 0, -1);
    private static final Vec3 BACK = new Vec3(0, 0, 1);

    private record Arm(List<BakedQuad> faces, TextureAtlasSprite sprite, Direction facing, boolean left, boolean inner) {
        void face(double d0, double y0, double d1, double y1, float u0, float v0, float u1, float v1, Vec3 outward) {
            double x0 = inner ? 0 : d0;
            double x1 = inner ? d0 : 16;
            double x2 = inner ? 0 : d1;
            double x3 = inner ? d1 : 16;
            Vec3[] points = {point(x0, y0, d0), point(x1, y0, d0), point(x3, y1, d1), point(x2, y1, d1)};
            double[] u = {u0 + (u1 - u0) * x0 / 16, u0 + (u1 - u0) * x1 / 16,
                    u0 + (u1 - u0) * x3 / 16, u0 + (u1 - u0) * x2 / 16};
            quad(points, u, new double[]{v0, v0, v1, v1}, outward);
        }

        void cap(double d0, double d1, double bottom0, double bottom1, double top0, double top1) {
            double edge = inner ? 0 : 16;
            Vec3[] points = {point(edge, bottom0, d0), point(edge, bottom1, d1),
                    point(edge, top1, d1), point(edge, top0, d0)};
            double u0 = 4 + 3 * Math.max(0, d0 - 4) / 12;
            double u1 = 4 + 3 * Math.max(0, d1 - 4) / 12;
            quad(points, new double[]{u0, u1, u1, u0},
                    new double[]{capV(bottom0), capV(bottom1), capV(top1), capV(top0)},
                    new Vec3(inner == left ? -1 : 1, 0, 0));
        }

        private static double capV(double y) {
            return (16 - Math.max(2, y)) * 3.5 / 14;
        }

        private void quad(Vec3[] points, double[] u, double[] v, Vec3 outward) {
            Vec3 normal = points[1].subtract(points[0]).cross(points[2].subtract(points[0]));
            if (normal.lengthSqr() < 1e-10) {
                normal = points[2].subtract(points[0]).cross(points[3].subtract(points[0]));
                if (normal.lengthSqr() < 1e-10) return;
            }
            boolean reverse = normal.dot(rotate(outward)) < 0;
            normal = normal.normalize().scale(reverse ? -1 : 1);
            int packedNormal = ((int) (normal.x * 127) & 255) | (((int) (normal.y * 127) & 255) << 8)
                    | (((int) (normal.z * 127) & 255) << 16);
            int[] vertices = new int[4 * IQuadTransformer.STRIDE];
            for (int vertex = 0; vertex < 4; vertex++) {
                int i = reverse ? 3 - vertex : vertex;
                int offset = vertex * IQuadTransformer.STRIDE;
                BakedQuadHelper.setXYZ(vertices, vertex, points[i]);
                BakedQuadHelper.setU(vertices, vertex, sprite.getU((float) u[i] / 16));
                BakedQuadHelper.setV(vertices, vertex, sprite.getV((float) v[i] / 16));
                vertices[offset + IQuadTransformer.NORMAL] = packedNormal;
                vertices[offset + IQuadTransformer.COLOR] = 0xffffffff;
            }
            faces.add(new BakedQuad(vertices, -1, Direction.getNearest(normal.x, normal.y, normal.z), sprite, true, true));
        }

        Vec3 point(double x, double y, double z) {
            return rotate(new Vec3((left ? x : 16 - x) - 8, y, z - 8)).add(8, 0, 8).scale(1.0 / 16);
        }

        Vec3 rotate(Vec3 vector) {
            return switch (facing) {
                case NORTH -> vector;
                case EAST -> new Vec3(-vector.z, vector.y, vector.x);
                case SOUTH -> new Vec3(-vector.x, vector.y, -vector.z);
                case WEST -> new Vec3(vector.z, vector.y, -vector.x);
                default -> throw new IllegalStateException("Expected a horizontal console");
            };
        }
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
        return side == null ? quads : List.of();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random,
                                  net.neoforged.neoforge.client.model.data.ModelData data,
                                  net.minecraft.client.renderer.RenderType renderType) {
        return getQuads(state, side, random);
    }
}
