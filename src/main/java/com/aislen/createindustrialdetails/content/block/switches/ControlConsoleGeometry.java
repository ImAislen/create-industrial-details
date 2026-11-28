package com.aislen.createindustrialdetails.content.block.switches;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

public final class ControlConsoleGeometry {
    private static final double ANGLE = Math.PI / 8;
    private static final double SIN = Math.sin(ANGLE);
    private static final double COS = Math.cos(ANGLE);
    private static final double PIVOT_Y = 12.1;
    private static final double PIVOT_Z = 7;
    static final double FRONT = 3.75;
    private static final double BACK_RAIL = PIVOT_Z + (14 - PIVOT_Z) / COS;
    // Slot centres are x = 5, 11 and z = 6.25, 12.25 in the unrotated face's pixel coordinates.
    private static final double GRID_CENTER_Z = 9.25;
    private static final Map<Direction, ControlConsoleGeometry> FACINGS = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) FACINGS.put(facing, new ControlConsoleGeometry(facing));
    }

    final SwitchMount mount;
    private final VoxelShape[] bodies = new VoxelShape[4];
    private final Direction facing;

    static ControlConsoleGeometry of(Direction facing) {
        return FACINGS.get(facing);
    }

    private ControlConsoleGeometry(Direction facing) {
        this.facing = facing;
        mount = new SwitchMount(facing, orientVector(new Vec3(-1, 0, 0)),
                orientVector(new Vec3(0, -SIN, -COS)), orientVector(new Vec3(0, COS, -SIN)),
                facePoint(new Vec3(8, PIVOT_Y, GRID_CENTER_Z)), 3.0 / 16, false);
        var base = bodyBox(0, 0, 2, 16, 2, 16);
        var leftWall = bodyBox(0, 2, 4, 2, 16, 16);
        var rightWall = bodyBox(14, 2, 4, 16, 16, 16);
        for (int joins = 0; joins < bodies.length; joins++) {
            boolean left = (joins & 1) != 0;
            boolean right = (joins & 2) != 0;
            int x0 = left ? 0 : 2;
            int x1 = right ? 16 : 14;
            bodies[joins] = Shapes.or(base,
                    left ? Shapes.empty() : leftWall,
                    right ? Shapes.empty() : rightWall,
                    bodyBox(x0, 7, 14, x1, 16, 16),
                    bodyBox(x0, 7, 4, x1, 10.8575, 15),
                    bodyBox(x0, 2, 5, x1, 7, 16));
        }
    }

    VoxelShape body(boolean left, boolean right) {
        return bodies[(left ? 1 : 0) | (right ? 2 : 0)];
    }

    int placementSlot(Vec3 hit, Vec3 eye) {
        Vec3 point = project(hit, eye);
        if (point == null) return -1;
        Vec3 offset = point.subtract(facePoint(new Vec3(8, PIVOT_Y, PIVOT_Z))).scale(16);
        double x = 8 - offset.dot(mount.transformVector(1, 0, 0));
        double z = PIVOT_Z - offset.dot(mount.transformVector(0, 0, 1));
        if (x < 2 || x > 14 || z < FRONT || z > BACK_RAIL) return -1;
        return mount.slot(point);
    }

    @org.jetbrains.annotations.Nullable Vec3 project(Vec3 hit, Vec3 eye) {
        // The cabinet stops the vanilla ray. Intersect its incoming segment with the rendered plate.
        Vec3 origin = facePoint(new Vec3(8, PIVOT_Y, PIVOT_Z));
        Vec3 normal = mount.transformVector(0, 1, 0);
        Vec3 ray = hit.subtract(eye);
        double approach = ray.dot(normal);
        if (approach >= -1e-7) return null;
        double alongRay = origin.subtract(eye).dot(normal) / approach;
        if (alongRay < 0 || alongRay > 1.0001) return null;
        return eye.add(ray.scale(alongRay));
    }

    private VoxelShape bodyBox(double x0, double y0, double z0, double x1, double y1, double z1) {
        return SwitchMount.bounds(orientPoint(new Vec3(x0, y0, z0)), orientPoint(new Vec3(x1, y1, z1)));
    }

    Vec3 facePoint(Vec3 point) {
        double y = point.y - PIVOT_Y;
        double z = point.z - PIVOT_Z;
        return orientPoint(new Vec3(point.x, PIVOT_Y + COS * y + SIN * z, PIVOT_Z - SIN * y + COS * z));
    }

    Vec3 panelPoint(double x, double depth) {
        return facePoint(new Vec3(x, PIVOT_Y, depth));
    }

    public static double panelHeight(double depth) {
        return PIVOT_Y + (depth - PIVOT_Z) * SIN / COS;
    }

    public static double panelFront() {
        return PIVOT_Z + (FRONT - PIVOT_Z) * COS;
    }

    private Vec3 orientPoint(Vec3 point) {
        return orientVector(new Vec3(point.x - 8, point.y, point.z - 8)).add(8, 0, 8).scale(1.0 / 16);
    }

    private Vec3 orientVector(Vec3 vector) {
        return switch (facing) {
            case NORTH -> vector;
            case EAST -> new Vec3(-vector.z, vector.y, vector.x);
            case SOUTH -> new Vec3(-vector.x, vector.y, -vector.z);
            case WEST -> new Vec3(vector.z, vector.y, -vector.x);
            default -> throw new IllegalStateException("Expected horizontal facing");
        };
    }
}
